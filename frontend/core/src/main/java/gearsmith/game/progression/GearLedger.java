package gearsmith.game.progression;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.Collections;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public final class GearLedger {
    private final Map<String, Item> gear = new TreeMap<>();
    private final Map<String, String> equipment = new TreeMap<>();
    private final Map<String, Integer> pity = new TreeMap<>();
    private final Map<String, String> sockets = new TreeMap<>();
    private final Map<String, Float> runeCooldowns = new TreeMap<>();
    private final Map<String, Integer> storage = new TreeMap<>();
    private long seed;
    private int attempts;

    public GearLedger(JsonValue starters, String weapon) {
        seed = new Random().nextLong();
        for (JsonValue equipped : starters) equipment.put(equipped.name, equipped.asString());
        equipment.put("weapon", weapon);
    }

    public void restore(String json) {
        if (json.isEmpty()) return;
        JsonValue data = new JsonReader().parse(json);
        if (!data.isObject()) throw new IllegalArgumentException("Trang bị trong bản lưu không hợp lệ.");
        seed = data.getLong("seed");
        attempts = data.getInt("attempts");
        if (attempts < 0) throw new IllegalArgumentException("Số lần rèn trong bản lưu không hợp lệ.");
        equipment.clear();
        pity.clear();
        gear.clear();
        sockets.clear();
        runeCooldowns.clear();
        storage.clear();
        for (JsonValue value : data.require("equipped")) equipment.put(value.name, value.asString());
        for (JsonValue value : data.require("pity")) pity.put(value.name, value.asInt());
        if (data.has("sockets")) for (JsonValue value : data.require("sockets")) sockets.put(value.name, value.asString());
        if (data.has("runeCooldowns")) for (JsonValue value : data.require("runeCooldowns")) runeCooldowns.put(value.name, value.asFloat());
        if (data.has("storage")) for (JsonValue value : data.require("storage")) {
            int quantity = value.asInt();
            if (quantity <= 0) throw new IllegalArgumentException("Số lượng vật phẩm trong kho không hợp lệ.");
            storage.put(value.name, quantity);
        }
        for (JsonValue value : data.require("conditions")) {
            if (!value.isArray() || value.size != 5) throw new IllegalArgumentException("Trạng thái trang bị không hợp lệ.");
            Item state = new Item(value.getInt(0), value.getInt(2));
            state.rank = value.getInt(1);
            state.uses = value.getInt(3);
            state.hits = value.getInt(4);
            if (state.durability < 0 || state.rank < 0 || state.ward < 0 || state.ward > 1 || state.uses < 0 || state.hits < 0) {
                throw new IllegalArgumentException("Chỉ số trang bị không hợp lệ.");
            }
            gear.put(value.name, state);
        }
    }

    public void validate(JsonValue catalog, Map<String, Integer> inventory) {
        for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
            if (entry.getValue() + stored(entry.getKey()) > catalog.require(entry.getKey()).getInt("maxStack")) {
                throw new IllegalArgumentException("Túi đồ vượt giới hạn sở hữu.");
            }
        }
        for (Map.Entry<String, Integer> entry : storage.entrySet()) {
            if (entry.getValue() > catalog.require(entry.getKey()).getInt("maxStack")) {
                throw new IllegalArgumentException("Kho vượt giới hạn sở hữu.");
            }
        }
        for (Map.Entry<String, String> entry : equipment.entrySet()) {
            if (!entry.getKey().equals(catalog.require(entry.getValue()).getString("equipSlot", ""))
                || !inventory.containsKey(entry.getValue())) {
                throw new IllegalArgumentException("Trang bị sai ô hoặc không có trong túi.");
            }
        }
        for (Map.Entry<String, Item> entry : gear.entrySet()) {
            if (entry.getValue().durability > maxDurability(catalog.require(entry.getKey()))) {
                throw new IllegalArgumentException("Độ bền vượt giới hạn vật phẩm.");
            }
        }
        for (Map.Entry<String, String> entry : sockets.entrySet()) {
            if (!inventory.containsKey(entry.getKey()) || !inventory.containsKey(entry.getValue())
                || !"weapon".equals(catalog.require(entry.getKey()).getString("kind"))
                || !"rune".equals(catalog.require(entry.getValue()).getString("kind"))) {
                throw new IllegalArgumentException("Khảm Rune trong bản lưu không hợp lệ.");
            }
        }
    }

    public String encode() {
        JsonValue data = new JsonValue(JsonValue.ValueType.object);
        data.addChild("seed", new JsonValue(seed));
        data.addChild("attempts", new JsonValue((long) attempts));
        JsonValue equipped = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, String> entry : equipment.entrySet()) equipped.addChild(entry.getKey(), new JsonValue(entry.getValue()));
        data.addChild("equipped", equipped);
        JsonValue failures = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Integer> entry : pity.entrySet()) failures.addChild(entry.getKey(), new JsonValue(entry.getValue().longValue()));
        data.addChild("pity", failures);
        JsonValue conditions = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Item> entry : gear.entrySet()) {
            Item item = entry.getValue();
            JsonValue values = new JsonValue(JsonValue.ValueType.array);
            for (int value : new int[] {item.durability, item.rank, item.ward, item.uses, item.hits}) values.addChild(new JsonValue((long) value));
            conditions.addChild(entry.getKey(), values);
        }
        data.addChild("conditions", conditions);
        JsonValue socketData = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, String> entry : sockets.entrySet()) socketData.addChild(entry.getKey(), new JsonValue(entry.getValue()));
        data.addChild("sockets", socketData);
        JsonValue cooldowns = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Float> entry : runeCooldowns.entrySet()) cooldowns.addChild(entry.getKey(), new JsonValue(entry.getValue().doubleValue()));
        data.addChild("runeCooldowns", cooldowns);
        JsonValue storedItems = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Integer> entry : storage.entrySet()) {
            storedItems.addChild(entry.getKey(), new JsonValue(entry.getValue().longValue()));
        }
        data.addChild("storage", storedItems);
        return data.toJson(JsonWriter.OutputType.json);
    }

    public Item item(JsonValue definition) {
        Item stored = gear.get(definition.name);
        if (stored == null) {
            stored = new Item(maxDurability(definition), definition.getInt("initialIntrinsicWardCharges", 0));
            gear.put(definition.name, stored);
        }
        return stored;
    }

    public static int maxDurability(JsonValue definition) {
        return definition.getInt("maxDurability", 0);
    }

    public String equipped(String slot) { return equipment.get(slot); }

    public boolean isEquipped(String id) { return equipment.containsValue(id); }

    public boolean isSocketed(String id) { return sockets.containsKey(id) || sockets.containsValue(id); }

    public Map<String, Integer> storage() { return Collections.unmodifiableMap(storage); }

    public int stored(String id) { return storage.getOrDefault(id, 0); }

    public void store(String id) { storage.put(id, stored(id) + 1); }

    public boolean withdraw(String id) {
        int quantity = stored(id);
        if (quantity == 0) return false;
        if (quantity == 1) storage.remove(id);
        else storage.put(id, quantity - 1);
        return true;
    }

    public Iterable<String> equippedItems() { return equipment.values(); }

    public void equip(String slot, String id) { equipment.put(slot, id); }

    public void unequip(String slot) { equipment.remove(slot); }

    public void remove(String id) {
        gear.remove(id);
        equipment.values().remove(id);
        sockets.remove(id);
        sockets.values().remove(id);
    }

    public String rune(String weapon) { return sockets.get(weapon); }

    public void socket(String weapon, String rune) {
        if (rune.equals(sockets.get(weapon))) sockets.remove(weapon);
        else {
            sockets.values().remove(rune);
            sockets.put(weapon, rune);
        }
    }

    public float runeCooldown(String id) { return runeCooldowns.getOrDefault(id, 0f); }

    public void runeCooldown(String id, float seconds) { runeCooldowns.put(id, seconds); }

    public void advance(float dt) {
        for (Map.Entry<String, Float> entry : runeCooldowns.entrySet()) entry.setValue(Math.max(0, entry.getValue() - dt));
    }

    public int roll(String target, JsonValue risk) {
        int value = nextRoll(10_000);
        attempts++;
        if (value < success(target, risk)) {
            pity.remove(target);
            return 1;
        }
        pity.put(target, pity.getOrDefault(target, 0) + 1);
        return value < risk.getInt("successBasisPoints") + risk.getInt("destroyBasisPoints") ? -1 : 0;
    }

    public int nextRoll(int bound) {
        Random random = new Random(seed);
        int value = random.nextInt(bound);
        seed = random.nextLong();
        return value;
    }

    public int success(String target, JsonValue risk) {
        int threshold = risk.getInt("pityAfterFailures");
        return threshold > 0 && pity.getOrDefault(target, 0) >= threshold ? 10_000 : risk.getInt("successBasisPoints");
    }

    public static final class Item {
        public int durability, rank, ward, uses, hits;

        Item(int durability, int ward) {
            this.durability = durability;
            this.ward = ward;
        }

        public float statFactor(int maximum) {
            if (maximum <= 0) return 1;
            if (durability <= 0) return 0;
            return 5 * durability <= maximum ? 0.75f : 1;
        }
    }
}
