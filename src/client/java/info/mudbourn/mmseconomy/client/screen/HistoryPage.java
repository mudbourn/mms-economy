package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.history.HistoryEntry;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.List;

final class HistoryPage extends HubPage {
    private final HistoryLog log = new HistoryLog();

    HistoryPage(HubScreen hub) {
        super(
            hub,
            "history"
        );
    }

    void load(
        List<HistoryEntry> purchases,
        List<HistoryEntry> payments,
        List<HistoryEntry> deals,
        List<HistoryEntry> bills
    ) {
        log.load(
            purchases,
            payments,
            deals,
            bills
        );
    }

    @Override
    boolean available() {
        return true;
    }

    @Override
    boolean searchable() {
        return true;
    }

    @Override
    void opened() {
        if (!log.loaded()) {
            ClientPlayNetworking.send(new EconomyNetworking.RequestHistory());
        }
    }

    @Override
    List<NavRow> navigation() {
        return log.navigation(hub::reopen);
    }

    @Override
    List<RowList.Row> content() {
        return log.rows(hub.search());
    }
}
