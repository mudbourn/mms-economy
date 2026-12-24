package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class ItemRow extends RowList.Row {
    private static final int CONTROL_HEIGHT = 20;
    private static final int LINE_HEIGHT = 10;
    private static final int SPACING = 4;
    private static final int ICON_SIZE = 16;
    private static final int TEXT_OFFSET = 22;
    private static final int LABEL_GAP = 8;
    private static final int MIN_LABEL_WIDTH = 48;
    private static final int LABEL = 0xFFFFFFFF;
    private static final int DETAIL = 0xFFA0A0A0;

    private final ItemStack stack;
    private final Component label;
    private final Component detail;

    private List<FormattedCharSequence> labelLines = List.of();
    private List<FormattedCharSequence> detailLines = List.of();
    private int labelWidth;

    ItemRow(ItemStack stack, Component label, Component detail, AbstractWidget... controls) {
        this.stack = stack;
        this.label = label;
        this.detail = detail;
        widgets.addAll(List.of(controls));
    }

    static ItemStack stack(String itemId) {
        Identifier id = Identifier.tryParse(itemId);

        return id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(id));
    }

    @Override
    protected int measure(int width) {
        Font font = Minecraft.getInstance().font;
        int controlsWidth = widgets.stream()
            .mapToInt(widget -> widget.getWidth() + SPACING)
            .sum();
        labelWidth = Math.max(
            MIN_LABEL_WIDTH,
            width - TEXT_OFFSET - controlsWidth - LABEL_GAP
        );
        labelLines = font.split(
            label,
            labelWidth
        );
        detailLines = font.split(
            detail,
            labelWidth
        );

        return Math.max(
            CONTROL_HEIGHT,
            textHeight()
        );
    }

    @Override
    protected void paint(
        GuiGraphicsExtractor graphics,
        int mouseX,
        int mouseY,
        boolean hovered
    ) {
        Font font = Minecraft.getInstance().font;
        int x = getContentX();
        int y = getContentY() + (getContentHeight() - textHeight()) / 2 + 1;

        graphics.item(
            stack,
            x,
            getContentY() + (getContentHeight() - ICON_SIZE) / 2
        );

        for (FormattedCharSequence line : labelLines) {
            graphics.text(
                font,
                line,
                x + TEXT_OFFSET,
                y,
                LABEL
            );
            y += LINE_HEIGHT;
        }

        for (FormattedCharSequence line : detailLines) {
            graphics.text(
                font,
                line,
                x + TEXT_OFFSET,
                y,
                DETAIL
            );
            y += LINE_HEIGHT;
        }

        layoutControls();

        if (hovered && !stack.isEmpty() && mouseX < x + TEXT_OFFSET + labelWidth) {
            graphics.setTooltipForNextFrame(
                font,
                stack,
                mouseX,
                mouseY
            );
        }
    }

    private void layoutControls() {
        int right = getContentRight();
        int y = getContentY() + (getContentHeight() - CONTROL_HEIGHT) / 2;

        for (AbstractWidget widget : widgets.reversed()) {
            widget.setPosition(
                right - widget.getWidth(),
                y
            );
            right -= widget.getWidth() + SPACING;
        }
    }

    private int textHeight() {
        return (labelLines.size() + detailLines.size()) * LINE_HEIGHT;
    }
}
