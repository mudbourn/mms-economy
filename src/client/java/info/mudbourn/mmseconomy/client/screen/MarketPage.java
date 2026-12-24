package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.MarketRow;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class MarketPage extends HubPage {
    private record PlaceKey(String owner, BlockPos depot) {
    }

    private String owner;
    private BlockPos depot;
    private boolean farthestFirst;
    private boolean byPrice;

    MarketPage(HubScreen hub) {
        super(
            hub,
            "market"
        );
    }

    void focus(String owner, BlockPos depot) {
        this.owner = owner;
        this.depot = depot;
    }

    @Override
    boolean available() {
        return !hub.banking();
    }

    @Override
    boolean searchable() {
        return true;
    }

    @Override
    void opened() {
        focus(
            null,
            null
        );
    }

    @Override
    List<NavRow> navigation() {
        List<NavRow> rows = new ArrayList<>();
        rows.add(ownerRow(
            text("market.all"),
            null
        ));

        data().listings().stream()
            .map(MarketRow::owner)
            .distinct()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .forEach(name -> rows.add(ownerRow(
                Component.literal(name),
                name
            )));

        return rows;
    }

    @Override
    List<AbstractWidget> footer() {
        return List.of(
            new LiveButton(
                WIDE_BUTTON_WIDTH,
                () -> text(farthestFirst ? "market.farthest" : "market.closest"),
                () -> {
                    farthestFirst = !farthestFirst;
                    hub.reopen();
                }
            ),
            new LiveButton(
                WIDE_BUTTON_WIDTH,
                () -> text(byPrice ? "sort.price" : "sort.name"),
                () -> {
                    byPrice = !byPrice;
                    hub.reopen();
                }
            )
        );
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(note(hint()));

        for (ShopPlace<MarketRow> shop : shops()) {
            rows.add(shopRow(shop));

            if (depot != null || !hub.search().isEmpty()) {
                shop.items().forEach(item -> rows.add(itemRow(item)));
            }
        }

        if (rows.size() == 1) {
            rows.add(note(text(hub.search().isEmpty() ? "market.empty" : "no_matches")));
        }

        return rows;
    }

    private NavRow ownerRow(Component label, String name) {
        return nav(
            label,
            () -> Objects.equals(
                owner,
                name
            ),
            () -> view(
                name,
                null
            )
        );
    }

    private void view(String owner, BlockPos depot) {
        focus(
            owner,
            depot
        );
        hub.reopen();
    }

    private Component hint() {
        if (data().nearDepot()) {
            return text("market.hint_depot");
        }

        boolean inReach = data().listings().stream().anyMatch(MarketRow::buyable);

        return text(inReach ? "market.hint_reach" : "market.hint_browse");
    }

    private List<ShopPlace<MarketRow>> shops() {
        Map<PlaceKey, List<MarketRow>> places = new LinkedHashMap<>();

        for (MarketRow row : data().listings()) {
            if (shown(row)) {
                places.computeIfAbsent(
                    new PlaceKey(
                        row.owner(),
                        position(row)
                    ),
                    key -> new ArrayList<>()
                ).add(row);
            }
        }

        List<ShopPlace<MarketRow>> shops = new ArrayList<>();

        places.forEach((key, items) -> {
            items.sort(ShopPlace.itemOrder(
                byPrice,
                MarketRow::name,
                MarketRow::price
            ));
            shops.add(new ShopPlace<>(
                key.owner(),
                key.depot(),
                items.getFirst().shopName(),
                items
            ));
        });

        Comparator<ShopPlace<MarketRow>> closest = Comparator.comparingDouble(ShopPlace::distance);
        shops.sort(farthestFirst ? closest.reversed() : closest);

        return shops;
    }

    private boolean shown(MarketRow row) {
        return (owner == null || owner.equals(row.owner()))
            && (depot == null || depot.equals(position(row)))
            && (matches(row.name()) || matches(row.shopName()) || matches(row.owner()));
    }

    private static BlockPos position(MarketRow row) {
        return new BlockPos(
            row.x(),
            row.y(),
            row.z()
        );
    }

    private RowList.Row shopRow(ShopPlace<MarketRow> shop) {
        Component label = owner == null
            ? text(
                "shop.owned",
                shop.label(),
                shop.owner()
            )
            : shop.label();

        if (depot == null) {
            return new SettingRow(
                label,
                shop.detail(),
                null,
                button(
                    "view",
                    BUTTON_WIDTH,
                    () -> view(
                        shop.owner(),
                        shop.depot()
                    )
                )
            );
        }

        return new SettingRow(
            label,
            shop.detail(),
            null,
            sender(
                "market.book",
                new EconomyNetworking.RequestShopBook(
                    shop.owner(),
                    shop.depot()
                )
            ),
            button(
                "back",
                BUTTON_WIDTH,
                () -> view(
                    owner,
                    null
                )
            )
        );
    }

    private RowList.Row itemRow(MarketRow row) {
        return new ItemRow(
            row.stack(),
            Component.literal(row.name()),
            row.buyable()
                ? text(
                    "market.in_reach",
                    money(row.price())
                )
                : money(row.price()),
            sender(
                "buy",
                new EconomyNetworking.BuyListing(row.index())
            ).enabledWhen(row::buyable)
        );
    }
}
