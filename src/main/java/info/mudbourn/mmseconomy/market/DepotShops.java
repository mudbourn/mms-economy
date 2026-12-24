package info.mudbourn.mmseconomy.market;

import info.mudbourn.mmseconomy.account.AccountAccess;
import info.mudbourn.mmseconomy.account.Accounts;
import info.mudbourn.mmseconomy.block.DepotBlockEntity;
import info.mudbourn.mmseconomy.display.Displays;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.registry.ModDataComponents;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

// Ties a shop to its depot item: acquiring, parking when the depot is broken, restoring when it is placed again.
public final class DepotShops {

    private DepotShops() {
    }

    // True when the player may place this depot item, telling them why when not.
    public static boolean mayPlace(ServerLevel level, ServerPlayer player, ItemStack stack) {
        UUID id = stack.get(ModDataComponents.DEPOT_ID);
        DepotRecord record = id == null ? null : Depots.get(level.getServer()).find(id);
        if (record != null) {
            if (!Accounts.manages(
                player,
                record.owner) && !player.canUseGameMasterBlocks()) {
                EconomyNetworking.notice(player, "This depot belongs to " + record.ownerName + ".", true);
                return false;
            }
            if (!record.parked()) {
                EconomyNetworking.notice(player, "This depot is already placed.", true);
                return false;
            }
        }
        return true;
    }

    public static boolean mayAccess(ServerPlayer player, DepotBlockEntity depot) {
        return Accounts.manages(
            player,
            depot.owner()) || player.canUseGameMasterBlocks();
    }

    public static boolean mayDeposit(
        ServerPlayer player,
        DepotBlockEntity depot
    ) {
        return Accounts.may(
            player,
            depot.owner(),
            AccountAccess.DEPOSIT);
    }

    public static void transfer(
        ServerLevel level,
        DepotBlockEntity depot,
        UUID owner,
        String ownerName
    ) {
        MinecraftServer server = level.getServer();
        Depots depots = Depots.get(server);
        DepotRecord record = depots.find(depot.depotId());
        if (record == null || record.parked()) {
            return;
        }

        Market market = Market.get(server);
        record.listings.addAll(market.extractAt(
            record.dimension,
            record.pos));
        record.shopName = market.takeShopName(
            record.dimension,
            record.pos);
        record.owner = owner;
        record.ownerName = ownerName;
        adoptParked(
            server,
            depots,
            record);

        depot.bind(
            record.id,
            owner,
            ownerName);
        restore(
            server,
            record,
            depot);
        depots.setDirty();
    }

    // Binds a freshly placed depot: restores its parked shop or starts a new one.
    public static void onPlaced(ServerLevel level, ServerPlayer player, DepotBlockEntity depot, ItemStack stack) {
        MinecraftServer server = level.getServer();
        Depots depots = Depots.get(server);
        UUID carried = stack.get(ModDataComponents.DEPOT_ID);
        DepotRecord record = carried == null ? null : depots.find(carried);
        if (record == null) {
            record = depots.create(
                carried != null ? carried : UUID.randomUUID(),
                player.getUUID(),
                player.getName().getString());
            adoptParked(
                server,
                depots,
                record);
        }
        depot.bind(record.id, record.owner, record.ownerName);
        record.dimension = level.dimension().identifier().toString();
        record.pos = depot.getBlockPos().immutable();
        restore(server, record, depot);
        depots.setDirty();
    }

    private static void adoptParked(
        MinecraftServer server,
        Depots depots,
        DepotRecord record
    ) {
        boolean account = Accounts.get(server).has(record.owner);

        for (DepotRecord old : depots.ownedBy(record.owner)) {
            if (old == record || !old.parked() || !old.lost && !account) {
                continue;
            }
            record.listings.addAll(old.listings);
            record.stock.addAll(old.stock);
            if (record.shopName.isEmpty()) {
                record.shopName = old.shopName;
            }
            depots.remove(old.id);
        }
    }

