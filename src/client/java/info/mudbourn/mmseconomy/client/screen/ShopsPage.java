package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.display.DisplayKind;
import info.mudbourn.mmseconomy.economy.Currency;
import info.mudbourn.mmseconomy.market.Marketplace;
import info.mudbourn.mmseconomy.market.ServerShopCategory;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.ServerShopRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.ShopRow;
import info.mudbourn.mmsrendercommon.client.panel.Dropdown;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ShopsPage extends HubPage {
    private static final int NAME_WIDTH = 130;
    private static final int CATEGORY_WIDTH = 100;

    private enum View {
        MANAGE,
        CREATE,
        DISPLAYS,
        SERVER
    }

    private enum Step {
        LISTINGS,
        PICK,
        PRICE
    }

    private View view = View.MANAGE;
    private Step step = Step.LISTINGS;
    private BlockPos depot;
    private String shopName = "";
    private String price = "";
    private int pickedSlot;
    private boolean byPrice;
    private boolean buying = true;
    private ServerShopCategory category = ServerShopCategory.UNOBTAINABLE;

    ShopsPage(HubScreen hub) {
        super(
            hub,
            "shops"
        );
    }

    @Override
    boolean available() {
        return !hub.banking() && (data().serverShop() || data().nearDepot());
    }

    @Override
    boolean searchable() {
        return activeView() == View.SERVER || activeView() == View.MANAGE && step == Step.LISTINGS;
    }

    @Override
    void opened() {
        view = View.MANAGE;
        depot = null;
        step = Step.LISTINGS;
    }

    @Override
    void updated() {
        if (view == View.SERVER && !data().serverShop()) {
            view = View.MANAGE;
        }

        if (depot != null && data().myListings().stream().noneMatch(row -> row.depot().equals(depot))) {
            depot = null;
            step = Step.LISTINGS;
        }
    }

    @Override
    List<NavRow> navigation() {
        if (!data().nearDepot()) {
            return List.of();
        }

        List<NavRow> rows = new ArrayList<>(List.of(
            viewRow(
                "shops.mine",
                View.MANAGE
            ),
            viewRow(
                "shops.new",
                View.CREATE
            ),
            viewRow(
                "shops.displays",
                View.DISPLAYS
            )
        ));

        if (data().serverShop()) {
            rows.add(viewRow(
                "shops.server",
                View.SERVER
            ));
        }

        return rows;
    }

    @Override
    List<AbstractWidget> footer() {
        if (activeView() != View.MANAGE || depot == null || step != Step.LISTINGS) {
            return List.of();
        }

        return List.of(new LiveButton(
            WIDE_BUTTON_WIDTH,
            () -> text(byPrice ? "sort.price" : "sort.name"),
            () -> {
                byPrice = !byPrice;
                hub.reopen();
            }
        ));
    }

    @Override
    List<RowList.Row> content() {
        return switch (activeView()) {
            case MANAGE -> manageRows();
            case CREATE -> createRows();
            case DISPLAYS -> displayRows();
            case SERVER -> serverRows();
        };
    }

    private View activeView() {
        return data().nearDepot() ? view : View.SERVER;
    }

    private NavRow viewRow(String key, View target) {
        return nav(
            text(key),
            () -> view == target,
            () -> {
                opened();
                view = target;
                price = "";
                hub.reopen();
            }
        );
    }

    private void go(Step next) {
        step = next;
        price = "";
        hub.reopen();
    }

    private long enteredPrice() {
        return Currency.parse(price);
    }

    private RowList.Row priceRow(LiveButton... buttons) {
        List<AbstractWidget> controls = new ArrayList<>();
        controls.add(amountField(
            text("amount_hint"),
            price,
            value -> price = value
        ));
        controls.addAll(List.of(buttons));

        return new SettingRow(
            text("shops.price"),
            null,
            null,
            controls.toArray(AbstractWidget[]::new)
        );
    }

    private List<RowList.Row> manageRows() {
        if (depot == null) {
            return shopRows();
        }

        return switch (step) {
            case LISTINGS -> listingRows();
            case PICK -> pickRows();
            case PRICE -> listRows();
        };
    }

    private List<ShopPlace<ShopRow>> shops() {
        Map<BlockPos, List<ShopRow>> places = new LinkedHashMap<>();

        for (ShopRow row : data().myListings()) {
            places.computeIfAbsent(
                row.depot(),
                key -> new ArrayList<>()
            ).add(row);
        }

        List<ShopPlace<ShopRow>> shops = new ArrayList<>();

        places.forEach((position, items) -> shops.add(new ShopPlace<>(
            "",
            position,
            items.getFirst().shopName(),
            items
        )));
        shops.sort(Comparator.comparingDouble(ShopPlace::distance));

        return shops;
    }

    private List<RowList.Row> shopRows() {
        List<RowList.Row> rows = new ArrayList<>();

        for (ShopPlace<ShopRow> shop : shops()) {
            if (matches(shop.label().getString()) || shop.items().stream().anyMatch(item -> matches(item.name()))) {
                rows.add(new SettingRow(
                    shop.label(),
                    shop.detail(),
                    null,
                    button(
                        "shops.manage",
                        BUTTON_WIDTH,
                        () -> {
                            depot = shop.depot();
                            shopName = shop.name();
                            go(Step.LISTINGS);
                        }
                    )
                ));
            }
        }

        if (rows.isEmpty()) {
            rows.add(note(text(hub.search().isEmpty() ? "shops.none" : "no_matches")));
        }

        return rows;
    }

    private List<RowList.Row> listingRows() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(new SettingRow(
            text("shops.name"),
            null,
            null,
            field(
                NAME_WIDTH,
                text("shops.name"),
                Marketplace.MAX_SHOP_NAME,
                shopName,
                value -> shopName = value
            ),
            button(
                "shops.rename",
                BUTTON_WIDTH,
                () -> ClientPlayNetworking.send(new EconomyNetworking.RenameShop(
                    depot,
                    shopName
                ))
            )
        ));
        rows.add(new SettingRow(
            text("shops.listings"),
            null,
            null,
            button(
                "shops.list_new",
                BUTTON_WIDTH,
                () -> go(Step.PICK)
            ),
            button(
                "back",
                BUTTON_WIDTH,
                () -> {
                    depot = null;
                    hub.reopen();
                }
            )
        ));

        data().myListings().stream()
            .filter(row -> row.depot().equals(depot) && matches(row.name()))
            .sorted(ShopPlace.itemOrder(
                byPrice,
                ShopRow::name,
                ShopRow::price
            ))
            .forEach(row -> rows.add(new ItemRow(
                row.stack(),
                Component.literal(row.name()),
                text(
                    "shops.stock",
                    money(row.price()),
                    row.stock()
                ),
                sender(
                    "shops.unlist",
                    new EconomyNetworking.Unlist(row.index())
                )
            )));

        return rows;
    }

    private List<RowList.Row> pickRows() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(new SettingRow(
            text("shops.pick"),
            null,
            null,
            button(
                "back",
                BUTTON_WIDTH,
                () -> go(Step.LISTINGS)
            )
        ));

        for (int line = 1; line <= 4; line++) {
            rows.add(new SlotRow(
                line % 4 * SlotRow.SLOTS,
                slot -> {
                    pickedSlot = slot;
                    go(Step.PRICE);
                }
            ));
        }

        return rows;
    }

    private List<RowList.Row> listRows() {
        ItemStack stack = SlotRow.inventoryStack(pickedSlot);
        LiveButton back = button(
            "back",
            BUTTON_WIDTH,
            () -> go(Step.PICK)
        );

        if (stack.isEmpty()) {
            return List.of(new SettingRow(
                text("shops.gone"),
                null,
                null,
                back
            ));
        }

        return List.of(
            new ItemRow(
                stack.copy(),
                stack.getHoverName(),
                text("shops.price_each"),
                back
            ),
            priceRow(
                listButton(
                    "shops.list",
                    BUTTON_WIDTH,
                    Step.LISTINGS
                ),
                listButton(
                    "shops.list_more",
                    WIDE_BUTTON_WIDTH,
                    Step.PICK
                )
            )
        );
    }

    private LiveButton listButton(String key, int width, Step next) {
        return button(
            key,
            width,
            () -> {
                ClientPlayNetworking.send(new EconomyNetworking.ListItem(
                    enteredPrice(),
                    depot,
                    pickedSlot
                ));
                go(next);
            }
        ).enabledWhen(() -> enteredPrice() > 0 && !SlotRow.inventoryStack(pickedSlot).isEmpty());
    }

    private List<RowList.Row> createRows() {
        return List.of(
            header("shops.new"),
            note(text("shops.new_wall")),
            note(text("shops.new_hold")),
            priceRow(button(
                "shops.open",
                WIDE_BUTTON_WIDTH,
                () -> {
                    ClientPlayNetworking.send(new EconomyNetworking.ListItem(
                        enteredPrice(),
                        null,
                        -1
                    ));
                    opened();
                    hub.reopen();
                }
            ).enabledWhen(() -> enteredPrice() > 0))
        );
    }

    private List<RowList.Row> displayRows() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(note(text("shops.displays_hint")));

        Arrays.stream(DisplayKind.values())
            .filter(DisplayKind::available)
            .forEach(kind -> {
                ItemStack stack = new ItemStack(kind.item());
                rows.add(new ItemRow(
                    stack,
                    stack.getHoverName(),
                    text(
                        "shops.display_detail",
                        money(displayFee(kind)),
                        kind.base()
                    ),
                    sender(
                        "buy",
                        new EconomyNetworking.RequestDisplay(kind)
                    )
                ));
            });

        return rows;
    }

    private long displayFee(DisplayKind kind) {
        List<Long> fees = data().displayFees();

        return kind.ordinal() < fees.size() ? fees.get(kind.ordinal()) : 0L;
    }

    private List<RowList.Row> serverRows() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(new SettingRow(
            text(buying ? "server.buying" : "server.selling"),
            text(buying ? "server.buying_detail" : "server.selling_detail"),
            null,
            new Dropdown<>(
                hub,
                CATEGORY_WIDTH,
                () -> List.of(ServerShopCategory.values()),
                () -> category,
                option -> text("server." + option.name().toLowerCase()),
                option -> {
                    category = option;
                    hub.reopen();
                }
            ),
            button(
                buying ? "server.to_sell" : "server.to_buy",
                BUTTON_WIDTH,
                () -> {
                    buying = !buying;
                    hub.reopen();
                }
            )
        ));

        if (!data().nearDepot()) {
            rows.add(note(text("server.browse")));
        }

        List<ServerShopRow> stock = data().shopCatalog().stream()
            .filter(row -> row.category() == category.ordinal() && matches(row.name()))
            .toList();
        stock.forEach(row -> rows.add(serverRow(row)));

        if (stock.isEmpty()) {
            rows.add(note(text(hub.search().isEmpty() ? "server.empty" : "no_matches")));
        }

        return rows;
    }

    private RowList.Row serverRow(ServerShopRow row) {
        Component label = Component.literal(row.name());
        ItemStack stack = ItemRow.stack(row.itemId());

        if (!buying) {
            return new ItemRow(
                stack,
                label,
                text(
                    "server.pays",
                    money(row.sell())
                ),
                sender(
                    "sell",
                    new EconomyNetworking.ServerSell(
                        row.itemId(),
                        1
                    )
                ).enabledWhen(data()::nearDepot)
            );
        }

        return new ItemRow(
            stack,
            label,
            row.stock() > 0
                ? text(
                    "shops.stock",
                    money(row.buyPrice()),
                    row.stock()
                )
                : text(
                    "server.minted",
                    money(row.buyPrice())
                ),
            sender(
                "buy",
                new EconomyNetworking.ServerBuy(
                    row.itemId(),
                    1
                )
            ).enabledWhen(data()::nearDepot)
        );
    }
}
