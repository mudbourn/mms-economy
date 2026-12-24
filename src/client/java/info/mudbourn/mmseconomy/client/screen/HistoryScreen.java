package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.history.HistoryEntry;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class HistoryScreen extends EconomyScreen {
    private static final int SEARCH_WIDTH = 140;

    private final HistoryLog log = new HistoryLog();

    public HistoryScreen(
        List<HistoryEntry> purchases,
        List<HistoryEntry> payments,
        List<HistoryEntry> deals,
        List<HistoryEntry> bills
    ) {
        super(Component.translatable("gui.mms_economy.history"));
        log.load(
            purchases,
            payments,
            deals,
            bills
        );
    }

    @Override
    protected int buildHeader() {
        StringWidget heading = new StringWidget(
            title,
            font
        );
        heading.setPosition(
            GAP * 2,
            10
        );
        addRenderableOnly(heading);
        addSearch(
            width - SEARCH_WIDTH - GAP,
            GAP,
            SEARCH_WIDTH
        );

        return BAR_HEIGHT;
    }

    @Override
    protected List<NavRow> navigation() {
        return log.navigation(() -> showRows(false));
    }

    @Override
    protected List<RowList.Row> content() {
        return log.rows(query());
    }

    @Override
    protected List<AbstractWidget> footer() {
        return List.of(new LiveButton(
            100,
            () -> CommonComponents.GUI_DONE,
            this::onClose
        ));
    }
}
