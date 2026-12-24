package info.mudbourn.mmseconomy.block;

import info.mudbourn.mmseconomy.market.DepotShops;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

final class DepotMenu extends ChestMenu {

    private static final int ROWS = 3;

    private final DepotBlockEntity depot;

    private final boolean full;

    DepotMenu(
        int syncId,
        Inventory inventory,
        DepotBlockEntity depot,
        int part,
        boolean full
    ) {
        super(
            MenuType.GENERIC_9x3,
            syncId,
            inventory,
            depot.container(part),
            ROWS);
        this.depot = depot;
        this.full = full;
    }

    @Override
    protected Slot addSlot(Slot slot) {
        return super.addSlot(slot.container instanceof Inventory ? slot : new DepotSlot(slot));
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player)
            && player instanceof ServerPlayer serverPlayer
            && (full
                ? DepotShops.mayAccess(
                    serverPlayer,
                    depot)
                : DepotShops.mayDeposit(
                    serverPlayer,
                    depot));
    }

    private final class DepotSlot extends Slot {

        private DepotSlot(Slot slot) {
            super(
                slot.container,
                slot.getContainerSlot(),
                slot.x,
                slot.y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return full;
        }
    }
}