    private static void restore(MinecraftServer server, DepotRecord record, DepotBlockEntity depot) {
        Market market = Market.get(server);
        for (ShopListing listing : record.listings) {
            market.add(new ShopListing(
                record.owner,
                record.ownerName,
                record.pos,
                record.dimension,
                listing.item(),
                listing.price(),
                listing.stack()));
        }
        if (!record.shopName.isEmpty()) {
            market.renameShop(record.dimension, record.pos, record.shopName);
        }
        List<Container> containers = depot.containers();
        for (ItemStack stack : record.stock) {
            int inserted = Depot.insert(containers, stack, stack.getCount());
            if (inserted < stack.getCount()) {
                give(server, record.owner, stack.copyWithCount(stack.getCount() - inserted));
            }
        }
        record.listings.clear();
        record.stock.clear();
        record.shopName = "";
    }

    // Hides the shop of a depot being removed: parks its listings, name and stock under its id.
    public static void park(ServerLevel level, DepotBlockEntity depot, boolean lost) {
        MinecraftServer server = level.getServer();
        Depots depots = Depots.get(server);
        DepotRecord record = depots.find(depot.depotId());
        if (record == null) {
            record = depots.create(depot.depotId(), depot.owner(), depot.ownerName());
        }
        String dimension = level.dimension().identifier().toString();
        BlockPos pos = depot.getBlockPos();
        Market market = Market.get(server);
        record.listings.addAll(market.extractAt(dimension, pos));
        String name = market.takeShopName(dimension, pos);
        if (!name.isEmpty()) {
            record.shopName = name;
        }
        record.stock.addAll(depot.drainStock());
        record.dimension = null;
        record.pos = null;
        record.lost = lost;
        depots.setDirty();
        Displays.despawnLinked(server, record.id);
    }

    // Marks a parked shop lost when its depot item is destroyed in the world.
    public static void onEntityUnload(Entity entity, ServerLevel level) {
        if (!(entity instanceof ItemEntity item)
            || entity.getRemovalReason() == null
            || !entity.getRemovalReason().shouldDestroy()) {
            return;
        }
        ItemStack stack = item.getItem();
        UUID id = stack.isEmpty() ? null : stack.get(ModDataComponents.DEPOT_ID);
        if (id == null) {
            return;
        }
        Depots depots = Depots.get(level.getServer());
        DepotRecord record = depots.find(id);
        if (record != null && record.parked()) {
            record.lost = true;
            depots.setDirty();
        }
    }

    public static void give(MinecraftServer server, UUID owner, ItemStack stack) {
        if (Accounts.get(server).has(owner)) {
            giveAccount(
                server,
                owner,
                stack);
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        } else {
            Depots.get(server).hold(owner, stack);
        }
    }

    private static void giveAccount(
        MinecraftServer server,
        UUID account,
        ItemStack stack
    ) {
        ItemStack left = stack.copy();
        for (DepotRecord record : Depots.get(server).ownedBy(account)) {
            DepotBlockEntity depot = loaded(
                server,
                record);
            if (depot != null) {
                left.shrink(Depot.insert(
                    depot.containers(),
                    left,
                    left.getCount()));
            }
            if (left.isEmpty()) {
                return;
            }
        }

        ServerPlayer manager = Accounts.onlineManager(
            server,
            account);
        if (manager != null) {
            manager.getInventory().placeItemBackInInventory(
                left,
                Prediction.SERVER_ONLY);
        } else {
            Depots.get(server).hold(
                account,
                left);
        }
    }

    private static DepotBlockEntity loaded(
        MinecraftServer server,
        DepotRecord record
    ) {
        if (record.parked()) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(record.dimension)
                && level.hasChunkAt(record.pos)
                && level.getBlockEntity(record.pos) instanceof DepotBlockEntity depot
                && record.id.equals(depot.depotId())) {
                return depot;
            }
        }
        return null;
    }

    public static void deliverPending(ServerPlayer player) {
        for (ItemStack stack : Depots.get(player.level().getServer()).claimFor(player)) {
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        }
    }
}
