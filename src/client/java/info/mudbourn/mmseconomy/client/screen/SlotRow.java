package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntConsumer;

final class SlotRow extends RowList.Row {
    static final int SLOTS = 9;

    private static final int SLOT_SIZE = 20;
    private static final int SPACING = 2;

    SlotRow(int firstSlot, IntConsumer onPick) {
        for (int slot = firstSlot; slot < firstSlot + SLOTS; slot++) {
            widgets.add(new SlotButton(
                slot,
                onPick
            ));
        }
    }

    static ItemStack inventoryStack(int slot) {
        return Minecraft.getInstance().player.getInventory().getItem(slot);
    }

    @Override
    protected int measure(int width) {
        return SLOT_SIZE;
    }

    @Override
    protected void paint(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        boolean hovered
    ) {
        int x = getContentX();

        for (AbstractWidget widget : widgets) {
            widget.setPosition(
                x,
                getContentY()
            );
            x += SLOT_SIZE + SPACING;
        }
    }

    private static final class SlotButton extends AbstractButton {
        private static final int FILL = 0x28FFFFFF;
        private static final int HOVERED = 0x50FFFFFF;

        private final int slot;
        private final IntConsumer onPick;

        private SlotButton(int slot, IntConsumer onPick) {
            super(
                0,
                0,
                SLOT_SIZE,
                SLOT_SIZE,
                inventoryStack(slot).isEmpty() ? Component.empty() : inventoryStack(slot).getHoverName()
            );
            this.slot = slot;
            this.onPick = onPick;
            active = !inventoryStack(slot).isEmpty();
        }

        @Override
        public void onPress(InputWithModifiers input) {
            onPick.accept(slot);
        }

        @Override
        protected void extractContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
        ) {
            Font font = Minecraft.getInstance().font;
            ItemStack stack = inventoryStack(slot);

            graphics.fill(
                getX(),
                getY(),
                getRight(),
                getBottom(),
                active && isHoveredOrFocused() ? HOVERED : FILL
            );

            graphics.item(
                stack,
                getX() + 2,
                getY() + 2
            );

            graphics.itemDecorations(
                font,
                stack,
                getX() + 2,
                getY() + 2
            );

            if (isHovered() && !stack.isEmpty()) {
                graphics.setTooltipForNextFrame(
                    font,
                    stack,
                    mouseX,
                    mouseY
                );
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
