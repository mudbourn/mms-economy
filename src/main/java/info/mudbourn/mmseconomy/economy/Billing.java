package info.mudbourn.mmseconomy.economy;

import info.mudbourn.mmseconomy.account.Accounts;
import info.mudbourn.mmseconomy.history.History;
import info.mudbourn.mmseconomy.history.HistoryCategory;
import info.mudbourn.mmseconomy.history.HistoryEntry;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.UUID;

// The in-game day clock for bills, bonds, loans and debts: charges what is due, grows late debts and collects them.
public final class Billing {

    private static final int MAX_GROWTH_DAYS = 3650;

    private static final long MAX_PERIODS = 3650L;

    private static final long AMOUNT_CAP = Long.MAX_VALUE / 4L;

    private Billing() {
    }

    public static long today(MinecraftServer server) {
        return server.overworld().getOverworldClockTime() / 24000L;
    }

    // Floored basis-point share of an amount.
    public static long bpsOf(long amount, int bps) {
        if (amount <= 0 || bps <= 0) {
            return 0L;
        }
        return BigInteger.valueOf(amount)
            .multiply(BigInteger.valueOf(bps))
            .divide(BigInteger.valueOf(10000L))
            .min(BigInteger.valueOf(AMOUNT_CAP))
            .longValue();
    }

    // An amount repeated n times, held under the amount cap.
    public static long times(long amount, long n) {
        if (amount <= 0 || n <= 0) {
            return 0L;
        }
        return amount > AMOUNT_CAP / n ? AMOUNT_CAP : amount * n;
    }

