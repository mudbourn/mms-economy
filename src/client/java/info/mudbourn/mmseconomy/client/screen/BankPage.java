package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.economy.Chips;
import info.mudbourn.mmseconomy.economy.Currency;
import info.mudbourn.mmseconomy.economy.Gems;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

final class BankPage extends HubPage {
    private String amount = "";

    BankPage(HubScreen hub) {
        super(
            hub,
            "bank"
        );
    }

    @Override
    boolean available() {
        return hub.banking();
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();

        if (data().bankOccupiedByOther()) {
            rows.add(note(text("bank.occupied")));
        }

        rows.add(new SettingRow(
            text("bank.pocket"),
            money(data().pocket()),
            null
        ));
        rows.add(new SettingRow(
            text("bank.amount"),
            null,
            null,
            amountField(
                text("amount_hint"),
                amount,
                value -> amount = value
            ),
            actionButton(
                "bank.deposit",
                true,
                false
            ),
            actionButton(
                "bank.withdraw",
                false,
                false
            )
        ));

        if (Chips.casinoLoaded() && data().admin()) {
            rows.add(new SettingRow(
                text("bank.chips"),
                text("bank.chips_detail"),
                null,
                actionButton(
                    "bank.cash_chips",
                    true,
                    true
                )
            ));
        }

        rows.add(header("bank.rates"));
        rows.add(note(text(
            "bank.ratio",
            data().coltRatio()
        )));
        rows.add(note(text(
            "bank.interest",
            data().interestPercent(),
            data().interestDays()
        )));
        rows.add(note(text(
            "bank.blocks",
            Gems.blockUnits()
        )));
        rows.add(note(text("bank.reach")));

        return rows;
    }

    private LiveButton actionButton(String key, boolean deposit, boolean chips) {
        return button(
            key,
            BUTTON_WIDTH,
            () -> ClientPlayNetworking.send(new EconomyNetworking.BankAction(
                deposit,
                chips,
                Currency.parse(amount)
            ))
        ).enabledWhen(() -> data().hasBank() && !data().bankOccupiedByOther() && Currency.parse(amount) > 0);
    }
}
