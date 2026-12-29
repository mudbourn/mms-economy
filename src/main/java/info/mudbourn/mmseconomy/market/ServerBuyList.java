package info.mudbourn.mmseconomy.market;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import info.mudbourn.mmseconomy.MmsEconomy;
import info.mudbourn.mmseconomy.economy.Chips;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ServerBuyList {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String FILE_NAME = "mms_economy_buylist.json";

    private static final String SEEDED_FILE_NAME = "mms_economy_buylist_seeded.json";

    public record Entry(long sell, ServerShopCategory category, int limit) {
    }

    private static Map<String, Entry> entries = new LinkedHashMap<>();

    private static boolean loaded;

    private ServerBuyList() {
    }

    public static void load() {
        loaded = false;
        Path path = filePath(FILE_NAME);

        if (!Files.exists(path)) {
            entries = new LinkedHashMap<>();
            loaded = true;
            save();
            return;
        }

        try {
            entries = parse(Files.readString(path));
            dropChips();
            loaded = true;
            save();
        } catch (IOException e) {
            MmsEconomy.LOGGER.error(
                "Failed to read {}",
                FILE_NAME,
                e
            );
            entries = new LinkedHashMap<>();
        }
    }

    public static void seed(String source, Map<String, Entry> offered) {
        if (!loaded) {
            load();
        }

        if (!loaded) {
            return;
        }

        Map<String, Set<String>> seeded = entries.isEmpty() ? new LinkedHashMap<>() : readSeeded();

        if (seeded == null) {
            return;
        }

        Set<String> known = seeded.computeIfAbsent(
            source,
            key -> new LinkedHashSet<>()
        );
        boolean entriesChanged = false;
        boolean seededChanged = false;

        for (Map.Entry<String, Entry> field : offered.entrySet()) {
            String itemId = field.getKey();

            if (Chips.isChip(itemId) || !known.add(itemId)) {
                continue;
            }

            seededChanged = true;
            Entry offer = field.getValue();
            Entry present = entries.get(itemId);

            if (present == null) {
                entries.put(
                    itemId,
                    offer
                );
                entriesChanged = true;
            } else if (present.limit() <= 0 && offer.limit() > 0) {
                entries.put(
                    itemId,
                    new Entry(
                        present.sell(),
                        present.category(),
                        offer.limit()
                    )
                );
                entriesChanged = true;
            }
        }

        if (entriesChanged && !save()) {
            return;
        }

        if (seededChanged) {
            saveSeeded(seeded);
        }
    }

    private static void dropChips() {
        entries.keySet().removeIf(Chips::isChip);
    }

    private static Map<String, Entry> parse(String json) {
        Map<String, Entry> parsed = new LinkedHashMap<>();
        JsonElement root = JsonParser.parseString(json);

        if (root == null || !root.isJsonObject()) {
            return parsed;
        }

        for (Map.Entry<String, JsonElement> field : root.getAsJsonObject().entrySet()) {
            JsonElement value = field.getValue();

            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                parsed.put(
                    field.getKey(),
                    new Entry(
                        value.getAsLong(),
                        ServerShopCategory.VALUABLE,
                        0
                    )
                );
            } else if (value.isJsonObject()) {
                JsonObject object = value.getAsJsonObject();
                long sell = object.has("sell") ? object.get("sell").getAsLong() : 0L;
                ServerShopCategory category = object.has("category")
                    ? ServerShopCategory.of(object.get("category").getAsString())
                    : ServerShopCategory.VALUABLE;
                int limit = object.has("limit") ? object.get("limit").getAsInt() : 0;
                parsed.put(
                    field.getKey(),
                    new Entry(
                        sell,
                        category,
                        limit
                    )
                );
            }
        }

        return parsed;
    }

    public static long priceOf(String itemId) {
        Entry entry = entries.get(itemId);
        return entry != null ? entry.sell() : 0L;
    }

    public static int limitOf(String itemId, int fallback) {
        Entry entry = entries.get(itemId);
        return entry != null && entry.limit() > 0 ? entry.limit() : fallback;
    }

    public static long sellPriceAt(String itemId, long stock) {
        return sellPriceAt(
            itemId,
            stock,
            MmsEconomy.config().serverSellHalfStock
        );
    }

    public static long sellPriceAt(String itemId, long stock, long half) {
        long base = priceOf(itemId);

        if (half <= 0 || Chips.isChip(itemId)) {
            return base;
        }

        return Math.max(
            1L,
            base * half / (half + Math.max(
                0L,
                stock
            ))
        );
    }

    public static long sellTotal(String itemId, long stock, long count) {
        return sellTotal(
            itemId,
            stock,
            count,
            MmsEconomy.config().serverSellHalfStock
        );
    }

    public static long sellTotal(String itemId, long stock, long count, long half) {
        long total = 0L;

        for (long i = 0; i < count; i++) {
            total += sellPriceAt(
                itemId,
                stock + i,
                half
            );
        }

        return total;
    }

    public static ServerShopCategory categoryOf(String itemId) {
        Entry entry = entries.get(itemId);
        return entry != null ? entry.category() : ServerShopCategory.VALUABLE;
    }

    public static boolean sells(String itemId) {
        return entries.containsKey(itemId);
    }

    public static long stockBuyPrice(String itemId, long sell) {
        return Chips.isChip(itemId) ? sell : (sell * 3 + 1) / 2;
    }

    public static long mintBuyPrice(String itemId, long sell) {
        return Chips.isChip(itemId) ? sell : sell * 3;
    }

    public static Map<String, Entry> all() {
        return Collections.unmodifiableMap(entries);
    }

    private static boolean save() {
        JsonObject root = new JsonObject();

        for (Map.Entry<String, Entry> field : entries.entrySet()) {
            Entry entry = field.getValue();
            JsonObject object = new JsonObject();
            object.addProperty(
                "sell",
                entry.sell()
            );
            object.addProperty(
                "category",
                entry.category().name().toLowerCase()
            );

            if (entry.limit() > 0) {
                object.addProperty(
                    "limit",
                    entry.limit()
                );
            }

            root.add(
                field.getKey(),
                object
            );
        }

        return write(
            FILE_NAME,
            root
        );
    }

    private static Map<String, Set<String>> readSeeded() {
        Map<String, Set<String>> seeded = new LinkedHashMap<>();
        Path path = filePath(SEEDED_FILE_NAME);

        if (!Files.exists(path)) {
            return seeded;
        }

        try {
            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();

            for (Map.Entry<String, JsonElement> field : root.entrySet()) {
                Set<String> ids = new LinkedHashSet<>();
                field.getValue().getAsJsonArray().forEach(id -> ids.add(id.getAsString()));
                seeded.put(
                    field.getKey(),
                    ids
                );
            }
        } catch (IOException | RuntimeException e) {
            MmsEconomy.LOGGER.error(
                "Failed to read {}",
                SEEDED_FILE_NAME,
                e
            );
            return null;
        }

        return seeded;
    }

    private static void saveSeeded(Map<String, Set<String>> seeded) {
        JsonObject root = new JsonObject();

        for (Map.Entry<String, Set<String>> field : seeded.entrySet()) {
            JsonArray ids = new JsonArray();
            field.getValue().forEach(ids::add);
            root.add(
                field.getKey(),
                ids
            );
        }

        write(
            SEEDED_FILE_NAME,
            root
        );
    }

    private static boolean write(String fileName, JsonObject root) {
        try {
            Files.writeString(
                filePath(fileName),
                GSON.toJson(root)
            );
            return true;
        } catch (IOException e) {
            MmsEconomy.LOGGER.error(
                "Failed to write {}",
                fileName,
                e
            );
            return false;
        }
    }

    private static Path filePath(String fileName) {
        return FabricLoader.getInstance().getConfigDir().resolve(fileName);
    }
}
