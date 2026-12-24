package info.mudbourn.mmseconomy.account;

import com.mojang.serialization.Codec;
import info.mudbourn.mmseconomy.economy.Billing;
import info.mudbourn.mmseconomy.history.HistoryCategory;
import info.mudbourn.mmseconomy.history.HistoryEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Accounts extends SavedData {

    public static final Codec<Accounts> CODEC = Account.CODEC.listOf()
        .fieldOf("accounts")
        .xmap(
            Accounts::new,
            state -> new ArrayList<>(state.accounts.values()))
        .codec();

    public static final SavedDataType<Accounts> TYPE = new SavedDataType<>(
        Identifier.withDefaultNamespace("mms_economy_accounts"),
        Accounts::new,
        CODEC,
        DataFixTypes.LEVEL);

    private static AccountGuard guard = (player, account, access) -> false;

    private final Map<UUID, Account> accounts = new LinkedHashMap<>();

    public Accounts() {
    }

    private Accounts(List<Account> accounts) {
        accounts.forEach(account -> this.accounts.put(
            account.id,
            account));
    }

    public static Accounts get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // Access //
        public static void setGuard(AccountGuard replacement) {
            guard = replacement;
        }

        public static boolean may(
            ServerPlayer player,
            UUID owner,
            AccountAccess access
        ) {
            return player.getUUID().equals(owner)
                || owner != null
                && get(player.level().getServer()).has(owner)
                && guard.may(
                    player,
                    owner,
                    access);
        }

        public static boolean manages(
            ServerPlayer player,
            UUID owner
        ) {
            return may(
                player,
                owner,
                AccountAccess.MANAGE);
        }

        public static ServerPlayer onlineManager(
            MinecraftServer server,
            UUID account
        ) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (manages(
                    player,
                    account)) {
                    return player;
                }
            }
            return null;
        }
    // END Access //

    // Balances //
        public void open(
            UUID id,
            String name
        ) {
            if (has(id)) {
                return;
            }
            accounts.put(
                id,
                new Account(
                    id,
                    name,
                    0L,
                    List.of()));
            setDirty();
        }

        public boolean has(UUID id) {
            return accounts.containsKey(id);
        }

        public long balance(UUID id) {
            Account account = accounts.get(id);
            return account == null ? 0L : account.balance;
        }

        public List<HistoryEntry> history(UUID id) {
            Account account = accounts.get(id);
            return account == null ? List.of() : List.copyOf(account.history);
        }

        public boolean apply(
            UUID id,
            HistoryEntry entry
        ) {
            Account account = accounts.get(id);
            if (account == null || account.balance + entry.net() < 0L) {
                return false;
            }
            account.balance += entry.net();
            account.log(entry);
            setDirty();
            return true;
        }

        public static boolean move(
            MinecraftServer server,
            UUID id,
            long pice,
            String note
        ) {
            if (pice == 0L) {
                return true;
            }
            return get(server).apply(
                id,
                new HistoryEntry(
                    Billing.today(server),
                    HistoryCategory.PAYMENT,
                    "",
                    0,
                    Math.abs(pice),
                    0L,
                    pice,
                    note));
        }
    // END Balances //
}
