package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.economy.Currency;
import info.mudbourn.mmseconomy.network.EconomyNetworking.OpenHub;
import info.mudbourn.mmsrendercommon.client.panel.HeaderRow;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

abstract class HubPage {
    protected static final int BUTTON_WIDTH = 60;
    protected static final int WIDE_BUTTON_WIDTH = 100;
    protected static final int FIELD_WIDTH = 80;

    private static final int NAV_WIDTH = 140;

    protected final HubScreen hub;

    private final String name;

    protected HubPage(HubScreen hub, String name) {
        this.hub = hub;
        this.name = name;
    }

    abstract boolean available();

    abstract List<RowList.Row> content();

    List<NavRow> navigation() {
        return List.of();
    }

    List<AbstractWidget> footer() {
        return List.of();
    }

    boolean searchable() {
        return false;
    }

    void opened() {
    }

    void updated() {
    }

    final Component title() {
        return text(name);
    }

    protected final OpenHub data() {
        return hub.data();
    }

    protected final boolean matches(String value) {
        return value.toLowerCase().contains(hub.search());
    }

    protected static Component text(String key, Object... values) {
        return Component.translatable(
            "gui.mms_economy.hub." + key,
            values
        );
    }

    protected static Component money(long pice) {
        return Component.literal(Currency.format(pice));
    }

    protected static RowList.Row header(String key) {
        return new HeaderRow(text(key));
    }

    protected static RowList.Row note(Component message) {
        return new SettingRow(
            message,
            null,
            null
        );
    }

    protected static NavRow nav(Component label, BooleanSupplier selected, Runnable action) {
        return new NavRow(new NavButton(
            label,
            NAV_WIDTH,
            false,
            selected,
            action
        ));
    }

    protected static LiveButton button(String key, int width, Runnable action) {
        return new LiveButton(
            width,
            () -> text(key),
            action
        );
    }

    protected static LiveButton sender(String key, CustomPacketPayload payload) {
        return button(
            key,
            BUTTON_WIDTH,
            () -> ClientPlayNetworking.send(payload)
        );
    }

    protected static EditBox field(
        int width,
        Component hint,
        int maxLength,
        String value,
        Consumer<String> onChange
    ) {
        EditBox box = new EditBox(
            Minecraft.getInstance().font,
            0,
            0,
            width,
            20,
            hint
        );
        box.setMaxLength(maxLength);
        box.setHint(hint);
        box.setValue(value);
        box.setResponder(onChange);

        return box;
    }

    protected static EditBox amountField(Component hint, String value, Consumer<String> onChange) {
        return field(
            FIELD_WIDTH,
            hint,
            32,
            value,
            onChange
        );
    }
}
