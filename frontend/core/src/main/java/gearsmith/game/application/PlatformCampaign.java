package gearsmith.game.application;

import com.badlogic.gdx.utils.JsonValue;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/** Tiến trình nhiệm vụ và giới hạn cổng dùng chung cho các phòng platformer. */
final class PlatformCampaign {
    private final JsonValue completions, interactionFlags, interactions, objectiveXp, gates, rewards, bounties;
    private final JsonValue ending, companions;
    private final Set<String> entries = new TreeSet<>();
    private final Set<String> afterClear = new HashSet<>();

    PlatformCampaign(JsonValue campaign) {
        completions = campaign.require("sceneCompletions");
        interactionFlags = campaign.require("interactionFlags");
        interactions = campaign.require("interactions");
        objectiveXp = campaign.require("objectiveXp");
        gates = campaign.require("gates");
        rewards = campaign.require("chapterRewards");
        bounties = campaign.require("bounties");
        ending = campaign.require("ending");
        companions = campaign.require("companionQuests");
        for (JsonValue room : campaign.require("rooms")) {
            JsonValue spoils = room.get("afterClear");
            if (spoils == null) continue;
            for (JsonValue prop : spoils) afterClear.add(room.getString("id") + "/" + prop.getString("id"));
        }
    }

    void restore(String[] story) {
        entries.clear();
        Collections.addAll(entries, story);
    }

    String[] snapshot() { return entries.toArray(new String[0]); }

    boolean hasFlag(String flag) { return entries.contains("flag/" + flag); }

    boolean remember(String flag) { return entries.add("flag/" + flag); }

    void forget(String flag) { entries.remove("flag/" + flag); }

    JsonValue ending() { return ending; }
    JsonValue companions() { return companions; }

    static boolean hasRequirements(JsonValue definition, Predicate<String> hasFlag) {
        return hasFlags(definition.require("requires"), hasFlag);
    }

    static boolean hasFlags(JsonValue flags, Predicate<String> hasFlag) {
        for (JsonValue flag : flags) if (!hasFlag.test(flag.asString())) return false;
        return true;
    }

    static JsonValue committedEnding(JsonValue ending, Predicate<String> hasFlag) {
        JsonValue result = null;
        for (JsonValue choice : ending.require("choices")) {
            if (!hasFlag.test(choice.getString("setsFlag"))) continue;
            if (result != null || !hasRequirements(ending, hasFlag) || !hasRequirements(choice, hasFlag)) {
                throw new IllegalArgumentException("Trạng thái kết thúc không hợp lệ");
            }
            result = choice;
        }
        return result;
    }

    int objectiveXp(String flag) {
        JsonValue reward = objectiveXp.get(flag);
        return reward == null ? 0 : reward.getInt("xp");
    }

    int minimumLevel(String scene) {
        JsonValue gate = gates.get(scene);
        return gate == null ? 1 : gate.getInt("minLevel");
    }

    String requiredStoryFlag(String scene) {
        JsonValue gate = gates.get(scene);
        return gate == null ? null : gate.getString("requiresStoryFlag", null);
    }

    BountyRun startBounty(String definitionId, String variantId, int level) {
        if (!bounties.getBoolean("enabled")) return null;
        for (JsonValue definition : bounties.require("bounties")) {
            if (!definitionId.equals(definition.getString("id")) || !hasFlag(definition.getString("unlockStoryFlag"))) continue;
            for (JsonValue variant : definition.require("variants")) {
                if (variantId.equals(variant.getString("id"))) {
                    return new BountyRun(definition, variant, bounties.require("overlevelScaling"), level);
                }
            }
        }
        return null;
    }

    boolean visit(String scene) { return entries.add("visit/" + scene); }

    boolean visited(String scene) { return entries.contains("visit/" + scene); }

    boolean claimed(String scene, String id) { return entries.contains("prop/" + scene + "/" + id); }

    boolean requiresClear(String scene, String id) { return afterClear.contains(scene + "/" + id); }

    boolean collect(String scene, String id, String interaction, PlatformRpg rpg) {
        if (claimed(scene, id)) return false;
        JsonValue reward = interaction == null ? null : interactions.get(interaction);
        if (reward != null && (rpg == null || !rpg.grantStoryItem(reward.getString("itemId"), reward.getInt("quantity")))) return false;
        return entries.add("prop/" + scene + "/" + id);
    }

    boolean recognizes(String interaction) { return interaction != null && (interactions.has(interaction) || interactionFlags.has(interaction)); }

    String interactionFlag(String interaction) {
        if (interaction == null) return null;
        JsonValue reward = interactions.get(interaction);
        String flag = reward == null ? null : reward.getString("setsFlag", null);
        return flag == null ? interactionFlags.getString(interaction, null) : flag;
    }

    String clearFlag(String scene) {
        JsonValue completion = completions.get(scene);
        if (completion == null) return null;
        String prop = completion.getString("prop", null);
        return prop == null || claimed(scene, prop) ? completion.getString("flag") : null;
    }

    void awardChapterRewards(boolean atCamp, PlatformRpg rpg) {
        for (JsonValue reward : rewards) {
            String id = "reward/" + reward.getString("id");
            if (!hasFlag(reward.getString("triggerFlag")) || entries.contains(id)
                || reward.getBoolean("availableAtCamp") && !atCamp) continue;
            rpg.grantChapterItems(reward.require("grants"));
            entries.add(id);
        }
    }
}
