package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.network.EconomyNetworking.LibraryRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

final class AdminPage extends HubPage {
    AdminPage(HubScreen hub) {
        super(
            hub,
            "admin"
        );
    }

    @Override
    boolean available() {
        return data().admin();
    }

    @Override
    boolean searchable() {
        return true;
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(new SettingRow(
            text("admin.treasury"),
            money(data().treasury()),
            null
        ));
        rows.add(header("admin.bought"));

        List<LibraryRow> library = data().library().stream()
            .filter(row -> matches(row.name()))
            .toList();

        for (LibraryRow row : library) {
            rows.add(new ItemRow(
                ItemRow.stack(row.itemId()),
                Component.literal(row.name()),
                text(
                    "admin.counts",
                    row.bought(),
                    row.count()
                )
            ));
        }

        if (library.isEmpty()) {
            rows.add(note(text(hub.search().isEmpty() ? "admin.empty" : "no_matches")));
        }

        return rows;
    }
}
