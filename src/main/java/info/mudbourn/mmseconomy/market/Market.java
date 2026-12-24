package info.mudbourn.mmseconomy.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import info.mudbourn.mmseconomy.account.Accounts;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// The global registry of shop listings, saved on the overworld so buyers can browse while owners are offline.
public final class Market extends SavedData {

    public static final Codec<Market> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        ShopListing.CODEC.listOf().fieldOf("listings").forGetter(market -> market.listings),
        Codec.unboundedMap(Codec.STRING, Codec.STRING)
            .optionalFieldOf("shopNames", Map.of())
            .forGetter(market -> market.shopNames)
    ).apply(instance, Market::new));

    public static final SavedDataType<Market> TYPE = new SavedDataType<>(
        Identifier.withDefaultNamespace("mms_economy_market"),
        Market::new,
        CODEC,
        DataFixTypes.LEVEL);

    private final List<ShopListing> listings;

    // Owner-chosen shop names keyed by dimension and depot anchor.
    private final Map<String, String> shopNames;

    public Market() {
        this.listings = new ArrayList<>();
        this.shopNames = new HashMap<>();
    }

    public Market(List<ShopListing> listings, Map<String, String> shopNames) {
        this.listings = new ArrayList<>(listings);
        this.shopNames = new HashMap<>(shopNames);
    }

    public static Market get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    // A read-only live view of every listing, in index order.
    public List<ShopListing> all() {
        return Collections.unmodifiableList(listings);
    }

    public boolean depotClosedTo(
        ServerPlayer player,
        BlockPos depot
    ) {
        return listings.stream()
            .anyMatch(listing -> listing.depot().equals(depot) && !Accounts.manages(
                player,
                listing.owner()));
    }

    public boolean ownsAnyAt(BlockPos depot, UUID owner) {
        return listings.stream()
            .anyMatch(listing -> listing.depot().equals(depot) && listing.owner().equals(owner));
    }

    private static String shopKey(String dimension, BlockPos depot) {
        return dimension + "|" + depot.getX() + "," + depot.getY() + "," + depot.getZ();
    }

    // The shop's custom name, or an empty string when the owner has not named it.
    public String shopName(String dimension, BlockPos depot) {
        return shopNames.getOrDefault(shopKey(dimension, depot), "");
    }

    // Sets or, with a blank name, clears a shop's custom name.
    public void renameShop(String dimension, BlockPos depot, String name) {
        if (name.isBlank()) {
            shopNames.remove(shopKey(dimension, depot));
        } else {
            shopNames.put(shopKey(dimension, depot), name);
        }
        setDirty();
    }

    // Removes and returns the listings at a depot, for parking them.
    public List<ShopListing> extractAt(String dimension, BlockPos depot) {
        List<ShopListing> taken = listings.stream()
            .filter(listing -> listing.depot().equals(depot) && listing.dimension().equals(dimension))
            .toList();
        removeIf(taken::contains);
        return taken;
    }

    // Removes and returns a shop's custom name, or an empty string when it has none.
    public String takeShopName(String dimension, BlockPos depot) {
        String name = shopNames.remove(shopKey(dimension, depot));
        setDirty();
        return name == null ? "" : name;
    }

    public void add(ShopListing listing) {
        listings.add(listing);
        setDirty();
    }

    public void removeAt(int index) {
        if (index >= 0 && index < listings.size()) {
            listings.remove(index);
            setDirty();
        }
    }

    // Drops every listing matching the predicate, returning how many were removed.
    public int removeIf(java.util.function.Predicate<ShopListing> predicate) {
        int before = listings.size();
        if (listings.removeIf(predicate)) {
            setDirty();
        }
        return before - listings.size();
    }
}
