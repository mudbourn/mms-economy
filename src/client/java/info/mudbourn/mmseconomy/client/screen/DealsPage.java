package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.economy.Currency;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.MarketRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.ShopRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.WholesaleOfferRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.WholesaleOrderRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.WholesaleRespond;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.NavRow;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class DealsPage extends HubPage {
    private enum View {
        BROWSE,
        OFFERS,
        ORDERS
    }

    private View view = View.BROWSE;
    private String lotSize = "";
    private String lotPrice = "";
    private String quantity = "";
    private String total = "";

    DealsPage(HubScreen hub) {
        super(
            hub,
            "deals"
        );
    }

    @Override
    boolean available() {
        return hub.merchant();
    }

    @Override
    boolean searchable() {
        return true;
    }

    @Override
    List<NavRow> navigation() {
        return List.of(
            viewRow(
                "deals.browse",
                View.BROWSE
            ),
            viewRow(
                "deals.offers",
                View.OFFERS
            ),
            viewRow(
                "deals.orders",
                View.ORDERS
            )
        );
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();

        if (!data().wholesale()) {
            rows.add(note(text("deals.locked")));
        }

        List<RowList.Row> found = switch (view) {
            case BROWSE -> {
                rows.add(orderFields());
                yield browseRows();
            }
            case OFFERS -> {
                rows.add(offerFields());
                yield offerRows();
            }
            case ORDERS -> orderRows();
        };
        rows.addAll(found);

        if (found.isEmpty()) {
            rows.add(note(text(hub.search().isEmpty() ? "deals.empty" : "no_matches")));
        }

        return rows;
    }

    private NavRow viewRow(String key, View target) {
        return nav(
            text(key),
            () -> view == target,
            () -> {
                view = target;
                hub.reopen();
            }
        );
    }

    private static int count(String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static Component offerLabel(WholesaleOfferRow offer) {
        return text(
            "deals.lot",
            offer.name(),
            offer.lotSize()
        );
    }

    // === Browse ===

    private RowList.Row orderFields() {
        return new SettingRow(
            text("deals.amount"),
            text("deals.amount_detail"),
            null,
            field(
                BUTTON_WIDTH,
                text("deals.quantity"),
                32,
                quantity,
                value -> quantity = value
            ),
            amountField(
                text("deals.total"),
                total,
                value -> total = value
            )
        );
    }

    private List<RowList.Row> browseRows() {
        List<RowList.Row> rows = new ArrayList<>();

        for (WholesaleOfferRow offer : data().wholesaleOffers()) {
            if (!offer.own() && (matches(offer.name()) || matches(offer.seller()))) {
                rows.add(new ItemRow(
                    offer.stack(),
                    offerLabel(offer),
                    text(
                        "deals.offer_detail",
                        money(offer.lotPrice()),
                        offer.seller()
                    ),
                    button(
                        "deals.order",
                        BUTTON_WIDTH,
                        () -> ClientPlayNetworking.send(new EconomyNetworking.WholesaleOrderOffer(
                            offer.id(),
                            count(quantity)
                        ))
                    ).enabledWhen(() -> data().wholesale() && count(quantity) > 0)
                ));
            }
        }

        Set<Integer> own = data().myListings().stream()
            .map(ShopRow::index)
            .collect(Collectors.toSet());

        for (MarketRow row : data().listings()) {
            if (!own.contains(row.index()) && (matches(row.name()) || matches(row.owner()))) {
                rows.add(new ItemRow(
                    row.stack(),
                    Component.literal(row.name()),
                    text(
                        "deals.listing_detail",
                        money(row.price()),
                        row.owner()
                    ),
                    button(
                        "deals.request",
                        BUTTON_WIDTH,
                        () -> request(row)
                    ).enabledWhen(() -> data().wholesale() && count(quantity) > 0 && requestTotal(row) > 0)
                ));
            }
        }

        return rows;
    }

    private long requestTotal(MarketRow row) {
        return total.isBlank() ? row.price() * count(quantity) : Currency.parse(total);
    }

    private void request(MarketRow row) {
        ClientPlayNetworking.send(new EconomyNetworking.WholesaleRequest(
            row.ownerId(),
            new BlockPos(
                row.x(),
                row.y(),
                row.z()
            ),
            row.dimension(),
            row.stack(),
            count(quantity),
            requestTotal(row)
        ));
    }

    // === Own offers ===

    private RowList.Row offerFields() {
        return new SettingRow(
            text("deals.new_offer"),
            text("deals.new_offer_detail"),
            null,
            field(
                BUTTON_WIDTH,
                text("deals.lot_size"),
                32,
                lotSize,
                value -> lotSize = value
            ),
            amountField(
                text("deals.lot_price"),
                lotPrice,
                value -> lotPrice = value
            ),
            button(
                "deals.add",
                BUTTON_WIDTH,
                () -> ClientPlayNetworking.send(new EconomyNetworking.WholesaleAdd(
                    count(lotSize),
                    Currency.parse(lotPrice)
                ))
            ).enabledWhen(() -> data().wholesale() && count(lotSize) > 0 && Currency.parse(lotPrice) > 0)
        );
    }

    private List<RowList.Row> offerRows() {
        List<RowList.Row> rows = new ArrayList<>();

        for (WholesaleOfferRow offer : data().wholesaleOffers()) {
            if (offer.own() && matches(offer.name())) {
                rows.add(new ItemRow(
                    offer.stack(),
                    offerLabel(offer),
                    text(
                        "deals.lot_price_detail",
                        money(offer.lotPrice())
                    ),
                    sender(
                        "deals.remove",
                        new EconomyNetworking.WholesaleRemove(offer.id())
                    ).enabledWhen(data()::wholesale)
                ));
            }
        }

        return rows;
    }

    // === Orders ===

    private List<RowList.Row> orderRows() {
        List<RowList.Row> rows = new ArrayList<>();

        for (WholesaleOrderRow order : data().wholesaleOrders()) {
            if (matches(order.name()) || matches(order.other())) {
                rows.add(new ItemRow(
                    order.stack(),
                    text(
                        order.incoming() ? "deals.from" : "deals.to",
                        order.other(),
                        order.items(),
                        order.name()
                    ),
                    orderStatus(order),
                    orderButtons(order)
                ));
            }
        }

        return rows;
    }

    private static Component orderStatus(WholesaleOrderRow order) {
        if (order.inTransit()) {
            return text(
                "deals.in_transit",
                money(order.escrow()),
                order.remaining()
            );
        }

        return text(
            order.incoming() ? "deals.awaiting_you" : "deals.awaiting_seller",
            money(order.escrow())
        );
    }

    private AbstractWidget[] orderButtons(WholesaleOrderRow order) {
        if (order.inTransit()) {
            return new AbstractWidget[0];
        }

        if (!order.incoming()) {
            return new AbstractWidget[] {
                respondButton(
                    "deals.cancel",
                    order,
                    WholesaleRespond.CANCEL
                )
            };
        }

        return new AbstractWidget[] {
            respondButton(
                "deals.accept",
                order,
                WholesaleRespond.ACCEPT
            ),
            respondButton(
                "deals.decline",
                order,
                WholesaleRespond.DECLINE
            )
        };
    }

    private LiveButton respondButton(String key, WholesaleOrderRow order, int answer) {
        return sender(
            key,
            new WholesaleRespond(
                order.id(),
                answer
            )
        ).enabledWhen(data()::wholesale);
    }
}
