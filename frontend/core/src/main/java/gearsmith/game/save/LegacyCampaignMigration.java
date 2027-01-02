package gearsmith.game.save;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.config.R5GameplayData;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.progression.LevelProgression;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;

/** Chuyển tiến trình R5 sang tọa độ và sổ thưởng platformer. */
public final class LegacyCampaignMigration {
    private LegacyCampaignMigration() {}

    public static PlatformSave convert(CampaignSave legacy, JsonValue campaign, JsonValue hero,
                                       JsonValue levels, Function<String, JsonValue> layoutFor) {
        layoutFor.apply(legacy.checkpoint);
        Set<String> flags = new HashSet<>(Arrays.asList(legacy.flags));
        Set<String> claimed = new HashSet<>(Arrays.asList(legacy.claimed));
        Set<String> story = new TreeSet<>();
        for (String flag : flags) story.add("flag/" + flag);
        for (String entry : claimed) {
            if (entry.startsWith("visit/")) story.add(entry);
            else if (entry.startsWith("companion.")) story.add("flag/" + entry);
            else if (entry.contains("/")) story.add("prop/" + entry);
        }
        for (JsonValue reward : campaign.require("chapterRewards")) {
            String id = reward.getString("id");
            if (claimed.contains(id)) story.add("reward/" + id);
        }

        Set<String> defeated = new HashSet<>(Arrays.asList(legacy.defeated));
        Set<String> rewarded = new TreeSet<>(Arrays.asList(legacy.rewarded));
        Map<String, PlatformSave.EnemyState> enemies = new TreeMap<>();
        boolean questStarted = flags.contains("quest_ember_started");
        String checkpoint = questStarted ? legacy.checkpoint : "camp";
        for (JsonValue room : campaign.require("rooms")) {
            String scene = room.getString("id");
            JsonValue canonical = room.require("enemySpawns");
            int cleared = 0;
            for (JsonValue placement : layoutFor.apply(scene).require("enemySpawns")) {
                JsonValue source = canonical.get(placement.getInt("canonicalIndex"));
                String id = R5GameplayData.spawnId(scene, source);
                if (!defeated.remove(id)) continue;
                enemies.put(id, new PlatformSave.EnemyState(0, placement.require("foot").getFloat(0)));
                rewarded.add(id);
                cleared++;
            }
            if (scene.equals(checkpoint) && cleared != canonical.size) checkpoint = "camp";
        }
        if (!defeated.isEmpty()) throw new IllegalArgumentException("Không xác định được điểm sinh địch trong bản lưu R5");

        JsonValue weapon = hero.require("weapon");
        String nativeId = weapon.getString("id"), nativeSchool = weapon.getString("weaponSchool");
        JsonValue startingSlots = campaign.require("startingEquipped");
        GearLedger gear = new GearLedger(startingSlots, nativeId);
        Map<String, Integer> startingItems = new TreeMap<>(R5GameplayData.readRewards(campaign.require("startingItems")));
        startingItems.put(nativeId, 1);
        Map<String, Integer> items = new TreeMap<>(legacy.gear.isEmpty() && legacy.items.isEmpty() ? startingItems : legacy.items);
        if (legacy.gear.isEmpty()) {
            for (JsonValue slot : startingSlots) {
                if (!items.containsKey(gear.equipped(slot.name))) gear.unequip(slot.name);
            }
            if (!items.containsKey(nativeId)) gear.unequip("weapon");
        } else gear.restore(legacy.gear);
        JsonValue equipped = gear.equipped("weapon") == null ? null : campaign.require("items").require(gear.equipped("weapon"));
        String school = equipped == null || gear.item(equipped).durability <= 0 ? nativeSchool : equipped.getString("weaponSchool");
        String family = school.equals(nativeSchool) ? "native" : school;

        float[] pools = legacy.skillPools;
        if (pools.length == 0) {
            LevelProgression progression = R5GameplayData.readProgression(levels);
            progression.restore(legacy.experience, legacy.rewarded);
            float defaultEmber = new GearLedger(startingSlots, nativeId).statBonus("maxEmber", campaign, startingItems);
            float ember = hero.require("stats").getFloat("maxEmber") + progression.current().emberBonus
                + gear.statBonus("maxEmber", campaign, items) - defaultEmber;
            pools = new float[] {Math.max(0, ember), 0, 0};
        }
        boolean journal = items.containsKey(campaign.require("interactions").require("collect_journal").getString("itemId"));
        PlatformSave.Economy economy = new PlatformSave.Economy(legacy.gold, items, gear.encode(), claimed.contains("camp/forge"),
            claimed.contains("camp/merchant_stall") || claimed.contains("camp/traveling_merchant"), 0);
        return new PlatformSave(checkpoint, "playerSpawn", legacy.hero, family, legacy.health, legacy.ammunition,
            legacy.experience, legacy.stamina, 0, 0, pools, rewarded.toArray(new String[0]), enemies,
            questStarted, journal, 0, economy, story.toArray(new String[0]));
    }
}
