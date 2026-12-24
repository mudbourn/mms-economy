package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.network.EconomyNetworking;
import info.mudbourn.mmseconomy.network.EconomyNetworking.LoanRow;
import info.mudbourn.mmseconomy.registry.ModItems;
import info.mudbourn.mmsrendercommon.client.panel.RowList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class LoansPage extends HubPage {
    LoansPage(HubScreen hub) {
        super(
            hub,
            "loans"
        );
    }

    @Override
    boolean available() {
        return hub.banking();
    }

    @Override
    List<RowList.Row> content() {
        List<RowList.Row> rows = new ArrayList<>();
        rows.add(note(data().bankLoanTerms().isEmpty()
            ? text("loans.not_lending")
            : text(
                "loans.lending",
                data().bankLoanTerms()
            )));

        if (data().loans().isEmpty()) {
            rows.add(note(text("loans.none")));
        }

        data().loans().forEach(loan -> rows.add(loanRow(loan)));

        return rows;
    }

    private RowList.Row loanRow(LoanRow loan) {
        String[] parts = loan.text().split(
            ", ",
            2
        );
        Component label = Component.literal(parts[0]);
        String terms = parts.length > 1 ? parts[1] : "";
        ItemStack icon = new ItemStack(ModItems.LOAN_DEED);

        if (!loan.owed()) {
            return new ItemRow(
                icon,
                label,
                Component.literal(terms)
            );
        }

        return new ItemRow(
            icon,
            label,
            text(
                "loans.owed",
                terms,
                money(loan.payoff())
            ),
            sender(
                "loans.pay_off",
                new EconomyNetworking.LoanRepay(loan.id())
            ).enabledWhen(() -> data().balance() >= loan.payoff())
        );
    }
}
