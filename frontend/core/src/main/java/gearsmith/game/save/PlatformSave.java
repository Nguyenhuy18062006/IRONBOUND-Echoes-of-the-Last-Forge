package gearsmith.game.save;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** Điểm nghỉ và tiến trình của lát cắt platformer. */
public final class PlatformSave {
    private static final int VERSION = 1;
    private static final String FORMAT = "ironbound-platformer";
    public final String scene, spawn, hero, family;
    public final int health, ammunition, experience;
    public final float stamina, dashRecovery, attackRecovery;
    public final float[] skillPools;
    public final String[] rewarded;
    public final Map<String, EnemyState> enemies;

    public PlatformSave(String scene, String spawn, String hero, String family, int health, int ammunition,
                        int experience, float stamina, float dashRecovery, float attackRecovery,
                        float[] skillPools, String[] rewarded, Map<String, EnemyState> enemies) {
        this.scene = scene;
        this.spawn = spawn;
        this.hero = hero;
        this.family = family;
        this.health = health;
        this.ammunition = ammunition;
        this.experience = experience;
        this.stamina = stamina;
        this.dashRecovery = dashRecovery;
        this.attackRecovery = attackRecovery;
        this.skillPools = Arrays.copyOf(skillPools, skillPools.length);
        this.rewarded = Arrays.copyOf(rewarded, rewarded.length);
        this.enemies = Collections.unmodifiableMap(new TreeMap<>(enemies));
    }

    public static PlatformSave parse(String json) {
        JsonValue data = new JsonReader().parse(json);
        if (!data.isObject() || !FORMAT.equals(identifier(data.require("format"))) || integer(data.require("version")) != VERSION) {
            throw new IllegalArgumentException("Phiên bản bản lưu platformer không hợp lệ");
        }
        JsonValue skillData = data.require("skillPools");
        JsonValue rewardData = data.require("rewarded");
        JsonValue enemyData = data.require("enemies");
        if (!skillData.isArray() || skillData.size != 3 || !rewardData.isArray() || !enemyData.isObject()) {
            throw new IllegalArgumentException("Tiến trình platformer không hợp lệ");
        }
        float[] pools = new float[skillData.size];
        int index = 0;
        for (JsonValue value : skillData) pools[index++] = nonnegative(value);
        String[] rewarded = new String[rewardData.size];
        index = 0;
        for (JsonValue reward : rewardData) rewarded[index++] = identifier(reward);
        Map<String, EnemyState> enemies = new TreeMap<>();
        for (JsonValue enemy : enemyData) {
            if (!enemy.isArray() || enemy.size != 2 || enemy.name.isEmpty()
                || enemies.put(enemy.name, new EnemyState(integer(enemy.get(0)), nonnegative(enemy.get(1)))) != null) {
                throw new IllegalArgumentException("Trạng thái địch trong bản lưu platformer không hợp lệ");
            }
        }
        return new PlatformSave(identifier(data.require("scene")), identifier(data.require("spawn")),
            identifier(data.require("hero")), identifier(data.require("family")), integer(data.require("health")),
            integer(data.require("ammunition")), integer(data.require("experience")), nonnegative(data.require("stamina")),
            nonnegative(data.require("dashRecovery")), nonnegative(data.require("attackRecovery")), pools, rewarded, enemies);
    }

    public String toJson() {
        JsonValue data = new JsonValue(JsonValue.ValueType.object);
        data.addChild("format", new JsonValue(FORMAT));
        data.addChild("version", new JsonValue(VERSION));
        data.addChild("scene", new JsonValue(scene));
        data.addChild("spawn", new JsonValue(spawn));
        data.addChild("hero", new JsonValue(hero));
        data.addChild("family", new JsonValue(family));
        data.addChild("health", new JsonValue(health));
        data.addChild("ammunition", new JsonValue(ammunition));
        data.addChild("experience", new JsonValue(experience));
        data.addChild("stamina", new JsonValue(stamina));
        data.addChild("dashRecovery", new JsonValue(dashRecovery));
        data.addChild("attackRecovery", new JsonValue(attackRecovery));
        JsonValue skills = new JsonValue(JsonValue.ValueType.array);
        for (float pool : skillPools) skills.addChild(new JsonValue(pool));
        data.addChild("skillPools", skills);
        JsonValue rewards = new JsonValue(JsonValue.ValueType.array);
        for (String reward : rewarded) rewards.addChild(new JsonValue(reward));
        data.addChild("rewarded", rewards);
        JsonValue states = new JsonValue(JsonValue.ValueType.object);
        for (Map.Entry<String, EnemyState> entry : enemies.entrySet()) {
            JsonValue state = new JsonValue(JsonValue.ValueType.array);
            state.addChild(new JsonValue(entry.getValue().health));
            state.addChild(new JsonValue(entry.getValue().x));
            states.addChild(entry.getKey(), state);
        }
        data.addChild("enemies", states);
        return data.toJson(JsonWriter.OutputType.json);
    }

    private static String identifier(JsonValue value) {
        if (!value.isString() || value.asString().isEmpty()) throw new IllegalArgumentException("ID bản lưu không hợp lệ");
        return value.asString();
    }

    private static int integer(JsonValue value) {
        if (!value.isLong() || value.asLong() < 0 || value.asLong() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Chỉ số nguyên trong bản lưu không hợp lệ");
        }
        return value.asInt();
    }

    private static float nonnegative(JsonValue value) {
        if (!value.isNumber()) throw new IllegalArgumentException("Chỉ số bản lưu không hợp lệ");
        float number = value.asFloat();
        if (number < 0 || Float.isNaN(number) || Float.isInfinite(number)) {
            throw new IllegalArgumentException("Chỉ số bản lưu không hợp lệ");
        }
        return number;
    }

    public static final class EnemyState {
        public final int health;
        public final float x;

        public EnemyState(int health, float x) {
            this.health = health;
            this.x = x;
        }
    }
}
