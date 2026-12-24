package info.mudbourn.mmseconomy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToLongFunction;

record ShopPlace<T>(String owner, BlockPos depot, String name, List<T> items) {
    static <T> Comparator<T> itemOrder(
        boolean byPrice,
        Function<T, String> name,
        ToLongFunction<T> price
    ) {
        Comparator<T> byName = Comparator.comparing(
            name,
            String.CASE_INSENSITIVE_ORDER
        );

        return byPrice ? Comparator.comparingLong(price).thenComparing(byName) : byName;
    }

    Component label() {
        return name.isEmpty() ? Component.literal(coordinates()) : Component.literal(name);
    }

    Component detail() {
        long blocks = Math.round(Math.sqrt(distance()));

        return name.isEmpty()
            ? HubPage.text(
                "shop.detail",
                blocks,
                items.size()
            )
            : HubPage.text(
                "shop.detail_named",
                coordinates(),
                blocks,
                items.size()
            );
    }

    double distance() {
        return Minecraft.getInstance().player.distanceToSqr(Vec3.atCenterOf(depot));
    }

    private String coordinates() {
        return depot.toShortString();
    }
}
