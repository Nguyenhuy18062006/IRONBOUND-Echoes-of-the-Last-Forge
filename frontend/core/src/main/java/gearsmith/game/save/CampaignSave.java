package gearsmith.game.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.Map;
import java.util.TreeMap;

public final class CampaignSave {
    private static final int VERSION = 1;

    public final String hero, checkpoint;
    public final int health, ammunition, experience, gold, deathLoss, tutorialStage;
    public final float stamina;
    public final String[] flags, defeated, rewarded, claimed;
    public final Map<String, Integer> items;
    public final String gear;
    public final float[] skillPools;

    public CampaignSave(String hero, String checkpoint, int health, float stamina, int ammunition, int experience,
                        int gold, int deathLoss, int tutorialStage, String[] flags, String[] defeated, String[] rewarded,
                        String[] claimed, Map<String, Integer> items, String gear, float[] skillPools) {
        this.hero = hero;
        this.checkpoint = checkpoint;
        this.health = health;
        this.stamina = stamina;
        this.ammunition = ammunition;
        this.experience = experience;
        this.gold = gold;
        this.deathLoss = deathLoss;
        this.tutorialStage = tutorialStage;
        this.flags = flags;
        this.defeated = defeated;
        this.rewarded = rewarded;
        this.claimed = claimed;
        this.items = new TreeMap<>(items);
        this.gear = gear;
        this.skillPools = skillPools;
    }

    public static CampaignSave parse(String json) {
        JsonValue data = new JsonReader().parse(json);
        if (!data.isObject() || data.getInt("version") != VERSION) throw new IllegalArgumentException("Phiên bản bản lưu không hợp lệ");
        int health = data.getInt("health"), ammo = data.getInt("ammunition"), xp = data.getInt("experience"), gold = data.getInt("gold");
        int deathLoss = data.getInt("deathLoss");
        int tutorialStage = data.getInt("tutorialStage");
        float stamina = data.getFloat("stamina");
        if (health < 0 || ammo < 0 || xp < 0 || gold < 0 || deathLoss < 0 || stamina < 0
            || Float.isNaN(stamina) || Float.isInfinite(stamina)) {
            throw new IllegalArgumentException("Chỉ số trong bản lưu không hợp lệ");
        }
        Map<String, Integer> items = new TreeMap<>();
        JsonValue inventory = data.get("items");
        if (inventory != null) {
            if (!inventory.isObject()) throw new IllegalArgumentException("Túi đồ trong bản lưu không hợp lệ");
            for (JsonValue item : inventory) {
                if (!item.isLong() || item.asLong() <= 0 || item.asLong() > Integer.MAX_VALUE
                    || items.put(item.name, item.asInt()) != null) {
                    throw new IllegalArgumentException("Số lượng vật phẩm trong bản lưu không hợp lệ");
                }
            }
        }
        float[] pools = data.has("skillPools") ? data.require("skillPools").asFloatArray() : new float[0];
        if (pools.length != 0 && pools.length != 3) throw new IllegalArgumentException("Dữ liệu kỹ năng không hợp lệ");
        for (float value : pools) {
            if (value < 0 || Float.isInfinite(value) || Float.isNaN(value)) throw new IllegalArgumentException("Dữ liệu kỹ năng không hợp lệ");
        }
        return new CampaignSave(data.getString("hero"), data.getString("checkpoint"), health, stamina, ammo, xp, gold, deathLoss, tutorialStage,
            strings(data, "flags"), strings(data, "defeated"), strings(data, "rewarded"),
            data.has("claimed") ? strings(data, "claimed") : new String[0], items,
            data.has("gear") ? data.require("gear").toJson(JsonWriter.OutputType.json) : "", pools);
    }

    private static String[] strings(JsonValue data, String key) {
        JsonValue array = data.require(key);
        if (!array.isArray()) throw new IllegalArgumentException("Danh sách bản lưu không hợp lệ: " + key);
        for (JsonValue value : array) if (!value.isString()) throw new IllegalArgumentException("Giá trị bản lưu không hợp lệ: " + key);
        return array.asStringArray();
    }

    public String toJson() {
        JsonValue data = new JsonValue(JsonValue.ValueType.object);
        data.addChild("version", new JsonValue((long) VERSION));
        data.addChild("hero", new JsonValue(hero));
        data.addChild("checkpoint", new JsonValue(checkpoint));
        data.addChild("health", new JsonValue((long) health));
        data.addChild("stamina", new JsonValue((double) stamina));
        data.addChild("ammunition", new JsonValue((long) ammunition));
        data.addChild("experience", new JsonValue((long) experience));
        data.addChild("gold", new JsonValue((long) gold));
        data.addChild("deathLoss", new JsonValue((long) deathLoss));
        data.addChild("tutorialStage", new JsonValue((long) tutorialStage));
        data.addChild("flags", array(flags));
        data.addChild("defeated", array(defeated));
        data.addChild("rewarded", array(rewarded));
        data.addChild("claimed", array(claimed));
        JsonValue inventory = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, Integer> item : items.entrySet()) inventory.addChild(item.getKey(), new JsonValue(item.getValue().longValue()));
        data.addChild("items", inventory);
        if (skillPools.length > 0) {
            JsonValue pools = new JsonValue(JsonValue.ValueType.array);
            for (float value : skillPools) pools.addChild(new JsonValue((double) value));
            data.addChild("skillPools", pools);
        }
        if (!gear.isEmpty()) data.addChild("gear", new JsonReader().parse(gear));
        return data.toJson(JsonWriter.OutputType.json);
    }

    private static JsonValue array(String[] values) {
        JsonValue result = new JsonValue(JsonValue.ValueType.array);
        for (String value : values) result.addChild(new JsonValue(value));
        return result;
    }
}
