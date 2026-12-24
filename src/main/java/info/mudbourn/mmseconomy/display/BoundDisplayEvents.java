package info.mudbourn.mmseconomy.display;

import info.mudbourn.mmseconomy.market.DepotRecord;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

// Locking, guarding and unlocking Furnish blocks used as shop displays.
public final class BoundDisplayEvents {

    private BoundDisplayEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(BoundDisplayEvents::onUse);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
            onBreak(level, player, pos));
    }

    private static InteractionResult onUse(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof DisplayItem item && BoundDisplays.matches(level.getBlockState(pos), item.kind())) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
                return lock(server, serverPlayer, pos, held, item.kind());
            }
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        BoundDisplays.Entry entry = BoundDisplays.get(server).find(server, pos);
        if (entry == null || Displays.mayManage(
            serverPlayer,
            entry.depot(),
            entry.owner())) {
            return InteractionResult.PASS;
        }
        EconomyNetworking.notice(serverPlayer, "This " + noun(entry.kind()) + " is not yours.", true);
        return InteractionResult.FAIL;
    }

    private static InteractionResult lock(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack held,
                                          DisplayKind kind) {
        BoundDisplays bound = BoundDisplays.get(level);
        if (bound.find(level, pos) != null) {
            EconomyNetworking.notice(player, "This " + noun(kind) + " is already a shop display.", true);
            return InteractionResult.FAIL;
        }
        DepotRecord depot = Displays.claim(
            player,
            pos);
        if (depot == null) {
            return InteractionResult.FAIL;
        }
        bound.bind(
            level,
            pos,
            depot,
            kind);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        EconomyNetworking.notice(
            player,
            "This " + noun(kind) + " now belongs to " + depot.ownerName + ".",
            false);
        return InteractionResult.SUCCESS;
    }

    private static boolean onBreak(Level level, Player player, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        BoundDisplays bound = BoundDisplays.get(server);
        BoundDisplays.Entry entry = bound.find(server, pos);
        if (entry == null) {
            return true;
        }
        if (!Displays.mayManage(
            serverPlayer,
            entry.depot(),
            entry.owner())) {
            EconomyNetworking.notice(serverPlayer, "This " + noun(entry.kind()) + " is not yours.", true);
            return false;
        }
        bound.release(server, pos);
        return true;
    }

    private static String noun(DisplayKind kind) {
        return kind == DisplayKind.SHOWCASE ? "showcase" : "shelf";
    }
}
