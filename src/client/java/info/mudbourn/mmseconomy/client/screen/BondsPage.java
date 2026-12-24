package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.economy.BondPaper;
import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.BondOfferingRow;
import info.mudbourn.mmseconomy.network.EconomyNetworking.VaultBondRow;
import info.mudbourn.mmseconomy.registry.ModItems;
import info.mudbourn.mmsrendercommon.client.panel.LiveButton;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import info.mudbourn.mmsrendercommon.client.panel.SettingRow;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class BondsPage extends HubPage {
    BondsPage(HubScreen hub) {
        super(
            hub,
            "bonds"
        );
    }

    @Override
    boolean available() {
        return hub.banking();
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(header("bonds.offered"));

        for (BondOfferingRow offering : data().offerings()) {
            rows.add(offeringRow(offering));
        }

        if (data().offerings().isEmpty()) {
            rows.add(note(text("bonds.none_offered")));
        }

        rows.add(header("bonds.vault"));
        rows.add(new SettingRow(
            text("bonds.carried"),
            text("bonds.carried_detail"),
            null,
            sender(
                "bonds.store",
                new EconomyNetworking.BondVault()
            )
        ));

        for (VaultBondRow held : data().vault()) {
            rows.add(new ItemRow(
                new ItemStack(ModItems.BOND),
                text("bonds.vaulted"),
                Component.literal(held.text()),
                sender(
                    "bonds.take_out",
                    new EconomyNetworking.BondWithdraw(held.index())
                )
            ));
        }

        if (data().vault().isEmpty()) {
            rows.add(note(text("bonds.none_vaulted")));
        }

        return rows;
    }

    private RowList.Row offeringRow(BondOfferingRow offering) {
        return new ItemRow(
            new ItemStack(ModItems.BOND),
            text(
                "bonds.offering",
                offering.issuer(),
                money(offering.principal())
            ),
            text(
                "bonds.terms",
                BondPaper.percent(offering.couponBps()),
                offering.couponDays(),
                offering.termDays(),
                offering.remaining()
            ),
            offeringButton(offering)
        );
    }

    private LiveButton offeringButton(BondOfferingRow offering) {
        if (offering.own()) {
            return sender(
                "bonds.withdraw",
                new EconomyNetworking.BondCancel(offering.id())
            );
        }

        return sender(
            "bonds.invest",
            new EconomyNetworking.BondBuy(offering.id())
        ).enabledWhen(() -> data().balance() >= offering.principal());
    }
}
