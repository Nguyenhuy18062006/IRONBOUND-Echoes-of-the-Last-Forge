package gearsmith.game.progression;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class GearLedger {
    private final Map<String, Item> gear = new TreeMap<>();
    private final Map<String, String> equipment = new TreeMap<>();
    private final Map<String, Integer> pity = new TreeMap<>();
    private final Map<String, String> sockets = new TreeMap<>();
    private final Map<String, Float> runeCooldowns = new TreeMap<>();
    private final Map<String, Float> itemCooldowns = new TreeMap<>();
    private final Map<String, Integer> effectCounters = new TreeMap<>();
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
        itemCooldowns.clear();
        effectCounters.clear();
        storage.clear();
        for (JsonValue value : requireObject(data, "equipped")) putUnique(equipment, value, readId(value));
        for (JsonValue value : requireObject(data, "pity")) putUnique(pity, value, readCount(value, 0));
        if (data.has("sockets")) for (JsonValue value : requireObject(data, "sockets")) putUnique(sockets, value, readId(value));
        readTimers(data, "runeCooldowns", runeCooldowns);
        readTimers(data, "itemCooldowns", itemCooldowns);
        if (data.has("effectCounters")) for (JsonValue value : requireObject(data, "effectCounters")) {
            putUnique(effectCounters, value, readCount(value, 0));
        }
        if (data.has("storage")) for (JsonValue value : requireObject(data, "storage")) putUnique(storage, value, readCount(value, 1));
        for (JsonValue value : requireObject(data, "conditions")) {
            if (!value.isArray() || value.size != 5) throw new IllegalArgumentException("Trạng thái trang bị không hợp lệ.");
            Item state = new Item(readCount(value.get(0), 0), readCount(value.get(2), 0));
            state.rank = readCount(value.get(1), 0);
            state.uses = readCount(value.get(3), 0);
            state.hits = readCount(value.get(4), 0);
            if (state.ward > 1) {
                throw new IllegalArgumentException("Chỉ số trang bị không hợp lệ.");
            }
            putUnique(gear, value, state);
        }
    }

    private static JsonValue requireObject(JsonValue data, String key) {
        JsonValue object = data.require(key);
        if (!object.isObject()) throw new IllegalArgumentException("Dữ liệu trang bị không hợp lệ: " + key);
        return object;
    }

    private static int readCount(JsonValue value, int minimum) {
        if (!value.isLong() || value.asLong() < minimum || value.asLong() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Giá trị số trang bị không hợp lệ.");
        }
        return value.asInt();
    }

    private static String readId(JsonValue value) {
        if (!value.isString() || value.asString().isEmpty()) throw new IllegalArgumentException("ID trang bị không hợp lệ.");
        return value.asString();
    }

    private static <T> void putUnique(Map<String, T> map, JsonValue value, T parsed) {
        if (map.put(value.name, parsed) != null) throw new IllegalArgumentException("ID trùng trong trang bị.");
    }

    private static void readTimers(JsonValue data, String key, Map<String, Float> timers) {
        if (!data.has(key)) return;
        for (JsonValue value : requireObject(data, key)) {
            if (!value.isLong() && !value.isDouble()) throw new IllegalArgumentException("Thời gian hồi không hợp lệ.");
            float seconds = value.asFloat();
            if (seconds < 0 || Float.isNaN(seconds) || Float.isInfinite(seconds)) {
                throw new IllegalArgumentException("Thời gian hồi không hợp lệ.");
            }
            putUnique(timers, value, seconds);
        }
    }

    public static boolean permitsEquip(JsonValue item, String hero, String school, Predicate<String> hasFlag) {
        if ("weapon".equals(item.getString("equipSlot", ""))) {
            String weaponSchool = item.getString("weaponSchool", "");
            if (!school.equals(weaponSchool) && !"bow".equals(weaponSchool) && !"magic".equals(weaponSchool)) return false;
        }
        String flag = item.getString("requiredBossFlag", null);
        if (flag != null && !hasFlag.test(flag)) return false;
        JsonValue heroes = item.get("allowedHeroIds");
        if (heroes == null) return true;
        for (JsonValue allowed : heroes) if (hero.equals(allowed.asString())) return true;
        return false;
    }

    public void validate(JsonValue campaign, Map<String, Integer> inventory, String hero, String school,
                         Predicate<String> hasFlag) {
        JsonValue catalog = campaign.require("items");
        for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
            if ((long) entry.getValue() + stored(entry.getKey()) > catalog.require(entry.getKey()).getInt("maxStack")) {
                throw new IllegalArgumentException("Túi đồ vượt giới hạn sở hữu.");
            }
        }
        for (Map.Entry<String, Integer> entry : storage.entrySet()) {
            if (entry.getValue() > catalog.require(entry.getKey()).getInt("maxStack")) {
                throw new IllegalArgumentException("Kho vượt giới hạn sở hữu.");
            }
        }
        for (Map.Entry<String, String> entry : equipment.entrySet()) {
            JsonValue item = catalog.require(entry.getValue());
            if (!entry.getKey().equals(item.getString("equipSlot", "")) || !inventory.containsKey(entry.getValue())
                || !permitsEquip(item, hero, school, hasFlag)) {
                throw new IllegalArgumentException("Trang bị sai ô hoặc không có trong túi.");
            }
        }
        int maxRank = campaign.require("forgeRisk").require("refinement").getInt("cap");
        for (Map.Entry<String, Item> entry : gear.entrySet()) {
            JsonValue item = catalog.require(entry.getKey());
            Item state = entry.getValue();
            boolean acceptsWard = item.getBoolean("acceptsDurabilityWard", false)
                || item.getInt("initialIntrinsicWardCharges", 0) > 0;
            if (state.durability > maxDurability(item) || state.rank > maxRank || (state.ward > 0 && !acceptsWard)) {
                throw new IllegalArgumentException("Độ bền, hạng hoặc bảo hộ vượt giới hạn vật phẩm.");
            }
        }
        Set<String> usedRunes = new HashSet<>();
        for (Map.Entry<String, String> entry : sockets.entrySet()) {
            if (!inventory.containsKey(entry.getKey()) || !inventory.containsKey(entry.getValue())
                || !"weapon".equals(catalog.require(entry.getKey()).getString("kind"))
                || !"rune".equals(catalog.require(entry.getValue()).getString("kind")) || !usedRunes.add(entry.getValue())) {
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
        JsonValue itemsOnCooldown = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Float> entry : itemCooldowns.entrySet()) {
            if (entry.getValue() > 0) itemsOnCooldown.addChild(entry.getKey(), new JsonValue(entry.getValue().doubleValue()));
        }
        if (itemsOnCooldown.size > 0) data.addChild("itemCooldowns", itemsOnCooldown);
        JsonValue counters = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Integer> entry : effectCounters.entrySet()) {
            counters.addChild(entry.getKey(), new JsonValue(entry.getValue().longValue()));
        }
        if (counters.size > 0) data.addChild("effectCounters", counters);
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
            stored = initialCondition(definition);
            gear.put(definition.name, stored);
        }
        return stored;
    }

    Item copyCondition(JsonValue definition) {
        Item stored = gear.get(definition.name);
        if (stored == null) return initialCondition(definition);
        Item copy = new Item(stored.durability, stored.ward);
        copy.rank = stored.rank;
        return copy;
    }

    private static Item initialCondition(JsonValue definition) {
        return new Item(maxDurability(definition), definition.getInt("initialIntrinsicWardCharges", 0));
    }

    public float statBonus(String stat, JsonValue campaign, Map<String, Integer> inventory) {
        JsonValue ranks = campaign.require("forgeRisk").require("refinement").require("statsPerCompletedRank");
        JsonValue catalog = campaign.require("items");
        float bonus = 0;
        for (String id : equippedItems()) {
            if (!inventory.containsKey(id)) continue;
            JsonValue definition = catalog.require(id);
            bonus += adjustedStat(stat, definition, ranks, item(definition));
        }
        return bonus;
    }

    public static float adjustedStat(String stat, JsonValue definition, JsonValue ranks, Item state) {
        JsonValue perRank = ranks.get(definition.getString("kind"));
        float upgrading = perRank == null ? 0 : perRank.getInt(stat, 0) * state.rank;
        return (definition.require("stats").getFloat(stat, 0) + upgrading) * state.statFactor(maxDurability(definition));
    }

    public boolean wear(String slot, int every, boolean receivedHit, JsonValue catalog, Map<String, Integer> inventory) {
        String id = equipped(slot);
        if (id == null || !inventory.containsKey(id)) return false;
        JsonValue definition = catalog.require(id);
        Item state = item(definition);
        if (state.durability <= 0) return false;
        int count = receivedHit ? ++state.hits : ++state.uses;
        if (every > 1 && count % every != 0) return false;
        if (--state.durability == 0) {
            if (state.ward > 0) state.ward--;
            else if (!"rune".equals(definition.getString("kind"))) {
                inventory.remove(id);
                remove(id);
            }
        }
        return true;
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
        effectCounters.keySet().removeIf(key -> key.startsWith(id + "/"));
    }

    public String rune(String weapon) { return sockets.get(weapon); }

    public boolean effectRevealed(String item, JsonValue effect, Predicate<String> hasFlag) {
        JsonValue rule = effect.require("revealCondition");
        if ("counter_at_least".equals(rule.getString("type"))) {
            return effectCount(item, rule.getString("counter")) >= rule.getInt("value");
        }
        if ("all_flags".equals(rule.getString("type"))) {
            for (JsonValue flag : rule.require("flags")) if (!hasFlag.test(flag.asString())) return false;
            return true;
        }
        return false;
    }

    public boolean triggerEmberEffects(JsonValue campaign, Map<String, Integer> inventory, String trigger,
                                       Predicate<String> hasFlag, Consumer<Float> restoreEmber) {
        boolean changed = false;
        for (String id : equippedItems()) {
            if (!inventory.containsKey(id)) continue;
            JsonValue definition = campaign.require("items").require(id);
            JsonValue hidden = definition.get("hiddenEffectIds");
            if (hidden == null || item(definition).durability == 0) continue;
            for (JsonValue effectId : hidden) {
                JsonValue effect = campaign.require("itemEffects").require(effectId.asString());
                if (!trigger.equals(effect.getString("trigger")) || !"restore_ember".equals(effect.getString("action"))) continue;
                if (!effectRevealed(id, effect, hasFlag)) {
                    JsonValue reveal = effect.require("revealCondition");
                    if ("counter_at_least".equals(reveal.getString("type"))) {
                        countEffect(id, reveal.getString("counter"), reveal.getInt("value"));
                        changed = true;
                    }
                } else if (itemCooldown(effectId.asString()) == 0) {
                    restoreEmber.accept(effect.require("params").getFloat("amount"));
                    itemCooldown(effectId.asString(), effect.getFloat("cooldownSec"));
                    changed = true;
                }
            }
        }
        return changed;
    }

    public void socket(String weapon, String rune) {
        if (rune.equals(sockets.get(weapon))) sockets.remove(weapon);
        else {
            sockets.values().remove(rune);
            sockets.put(weapon, rune);
        }
    }

    public float runeCooldown(String id) { return runeCooldowns.getOrDefault(id, 0f); }

    public void runeCooldown(String id, float seconds) { runeCooldowns.put(id, seconds); }

    public float itemCooldown(String id) { return itemCooldowns.getOrDefault(id, 0f); }

    public void itemCooldown(String id, float seconds) { itemCooldowns.put(id, seconds); }

    public int effectCount(String item, String counter) { return effectCounters.getOrDefault(item + "/" + counter, 0); }

    public void countEffect(String item, String counter, int threshold) {
        int count = effectCount(item, counter);
        if (count < threshold) effectCounters.put(item + "/" + counter, count + 1);
    }

    public void advance(float dt) {
        for (Map.Entry<String, Float> entry : runeCooldowns.entrySet()) entry.setValue(Math.max(0, entry.getValue() - dt));
        for (Map.Entry<String, Float> entry : itemCooldowns.entrySet()) entry.setValue(Math.max(0, entry.getValue() - dt));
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
        return threshold > 0 && failures(target) >= threshold ? 10_000 : risk.getInt("successBasisPoints");
    }

    int failures(String target) { return pity.getOrDefault(target, 0); }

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
