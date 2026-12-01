package info.mudbourn.mmseconomy.display;

import info.mudbourn.mmseconomy.MmsEconomy;
import info.mudbourn.mmseconomy.registry.ModItems;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

// Every shop display type, in the order the Shops tab lists them.
public enum DisplayKind {
    FRAME("Shop frame", "glow item frame", null),
    MANNEQUIN("Shop mannequin", "armor stand", null),
    SHELF("Shop shelf", "Furnish shelf", "shelves"),
    SHOWCASE("Shop showcase", "Furnish showcase", "showcases");

    private static final String FURNISH = "furnish";

    private final String label;

    private final String base;

    private final TagKey<Item> furnishTag;

    DisplayKind(String label, String base, String furnishTag) {
        this.label = label;
        this.base = base;
        this.furnishTag = furnishTag == null
            ? null
            : TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(FURNISH, furnishTag));
    }

    public String label() {
        return label;
    }

    // The item crafted with redstone into this display.
    public String base() {
        return base;
    }

    // The Furnish item tag of the blocks this kind locks, null for the entity displays.
    public TagKey<Item> furnishTag() {
        return furnishTag;
    }

    // True when the mod this kind builds on is installed.
    public boolean available() {
        return furnishTag == null || FabricLoader.getInstance().isModLoaded(FURNISH);
    }

    public long fee() {
        return switch (this) {
            case FRAME -> MmsEconomy.config().displayFrameFeePice;
            case MANNEQUIN -> MmsEconomy.config().displayMannequinFeePice;
            case SHELF -> MmsEconomy.config().displayShelfFeePice;
            case SHOWCASE -> MmsEconomy.config().displayShowcaseFeePice;
        };
    }

    public Item item() {
        return switch (this) {
            case FRAME -> ModItems.SHOP_FRAME;
            case MANNEQUIN -> ModItems.SHOP_MANNEQUIN;
            case SHELF -> ModItems.SHOP_SHELF;
            case SHOWCASE -> ModItems.SHOP_SHOWCASE;
        };
    }
}
