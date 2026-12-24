package info.mudbourn.mmseconomy.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import info.mudbourn.mmseconomy.account.Accounts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

// Every depot by id, plus the items waiting for their owners to log in.
public final class Depots extends SavedData {

    public static final Codec<Depots> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        DepotRecord.CODEC.listOf().fieldOf("records").forGetter(depots -> new ArrayList<>(depots.records.values())),
        Codec.unboundedMap(Codec.STRING, ItemStack.CODEC.listOf())
            .optionalFieldOf("pending", Map.of())
            .forGetter(depots -> depots.pending)
    ).apply(instance, Depots::new));

    public static final SavedDataType<Depots> TYPE = new SavedDataType<>(
        Identifier.withDefaultNamespace("mms_economy_depots"),
        Depots::new,
        CODEC,
        DataFixTypes.LEVEL);

    private final Map<UUID, DepotRecord> records = new LinkedHashMap<>();

    private final Map<String, List<ItemStack>> pending = new HashMap<>();

    public Depots() {
    }

    public Depots(List<DepotRecord> records, Map<String, List<ItemStack>> pending) {
        records.forEach(record -> this.records.put(record.id, record));
        pending.forEach((owner, stacks) -> this.pending.put(owner, new ArrayList<>(stacks)));
    }

    public static Depots get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public DepotRecord find(UUID id) {
        return records.get(id);
    }

    public DepotRecord create(UUID id, UUID owner, String ownerName) {
        DepotRecord record = new DepotRecord(id, owner, ownerName);
        records.put(id, record);
        setDirty();
        return record;
    }

    public void remove(UUID id) {
        records.remove(id);
        setDirty();
    }

    public List<DepotRecord> ownedBy(UUID owner) {
        return records.values().stream().filter(record -> record.owner.equals(owner)).toList();
    }

    public DepotRecord at(
        String dimension,
        BlockPos pos
    ) {
        return records.values().stream()
            .filter(record -> pos.equals(record.pos) && dimension.equals(record.dimension))
            .findFirst()
            .orElse(null);
    }

    public List<DepotRecord> managedBy(ServerPlayer player) {
        return records.values().stream()
            .filter(record -> Accounts.manages(
                player,
                record.owner))
            .toList();
    }

    // Keeps a stack for an owner who is offline until their next join.
    public void hold(UUID owner, ItemStack stack) {
        pending.computeIfAbsent(owner.toString(), key -> new ArrayList<>()).add(stack);
        setDirty();
    }

    public List<ItemStack> claimFor(ServerPlayer player) {
        List<ItemStack> claimed = new ArrayList<>();
        for (String owner : List.copyOf(pending.keySet())) {
            UUID id = UUID.fromString(owner);
            if (Accounts.manages(
                player,
                id)) {
                claimed.addAll(claim(id));
            }
        }
        return claimed;
    }

    private List<ItemStack> claim(UUID owner) {
        List<ItemStack> held = pending.remove(owner.toString());
        if (held == null) {
            return List.of();
        }
        setDirty();
        return held;
    }
}
