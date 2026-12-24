package info.mudbourn.mmseconomy.display;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import info.mudbourn.mmseconomy.market.DepotRecord;
import info.mudbourn.mmseconomy.market.DepotShops;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

// Furnish blocks locked to an owner as shop displays, by dimension and position.
public final class BoundDisplays extends SavedData {

    public record Entry(
        String dimension,
        BlockPos pos,
        UUID depot,
        UUID owner,
        DisplayKind kind
    ) {

        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(Entry::dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            UUIDUtil.CODEC.fieldOf("depot").forGetter(Entry::depot),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Entry::owner),
            Codec.STRING.xmap(DisplayKind::valueOf, DisplayKind::name).fieldOf("kind").forGetter(Entry::kind)
        ).apply(instance, Entry::new));
    }

    private record Key(String dimension, long pos) {
    }

    public static final Codec<BoundDisplays> CODEC = Entry.CODEC.listOf().xmap(
        BoundDisplays::new,
        bound -> List.copyOf(bound.entries.values()));

    public static final SavedDataType<BoundDisplays> TYPE = new SavedDataType<>(
        Identifier.withDefaultNamespace("mms_economy_bound_displays"),
        BoundDisplays::new,
        CODEC,
        DataFixTypes.LEVEL);

    private final Map<Key, Entry> entries = new HashMap<>();

    public BoundDisplays() {
    }

    private BoundDisplays(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(new Key(entry.dimension(), entry.pos().asLong()), entry));
    }

    public static BoundDisplays get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static Key key(ServerLevel level, BlockPos pos) {
        return new Key(level.dimension().identifier().toString(), pos.asLong());
    }

    // True when the block at pos is the Furnish block the kind locks.
    public static boolean matches(BlockState state, DisplayKind kind) {
        return kind.furnishTag() != null && state.getBlock().asItem().getDefaultInstance().is(kind.furnishTag());
    }

    // True when a block is recorded at pos, without checking the block itself.
    public boolean isBound(ServerLevel level, BlockPos pos) {
        return !entries.isEmpty() && entries.containsKey(key(level, pos));
    }

    // The lock on the block at pos, dropping and refunding a lock whose block is gone.
    public Entry find(ServerLevel level, BlockPos pos) {
        Entry entry = entries.get(key(level, pos));
        if (entry == null || matches(level.getBlockState(pos), entry.kind())) {
            return entry;
        }
        release(level, pos);
        return null;
    }

    public void bind(
        ServerLevel level,
        BlockPos pos,
        DepotRecord depot,
        DisplayKind kind
    ) {
        Entry entry = new Entry(
            level.dimension().identifier().toString(),
            pos.immutable(),
            depot.id,
            depot.owner,
            kind);

        entries.put(
            key(
                level,
                pos),
            entry);
        setDirty();
    }

    // Removes the lock at pos and returns its display item to the owner.
    public void release(ServerLevel level, BlockPos pos) {
        Entry entry = entries.remove(key(level, pos));
        if (entry == null) {
            return;
        }
        setDirty();
        MinecraftServer server = level.getServer();
        DepotShops.give(
            server,
            Displays.owner(
                server,
                entry.depot(),
                entry.owner()),
            new ItemStack(entry.kind().item()));
    }
}
