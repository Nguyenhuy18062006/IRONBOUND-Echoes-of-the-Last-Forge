package gearsmith.game.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

public final class CampaignSave {
    private static final int VERSION = 1;

    public final String hero, checkpoint;
    public final int health, ammunition, experience, gold, deathLoss, tutorialStage;
    public final float stamina;
    public final String[] flags, defeated, rewarded, claimed;

    public CampaignSave(String hero, String checkpoint, int health, float stamina, int ammunition, int experience,
                        int gold, int deathLoss, int tutorialStage, String[] flags, String[] defeated, String[] rewarded,
                        String[] claimed) {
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
        return new CampaignSave(data.getString("hero"), data.getString("checkpoint"), health, stamina, ammo, xp, gold, deathLoss, tutorialStage,
            strings(data, "flags"), strings(data, "defeated"), strings(data, "rewarded"),
            data.has("claimed") ? strings(data, "claimed") : new String[0]);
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
        return data.toJson(JsonWriter.OutputType.json);
    }

    private static JsonValue array(String[] values) {
        JsonValue result = new JsonValue(JsonValue.ValueType.array);
        for (String value : values) result.addChild(new JsonValue(value));
        return result;
    }
}