    // Runs once per new in-game day: late growth, due bills and bonds, then debt collection.
    public static void tick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }
        long day = overworld.getOverworldClockTime() / 24000L;
        Obligations state = Obligations.get(server);
        if (state.lastDay < 0L) {
            state.lastDay = day;
            state.setDirty();
            return;
        }
        if (day <= state.lastDay) {
            return;
        }

        long elapsed = Math.min(day - state.lastDay, MAX_GROWTH_DAYS);
        for (long i = 0; i < elapsed; i++) {
            growDebts(state);
        }
        state.lastDay = day;

        for (Bill bill : new ArrayList<>(state.bills)) {
            if (bill.nextDue <= day) {
                long missed = (day - bill.nextDue) / bill.intervalDays + 1;
                charge(server, state, bill, times(bill.amount, Math.min(missed, MAX_PERIODS)));
                bill.nextDue += missed * bill.intervalDays;
            }
        }
        Bonds.processDue(server, state, day);
        for (Debt debt : new ArrayList<>(state.debts)) {
            collect(server, state, debt);
        }
        Bonds.payVaults(server, state);
        state.setDirty();
    }

    // Collects what a joining player owes and reminds them of the rest.
    public static void onJoin(ServerGamePacketListenerImpl handler, PacketSender sender, MinecraftServer server) {
        ServerPlayer player = handler.player;
        String id = player.getUUID().toString();
        Obligations state = Obligations.get(server);
        for (Debt debt : new ArrayList<>(state.debts)) {
            if (debt.payer.equals(id)) {
                collect(server, state, debt);
            }
        }
        Bonds.payVaults(server, state);
        state.setDirty();

        long owed = owedBy(state, id);
        if (owed > 0) {
            EconomyNetworking.notice(
                player,
                "You owe " + Currency.format(owed) + " in overdue bills, bonds and loans.",
                true);
        }
    }

    public static long owedBy(Obligations state, String payerId) {
        return state.debts.stream()
            .filter(debt -> debt.payer.equals(payerId))
            .mapToLong(debt -> debt.amount)
            .sum();
    }

    // Records a new bill whose first charge is due one interval from today.
    public static Bill create(MinecraftServer server, ServerPlayer payer, UUID payeeId,
                              String payeeName, long amount, int intervalDays, int lateBps, String label) {
        Obligations state = Obligations.get(server);
        Bill bill = new Bill(
            state.allocateId(),
            payer.getUUID().toString(),
            payer.getName().getString(),
            payeeId.toString(),
            payeeName,
            amount,
            intervalDays,
            lateBps,
            label,
            today(server) + intervalDays);
        state.bills.add(bill);
        state.setDirty();
        return bill;
    }

    public static long pay(MinecraftServer server, ServerPlayer payer, String payeeId,
                           String payeeName, long amount, String label) {
        long gross = Math.min(amount, Wallet.balance(payer));
        if (gross <= 0) {
            return 0L;
        }

        UUID payee = UUID.fromString(payeeId);
        ServerPlayer online = server.getPlayerList().getPlayer(payee);
        Tax.Settlement settlement = online != null
            ? Tax.settleTaxed(payer, online, gross, TaxKind.BILL)
            : Tax.settleTaxedOffline(payer, gross, TaxKind.BILL);
        if (settlement == null) {
            return 0L;
        }

        String payerName = payer.getName().getString();
        long day = History.currentDay(payer);
        History.log(payer, new HistoryEntry(day, HistoryCategory.BILL, "", 0,
            settlement.gross(), settlement.tax(), -settlement.gross(), payeeName + " (" + label + ")"));
        HistoryEntry received = new HistoryEntry(day, HistoryCategory.BILL, "", 0,
            settlement.gross(), settlement.tax(), settlement.net(), payerName + " (" + label + ")");
        EconomyNetworking.notice(
            payer,
            "Bill " + label + ": paid " + payeeName + " " + Currency.format(settlement.gross()) + " (tax "
                + Currency.format(settlement.tax()) + ").",
            false);

        if (Accounts.get(server).has(payee)) {
            Accounts.get(server).apply(
                payee,
                received);
        } else if (online != null) {
            History.log(online, received);
            EconomyNetworking.notice(
                online,
                "Bill " + label + ": received " + Currency.format(settlement.net()) + " from " + payerName + " (tax "
                    + Currency.format(settlement.tax()) + ").",
                false);
        } else {
            PendingPayouts.get(server).record(payee, settlement.net(), received);
        }
        return settlement.gross();
    }

    public static long chargeOnce(
        MinecraftServer server,
        UUID payer,
        String payerName,
        UUID payee,
        String payeeName,
        String ref,
        long amount,
        String label
    ) {
        ServerPlayer online = server.getPlayerList().getPlayer(payer);
        long paid = online == null
            ? 0L
            : pay(
                server,
                online,
                payee.toString(),
                payeeName,
                amount,
                label);
        long shortfall = amount - paid;
        if (shortfall <= 0L) {
            return paid;
        }

        Obligations state = Obligations.get(server);
        Debt open = state.debts.stream()
            .filter(debt -> debt.ref.equals(ref)
                && debt.payer.equals(payer.toString())
                && debt.payee.equals(payee.toString()))
            .findFirst()
            .orElse(null);
        if (open == null) {
            addDebt(
                state,
                payer.toString(),
                payerName,
                payee.toString(),
                payeeName,
                ref,
                false,
                false,
                false,
                shortfall,
                0,
                label);
        } else {
            open.amount = Math.min(AMOUNT_CAP, open.amount + shortfall);
            state.setDirty();
        }
        tell(
            server,
            payer.toString(),
            "Missed " + label + " to " + payeeName + ": " + Currency.format(shortfall) + " is now a debt.");
        return paid;
    }

    public static boolean payFrom(
        MinecraftServer server,
        UUID account,
        String accountName,
        UUID payee,
        String payeeName,
        long amount,
        String label
    ) {
        long tax = Tax.on(
            amount,
            TaxKind.BILL);
        long net = amount - tax;
        long day = today(server);
        boolean paid = Accounts.get(server).apply(
            account,
            new HistoryEntry(
                day,
                HistoryCategory.BILL,
                "",
                0,
                amount,
                tax,
                -amount,
                payeeName + " (" + label + ")"));
        if (!paid) {
            return false;
        }
        Treasury.get(server).credit(tax);

        HistoryEntry received = new HistoryEntry(
            day,
            HistoryCategory.BILL,
            "",
            0,
            amount,
            tax,
            net,
            accountName + " (" + label + ")");
        PendingPayouts payouts = PendingPayouts.get(server);
        ServerPlayer online = server.getPlayerList().getPlayer(payee);
        if (online == null) {
            payouts.record(
                payee,
                net,
                received);
            return true;
        }

        long banked = Math.min(
            net,
            Wallet.headroom(online));
        Wallet.deposit(
            online,
            banked);
        payouts.hold(
            payee,
            net - banked);
        History.log(
            online,
            received);
        EconomyNetworking.notice(
            online,
            "Received " + Currency.format(net) + " " + label + " from " + accountName + " (tax "
                + Currency.format(tax) + ").",
            false);
        return true;
    }

    public static void tell(MinecraftServer server, String uuid, String message) {
        if (uuid.isEmpty()) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(UUID.fromString(uuid));
        if (player != null) {
            EconomyNetworking.notice(player, message, false);
        }
    }

    // Opens a debt record for an unpaid amount.
    public static Debt addDebt(Obligations state, String payerId, String payerName, String payeeId,
                               String payeeName, String ref, boolean bond, boolean loan,
                               boolean principalPart, long amount, int lateBps, String label) {
        Debt debt = new Debt(state.allocateId(), payerId, payerName, payeeId, payeeName, ref,
            bond, principalPart, amount, -1L, lateBps, label, loan, 0L);
        state.debts.add(debt);
        state.setDirty();
        return debt;
    }

    private static void growDebts(Obligations state) {
        for (Debt debt : state.debts) {
            if (!debt.loan) {
                grow(debt);
            }
        }
    }

    // Adds one day of late growth to a debt.
    public static void grow(Debt debt) {
        debt.amount = Math.min(AMOUNT_CAP, debt.amount + bpsOf(debt.amount, debt.lateBps));
    }

    private static void charge(MinecraftServer server, Obligations state, Bill bill, long due) {
        ServerPlayer payer = server.getPlayerList().getPlayer(UUID.fromString(bill.payer));
        long paid = payer == null ? 0L : pay(server, payer, bill.payee, bill.payeeName, due, bill.label);
        long shortfall = due - paid;
        if (shortfall <= 0) {
            return;
        }

        addDebt(state, bill.payer, bill.payerName, bill.payee, bill.payeeName, Integer.toString(bill.id),
            false, false, false, shortfall, bill.lateBps, bill.label);
        tell(server, bill.payer, "Missed bill " + bill.label + " to " + bill.payeeName + ": "
            + Currency.format(shortfall) + " is now a debt.");
        tell(server, bill.payee, bill.payerName + " missed bill " + bill.label + ": "
            + Currency.format(shortfall) + " is now a debt.");
    }

    private static void collect(MinecraftServer server, Obligations state, Debt debt) {
        long paid;
        if (debt.bond) {
            paid = Bonds.collect(server, state, debt);
        } else if (debt.loan) {
            paid = Loans.collect(server, debt);
        } else {
            ServerPlayer payer = server.getPlayerList().getPlayer(UUID.fromString(debt.payer));
            paid = payer == null ? 0L : pay(server, payer, debt.payee, debt.payeeName, debt.amount, debt.label);
        }
        if (paid <= 0) {
            return;
        }

        debt.amount -= paid;
        if (debt.amount <= 0) {
            state.debts.remove(debt);
        }
        state.setDirty();
    }
}
