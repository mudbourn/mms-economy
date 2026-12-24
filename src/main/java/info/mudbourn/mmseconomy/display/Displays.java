package info.mudbourn.mmseconomy.display;

import info.mudbourn.mmseconomy.MmsEconomy;
import info.mudbourn.mmseconomy.account.Accounts;
import info.mudbourn.mmseconomy.market.DepotRecord;
import info.mudbourn.mmseconomy.market.DepotShops;
import info.mudbourn.mmseconomy.market.Depots;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.registry.ModEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

// Placement, range upkeep and safe despawn shared by the shop frame and the shop mannequin.
public final class Displays {

    private static final int UPKEEP_INTERVAL = 20;

    private Displays() {
    }

    public static boolean mayManage(
        ServerPlayer player,
        UUID depot,
        UUID placer
    ) {
        return player.canUseGameMasterBlocks() || Accounts.manages(
            player,
            owner(
                player.level().getServer(),
                depot,
                placer));
    }

    static UUID owner(
        MinecraftServer server,
        UUID depot,
        UUID placer
    ) {
        DepotRecord record = Depots.get(server).find(depot);

        return record == null ? placer : record.owner;
    }

    // The player's placed depot in range of pos, or null with a notice when there is none.
    public static DepotRecord claim(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        Depots depots = Depots.get(server);
        DepotRecord depot = nearestDepot(
            depots,
            player,
            level,
            pos);
        if (depot == null) {
            EconomyNetworking.notice(
                player,
                "Place it within " + MmsEconomy.config().displayDepotRange + " blocks of a depot you run.",
                true);
            return null;
        }
        return depot;
    }

    private static DepotRecord nearestDepot(
        Depots depots,
        ServerPlayer player,
        ServerLevel level,
        BlockPos pos
    ) {
        String dimension = level.dimension().identifier().toString();
        DepotRecord best = null;
        double bestDistance = Double.MAX_VALUE;
        for (DepotRecord record : depots.managedBy(player)) {
            if (record.parked() || !record.dimension.equals(dimension) || !within(record.pos, pos)) {
                continue;
            }
            double distance = record.pos.distSqr(pos);
            if (distance < bestDistance) {
                best = record;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean within(BlockPos depot, BlockPos pos) {
        int range = MmsEconomy.config().displayDepotRange;
        return Math.abs(depot.getX() - pos.getX()) <= range
            && Math.abs(depot.getY() - pos.getY()) <= range
            && Math.abs(depot.getZ() - pos.getZ()) <= range;
    }

    // Every 20 ticks despawns the display when its depot is parked, gone, elsewhere or out of range.
    public static <T extends Entity & ShopDisplay> void upkeep(T display) {
        if (!(display.level() instanceof ServerLevel level) || display.tickCount % UPKEEP_INTERVAL != 0) {
            return;
        }
        DepotRecord depot = Depots.get(level.getServer()).find(display.depot());
        if (depot == null
            || depot.parked()
            || !depot.dimension.equals(level.dimension().identifier().toString())
            || !within(depot.pos, display.blockPosition())) {
            despawn(display);
        }
    }

    // Returns the display and its contents to the owner and removes it.
    public static <T extends Entity & ShopDisplay> void despawn(T display) {
        if (display.isRemoved() || !(display.level() instanceof ServerLevel)) {
            return;
        }
        release(display);
        display.discard();
    }

    // Returns the display item and everything the display holds to the owner, once.
    public static <T extends Entity & ShopDisplay> void release(T display) {
        if (display.isRemoved() || display.owner() == null || !(display.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        UUID owner = owner(
            server,
            display.depot(),
            display.owner());

        for (ItemStack stack : display.takeContents()) {
            DepotShops.give(
                server,
                owner,
                stack);
        }

        DepotShops.give(
            server,
            owner,
            new ItemStack(display.kind().item()));
    }

    // Despawns every loaded display linked to the depot, in any dimension.
    public static void despawnLinked(MinecraftServer server, UUID depot) {
        for (ServerLevel level : server.getAllLevels()) {
            for (ShopFrame frame : level.getEntities(ModEntities.SHOP_FRAME, linked -> depot.equals(linked.depot()))) {
                despawn(frame);
            }
            for (ShopMannequin mannequin : level.getEntities(ModEntities.SHOP_MANNEQUIN, linked -> depot.equals(linked.depot()))) {
                despawn(mannequin);
            }
        }
    }
}
