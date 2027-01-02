package gearsmith.game.application;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.progression.GearLedger;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class BountyRun {
    public final JsonValue definition;
    public final int experience;
    public final float lootMultiplier;
    private final JsonValue variant;
    private final double xpMultiplier;
    private JsonValue wave;
    private int waveNumber = 1;

    public BountyRun(JsonValue definition, JsonValue variant, JsonValue scaling, int level) {
        this.definition = definition;
        this.variant = variant;
        int overlevel = Math.max(0, level - definition.getInt("recommendedMaxLevel"));
        JsonValue band = scaling.require("bands").child;
        while (band.next != null && overlevel > band.getInt("maxOverlevel")) band = band.next;
        xpMultiplier = band.getDouble("xpMultiplier");
        experience = Math.max(1, (int) (variant.getInt("xpOnClear") * xpMultiplier));
        lootMultiplier = band.getFloat("materialAndCoinMultiplier");
        wave = variant.require("waves").child;
    }

    public JsonValue enemies() { return wave.require("enemies"); }
    public boolean finished() { return wave == null; }

    public int maxWaveSize() {
        int maximum = 0;
        for (JsonValue step : variant.require("waves")) {
            int count = 0;
            for (JsonValue group : step.require("enemies")) count += group.getInt("count");
            maximum = Math.max(maximum, count);
        }
        return maximum;
    }

    public boolean nextWave() {
        wave = wave.next;
        waveNumber++;
        return wave != null;
    }

    public String objective() {
        return "Đợt " + waveNumber + "/" + variant.require("waves").size + " · Dọn hết kẻ địch";
    }

    public JsonValue rollGear(JsonValue campaign, GearLedger gear, int chapter, String hero,
                              ToIntFunction<String> ownedCount, Predicate<String> hasFlag) {
        for (JsonValue table : campaign.require("bounties").require("rareDropRules").require("tables")) {
            if (!definition.getString("id").equals(table.getString("bountyId"))) continue;
            double roll = gear.nextRoll(1_000_000) / 10_000.0;
            double threshold = 0;
            for (String tier : new String[] {"legendary", "epic", "rare"}) {
                threshold += table.getDouble(tier + "ChancePct") * xpMultiplier;
                if (roll >= threshold) continue;
                List<JsonValue> pool = new ArrayList<>();
                for (JsonValue id : table.require(tier + "Pool")) {
                    JsonValue item = campaign.require("items").require(id.asString());
                    String flag = item.getString("requiredBossFlag", null);
                    if (ownedCount.applyAsInt(item.name) > 0 || item.getBoolean("questProtected")
                        || item.getInt("availableChapter") > chapter || flag != null && !hasFlag.test(flag)) continue;
                    JsonValue heroes = item.get("allowedHeroIds");
                    boolean allowed = heroes == null;
                    if (heroes != null) for (JsonValue idHero : heroes) if (hero.equals(idHero.asString())) allowed = true;
                    if (allowed) pool.add(item);
                }
                return pool.isEmpty() ? null : pool.get(gear.nextRoll(pool.size()));
            }
            break;
        }
        return null;
    }
}
