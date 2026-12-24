package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.history.HistoryCategory;
import info.mudbourn.mmseconomy.history.HistoryEntry;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

final class HistoryLog {
    private static final int CONTROL_HEIGHT = 20;

    private Map<HistoryCategory, List<HistoryEntry>> entries = Map.of();
    private HistoryCategory category = HistoryCategory.PURCHASE;

    void load(
        List<HistoryEntry> purchases,
        List<HistoryEntry> payments,
        List<HistoryEntry> deals,
        List<HistoryEntry> bills
    ) {
        entries = Map.of(
            HistoryCategory.PURCHASE,
            purchases,
            HistoryCategory.PAYMENT,
            payments,
            HistoryCategory.DEAL,
            deals,
            HistoryCategory.BILL,
            bills
        );
    }

    boolean loaded() {
        return !entries.isEmpty();
    }

    List<NavRow> navigation(Runnable onChange) {
        return Arrays.stream(HistoryCategory.values())
            .map(option -> HubPage.nav(
                HubPage.text("history." + option.name().toLowerCase()),
                () -> option == category,
                () -> {
                    category = option;
                    onChange.run();
                }
            ))
            .toList();
    }

    List<RowList.Row> rows(String query) {
        if (!loaded()) {
            return List.of(HubPage.note(HubPage.text("history.loading")));
        }

        List<RowList.Row> rows = entries.get(category).stream()
            .filter(entry -> matches(
                entry,
                query
            ))
            .map(HistoryLog::row)
            .toList();

        return rows.isEmpty()
            ? List.of(HubPage.note(HubPage.text(query.isEmpty() ? "history.empty" : "no_matches")))
            : rows;
    }

    private static boolean matches(HistoryEntry entry, String query) {
        return entry.item().toLowerCase().contains(query) || entry.counterparty().toLowerCase().contains(query);
    }

    private static RowList.Row row(HistoryEntry entry) {
        Component money = HubPage.text(
            "history.money",
            HubPage.money(entry.net()),
            HubPage.money(entry.tax())
        );

        return new SettingRow(
            label(entry),
            detail(entry),
            null,
            new StringWidget(
                0,
                0,
                Minecraft.getInstance().font.width(money),
                CONTROL_HEIGHT,
                money,
                Minecraft.getInstance().font
            )
        );
    }

    private static Component label(HistoryEntry entry) {
        if (!entry.item().isEmpty()) {
            return entry.count() > 0
                ? HubPage.text(
                    "history.item",
                    entry.item(),
                    entry.count()
                )
                : Component.literal(entry.item());
        }

        return entry.counterparty().isEmpty()
            ? HubPage.text("history.entry")
            : Component.literal(entry.counterparty());
    }

    private static Component detail(HistoryEntry entry) {
        return entry.item().isEmpty() || entry.counterparty().isEmpty()
            ? HubPage.text(
                "history.day",
                entry.day()
            )
            : HubPage.text(
                "history.day_with",
                entry.day(),
                entry.counterparty()
            );
    }
}
