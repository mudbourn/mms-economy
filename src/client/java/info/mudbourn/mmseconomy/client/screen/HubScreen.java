package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.economy.Currency;
import info.mudbourn.mmseconomy.history.HistoryEntry;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.OpenHub;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class HubScreen extends EconomyScreen {
    private static final int MODE_MERCHANT = 1;
    private static final int MODE_BANKING = 2;
    private static final int TAB_WIDTH = 76;
    private static final int SEARCH_WIDTH = 140;

    private final MarketPage market = new MarketPage(this);
    private final HistoryPage history = new HistoryPage(this);
    private final List<HubPage> pages = List.of(
        market,
        new BankPage(this),
        new ShopsPage(this),
        new DealsPage(this),
        new BondsPage(this),
        new LoansPage(this),
        history,
        new AdminPage(this)
    );

    private OpenHub data;
    private HubPage page;

    public HubScreen(OpenHub data) {
        super(Component.translatable("gui.mms_economy.hub"));
        this.data = data;
        page = firstPage();
        focusShop();
    }

    public void apply(OpenHub data) {
        this.data = data;
        focusShop();

        if (!page.available()) {
            page = firstPage();
        }

        page.updated();
        rebuildWidgets();
    }

    public void applyHistory(
        List<HistoryEntry> purchases,
        List<HistoryEntry> payments,
        List<HistoryEntry> deals,
        List<HistoryEntry> bills
    ) {
        history.load(
            purchases,
            payments,
            deals,
            bills
        );

        if (page == history) {
            reopen();
        }
    }

    @Override
    protected int buildHeader() {
        List<HubPage> tabs = pages.stream()
            .filter(HubPage::available)
            .toList();
        int tabWidth = Math.min(
            TAB_WIDTH,
            (width - GAP * (tabs.size() + 1)) / tabs.size()
        );
        int x = GAP;

        for (HubPage tab : tabs) {
            NavButton button = new NavButton(
                tab.title(),
                tabWidth,
                true,
                () -> page == tab,
                () -> select(tab)
            );
            button.setPosition(
                x,
                GAP
            );
            addRenderableWidget(button);
            x += tabWidth + GAP;
        }

        StringWidget balance = new StringWidget(
            Component.translatable(
                "gui.mms_economy.hub.balance",
                Currency.format(data.balance())
            ),
            font
        );
        balance.setPosition(
            GAP * 2,
            BAR_HEIGHT + 6
        );
        addRenderableOnly(balance);

        if (page.searchable()) {
            addSearch(
                width - SEARCH_WIDTH - GAP,
                BAR_HEIGHT,
                SEARCH_WIDTH
            );
        }

        return BAR_HEIGHT * 2 - GAP;
    }

    @Override
    protected List<NavRow> navigation() {
        return page.navigation();
    }

    @Override
    protected List<RowList.Row> content() {
        return page.content();
    }

    @Override
    protected List<AbstractWidget> footer() {
        List<AbstractWidget> buttons = new ArrayList<>(page.footer());
        buttons.add(new LiveButton(
            100,
            () -> CommonComponents.GUI_DONE,
            this::onClose
        ));

        return buttons;
    }

    @Override
    public void onClose() {
        ClientPlayNetworking.send(new EconomyNetworking.CloseHub());
        super.onClose();
    }

    OpenHub data() {
        return data;
    }

    String search() {
        return query();
    }

    boolean banking() {
        return data.mode() == MODE_BANKING;
    }

    boolean merchant() {
        return data.mode() == MODE_MERCHANT;
    }

    void reopen() {
        rebuildWidgets();
        showRows(false);
    }

    private void select(HubPage target) {
        page = target;
        clearQuery();
        page.opened();
        reopen();
    }

    private HubPage firstPage() {
        return pages.stream()
            .filter(HubPage::available)
            .findFirst()
            .orElse(history);
    }

    private void focusShop() {
        if (data.focusOwner().isEmpty() || !market.available()) {
            return;
        }

        page = market;
        clearQuery();
        market.focus(
            data.focusOwner(),
            data.focusDepot()
        );
    }
}
