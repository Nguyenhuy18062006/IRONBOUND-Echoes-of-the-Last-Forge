package gearsmith.game.application;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.application.PlatformTutorial.Lesson;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.PlatformHazard;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.save.PlatformSave;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Điều phối một phiên platformer theo bước 120 Hz. */
public final class PlatformSession implements CampaignPanels.Journal {
    private final PlatformMotion motion;
    private final DodgeAction dodge;
    private final DungeonEncounter encounter;
    private final PlatformCombat combat;
    private final LevelProgression progression;
    private final Map<String, Integer> enemyXp;
    private final Map<String, DungeonEncounter.Rat[]> roomEnemies;
    private final Map<String, PlatformSave.EnemyState> savedEnemies;
    private final String weaponSchool;
    private final String roomId;
    private final float moveScale, baseEmber;
    private final boolean safeArea;
    private int[] enemyHealthBefore;
    private final PlatformTutorial tutorial;
    private int healthBefore, healthAfterCombat;
    private String committedRune;
    private boolean questStarted, journalCollected;
    private PlatformRpg rpg;
    private PlatformCampaign campaign;
    private final BountyRun bounty;
    private PlatformHazard[] hazards = new PlatformHazard[0];

    public PlatformSession(PlatformMotion motion, DodgeAction dodge, DungeonEncounter encounter, PlatformCombat combat,
                           LevelProgression progression, Map<String, Integer> enemyXp, String weaponSchool,
                           float moveScale, float baseEmber, String roomId, boolean safeArea) {
        this(motion, dodge, encounter, combat, progression, enemyXp, weaponSchool, moveScale, baseEmber, roomId,
            safeArea, new HashMap<String, DungeonEncounter.Rat[]>(), new HashMap<String, PlatformSave.EnemyState>(),
            new PlatformTutorial(), null);
    }

    private PlatformSession(PlatformMotion motion, DodgeAction dodge, DungeonEncounter encounter, PlatformCombat combat,
                            LevelProgression progression, Map<String, Integer> enemyXp, String weaponSchool,
                            float moveScale, float baseEmber, String roomId, boolean safeArea,
                            Map<String, DungeonEncounter.Rat[]> roomEnemies, Map<String, PlatformSave.EnemyState> savedEnemies,
                            PlatformTutorial tutorial, BountyRun bounty) {
        this.motion = motion;
        this.dodge = dodge;
        this.encounter = encounter;
        this.combat = combat;
        this.progression = progression;
        this.enemyXp = enemyXp;
        this.roomEnemies = roomEnemies;
        this.savedEnemies = savedEnemies;
        this.tutorial = tutorial;
        this.roomId = roomId;
        this.bounty = bounty;
        if (bounty == null) roomEnemies.put(roomId, encounter.rats());
        this.weaponSchool = weaponSchool;
        this.moveScale = moveScale;
        this.baseEmber = baseEmber;
        this.safeArea = safeArea;
        enemyHealthBefore = new int[encounter.rats().length];
    }

    public PlatformSession enterRoom(PlatformWorld world, String id, float x, float y, boolean safe,
                                     Supplier<DungeonEncounter.Rat[]> spawnEnemies) {
        return enterRoom(world, id, x, y, safe, spawnEnemies, null);
    }

    public PlatformSession enterRoom(PlatformWorld world, String id, float x, float y, boolean safe,
                                     Supplier<DungeonEncounter.Rat[]> spawnEnemies, BountyRun nextBounty) {
        if (encounter.health() == 0) resetDefeatedEncounter();
        DungeonEncounter.Rat[] enemies = nextBounty == null ? roomEnemies.get(id) : null;
        if (enemies == null) {
            enemies = spawnEnemies.get();
            if (nextBounty == null) restoreEnemies(world, enemies);
        }
        float[] skillPools = combat.skills().snapshot();
        encounter.transferTo(enemies);
        dodge.endActiveDodge();
        PlatformMotion nextMotion = new PlatformMotion(world, dodge, x, y, motion.dashProfile());
        PlatformCombat nextCombat = new PlatformCombat(world, nextMotion, encounter, dodge,
            combat.skills().definitions(), baseEmber);
        nextCombat.skills().capacity(combat.skills().maximum(), false);
        nextCombat.skills().restore(skillPools);
        PlatformSession next = new PlatformSession(nextMotion, dodge, encounter, nextCombat, progression, enemyXp, weaponSchool,
            moveScale, baseEmber, id, safe, roomEnemies, savedEnemies, tutorial, nextBounty);
        next.questStarted = questStarted;
        next.journalCollected = journalCollected;
        next.campaign = campaign;
        if (rpg != null) {
            rpg.leaveRoom();
            next.useRpg(rpg);
        }
        next.recordArrival();
        return next;
    }

    public PlatformSave snapshot(String scene, String spawn, String hero, String family) {
        Map<String, PlatformSave.EnemyState> enemies = new HashMap<>(savedEnemies);
        for (DungeonEncounter.Rat[] room : roomEnemies.values()) {
            for (DungeonEncounter.Rat enemy : room) {
                enemies.put(enemy.spawnId, new PlatformSave.EnemyState(enemy.hp, enemy.x));
            }
        }
        return new PlatformSave(scene, spawn, hero, family, encounter.health(), encounter.savedAmmo(),
            progression.experience(), dodge.stamina(), dodge.cooldownRemaining(), encounter.primaryCooldownRemaining(),
            combat.skills().snapshot(), progression.rewardedSources(), enemies, questStarted, journalCollected, tutorial.snapshot(),
            rpg == null ? null : rpg.snapshot(), campaign == null ? new String[0] : campaign.snapshot());
    }

    public void restore(PlatformSave save, PlatformWorld world) {
        questStarted = save.questStarted;
        journalCollected = save.journalCollected;
        if (campaign != null) campaign.restore(save.story);
        tutorial.restore(save.tutorialProgress);
        progression.restore(save.experience, save.rewarded);
        LevelProgression.Level level = progression.current();
        if (rpg == null) encounter.applyLevelBonuses(level.hpBonus, level.attackBonus, level.defenseBonus);
        else rpg.restore(save);
        encounter.restorePools(save.health, save.ammunition);
        encounter.restorePrimaryCooldown(save.attackRecovery);
        dodge.restoreStamina(save.stamina, level.staminaBonus);
        dodge.restoreCooldown(save.dashRecovery);
        if (rpg == null) combat.skills().capacity(baseEmber + level.emberBonus, false);
        combat.skills().restore(save.skillPools);
        savedEnemies.clear();
        savedEnemies.putAll(save.enemies);
        restoreEnemies(world, encounter.rats());
        recordArrival();
    }

    private void restoreEnemies(PlatformWorld world, DungeonEncounter.Rat[] enemies) {
        for (DungeonEncounter.Rat enemy : enemies) {
            PlatformSave.EnemyState state = savedEnemies.remove(enemy.spawnId);
            if (state == null) continue;
            enemy.hp = Math.min(state.health, enemy.maxHealth);
            if (world.groundEnemyStep(enemy.x, enemy.y, state.x, enemy.y)) enemy.x = state.x;
        }
    }

    private void resetDefeatedEncounter() {
        for (DungeonEncounter.Rat enemy : encounter.rats()) {
            if (enemy.hp > 0) enemy.reset();
        }
        for (PlatformHazard hazard : hazards) hazard.reset();
        encounter.leaveRoom();
    }

    public void recoverAfterDefeat() {
        encounter.leaveRoom();
        encounter.restorePools(encounter.maxHealth(), encounter.savedAmmo());
        encounter.restorePrimaryCooldown(0);
        refillPools();
    }

    public boolean clearedRoom(String scene) {
        DungeonEncounter.Rat[] enemies = roomEnemies.get(scene);
        if (enemies != null) {
            for (DungeonEncounter.Rat enemy : enemies) if (enemy.hp > 0) return false;
            return true;
        }
        boolean known = false;
        for (Map.Entry<String, PlatformSave.EnemyState> entry : savedEnemies.entrySet()) {
            if (!entry.getKey().startsWith(scene + "/")) continue;
            if (entry.getValue().health > 0) return false;
            known = true;
        }
        return known;
    }

    public boolean canRestAtCamp() {
        return safeArea && encounter.health() > 0;
    }

    public void restAtCamp() {
        if (!canRestAtCamp()) return;
        refillPools();
    }

    private void refillPools() {
        encounter.heal(encounter.maxHealth());
        dodge.restoreStamina(dodge.maxStamina(), progression.current().staminaBonus);
        combat.skills().refill();
    }

    public PlatformMotion motion() { return motion; }
    public DodgeAction dodge() { return dodge; }
    public DungeonEncounter encounter() { return encounter; }
    public PlatformCombat combat() { return combat; }
    public LevelProgression progression() { return progression; }
    public boolean questStarted() { return questStarted; }
    public boolean journalCollected() { return journalCollected; }
    public PlatformTutorial tutorial() { return tutorial; }
    public void acceptQuest() { questStarted = true; }
    public void collectJournal() {
        if (journalCollected) return;
        if (rpg != null) rpg.grantJournal();
        journalCollected = true;
    }

    public void useRpg(PlatformRpg model) {
        rpg = model;
        rpg.attach(this);
        rpg.applyEquipment();
    }

    public PlatformRpg rpg() { return rpg; }
    boolean safeArea() { return safeArea; }
    boolean inBounty() { return bounty != null; }

    public void useCampaign(JsonValue data) { campaign = new PlatformCampaign(data); }

    public void useHazards(PlatformHazard[] hazards) { this.hazards = hazards; }

    public BountyRun startBounty(String definition, String variant) {
        return campaign != null && safeArea && encounter.health() > 0
            ? campaign.startBounty(definition, variant, progression.current().number) : null;
    }

    public String advanceBounty(Supplier<DungeonEncounter.Rat[]> spawnWave) {
        if (bounty == null || bounty.finished() || encounter.health() == 0 || !encounter.cleared()) return null;
        if (bounty.nextWave()) {
            DungeonEncounter.Rat[] enemies = spawnWave.get();
            encounter.transferTo(enemies);
            enemyHealthBefore = new int[enemies.length];
            return null;
        }
        int previousXp = progression.experience();
        awardXp(null, bounty.experience);
        return (progression.experience() - previousXp) + " EXP · " + rpg.grantBountyItems(bounty);
    }

    private void recordArrival() {
        if (campaign == null || bounty != null) return;
        if (!safeArea && !"dungeon_entry".equals(roomId) && campaign.visit(roomId) && rpg != null) rpg.storyChanged();
        if (rpg != null) campaign.awardChapterRewards(safeArea, rpg);
    }

    public boolean meetsGateRequirement(String requirement) {
        return requirement == null || hasFlag(requirement);
    }

    public boolean meetsGateRequirement(String scene, String requirement) {
        return meetsGateRequirement(requirement) && (campaign == null || progression.current().number >= minimumGateLevel(scene)
            && meetsGateRequirement(campaign.requiredStoryFlag(scene)));
    }

    public int minimumGateLevel(String scene) { return campaign == null ? 1 : campaign.minimumLevel(scene); }

    public boolean canOpenEnding() {
        return campaign != null && bounty == null && encounter.health() > 0 && encounter.cleared()
            && roomId.equals(campaign.ending().getString("scene")) && PlatformCampaign.hasRequirements(campaign.ending(), this::hasFlag);
    }

    public JsonValue committedEnding() {
        return campaign == null ? null : PlatformCampaign.committedEnding(campaign.ending(), this::hasFlag);
    }

    public boolean canChooseEnding(JsonValue choice) {
        return canOpenEnding() && committedEnding() == null && PlatformCampaign.hasRequirements(choice, this::hasFlag);
    }

    public boolean chooseEnding(String id, BooleanSupplier persist) {
        if (!canOpenEnding()) return false;
        for (JsonValue choice : campaign.ending().require("choices")) {
            if (!id.equals(choice.getString("id")) || !canChooseEnding(choice)) continue;
            String flag = choice.getString("setsFlag");
            campaign.remember(flag);
            boolean saved = false;
            try {
                saved = persist.getAsBoolean();
                return saved;
            } finally {
                if (!saved) campaign.forget(flag);
            }
        }
        return false;
    }

    public JsonValue readyCompanion(String prop, String interaction, String hero) {
        if (!safeArea || campaign == null || bounty != null || encounter.health() == 0) return null;
        for (JsonValue quest : campaign.companions()) {
            JsonValue turnIn = quest.require("turnIn");
            if (!roomId.equals(turnIn.getString("sceneId")) || !prop.equals(turnIn.getString("propId"))
                || !interaction.equals(turnIn.getString("interaction"))) continue;
            String requiredHero = quest.getString("requiredActiveHeroId", null);
            if ((requiredHero == null || hero.equals(requiredHero)) && !hasFlag(quest.getString("id"))
                && hasFlag(quest.getString("unlockFlag")) && PlatformCampaign.hasFlags(quest.require("requiredCanonicalFlags"), this::hasFlag)) {
                return quest;
            }
        }
        return null;
    }

    public boolean completeCompanion(String prop, String interaction, String hero, JsonValue quest, JsonValue choice) {
        if (rpg == null || readyCompanion(prop, interaction, hero) != quest || choice.parent != quest.require("choices")) return false;
        String id = quest.getString("id");
        JsonValue reward = quest.require("reward");
        rememberFlag(id);
        rememberFlag(id + "/" + choice.getString("id"));
        rememberFlag(reward.getString("titleId"));
        awardXp("xp." + id, reward.getInt("xp"));
        rpg.grantCoins(choice.getInt("coins", 0));
        return true;
    }

    @Override public String currentScene() { return roomId; }

    @Override public boolean visited(String scene) {
        if ("camp".equals(scene) || roomEnemies.containsKey(scene)) return true;
        String prefix = scene + "/";
        for (String id : savedEnemies.keySet()) if (id.startsWith(prefix)) return true;
        return campaign != null && campaign.visited(scene);
    }

    @Override public boolean isCheckpoint(String scene) { return "camp".equals(scene); }

    @Override public boolean hasFlag(String flag) {
        if ("quest_ember_started".equals(flag)) return questStarted;
        if ("entry_clear".equals(flag)) return questStarted && entryDefeated();
        return campaign != null && campaign.hasFlag(flag);
    }

    public void rememberFlag(String flag) {
        if (campaign == null || flag == null || !campaign.remember(flag)) return;
        int xp = campaign.objectiveXp(flag);
        if (xp > 0) awardXp("xp." + flag, xp);
        if (rpg != null) {
            rpg.storyChanged();
            campaign.awardChapterRewards(safeArea, rpg);
        }
    }

    public boolean canCollect(String id, String interaction, String flag) {
        return campaign != null && (flag != null || campaign.recognizes(interaction)) && !campaign.claimed(roomId, id)
            && (!campaign.requiresClear(roomId, id) || encounter.cleared());
    }

    public boolean claimed(String id) { return campaign != null && campaign.claimed(roomId, id); }

    public void collectStoryProp(String id, String interaction, String flag) {
        if (!canCollect(id, interaction, flag) || !campaign.collect(roomId, id, interaction, rpg)) return;
        if (rpg != null) rpg.storyChanged();
        rememberFlag(flag == null ? campaign.interactionFlag(interaction) : flag);
        applyRoomClear();
    }

    private void applyRoomClear() {
        if (campaign != null && !"dungeon_entry".equals(roomId) && encounter.cleared()) rememberFlag(campaign.clearFlag(roomId));
    }

    private boolean entryDefeated() {
        DungeonEncounter.Rat[] entry = roomEnemies.get("dungeon_entry");
        boolean hasEnemies = false;
        if (entry != null) {
            for (DungeonEncounter.Rat enemy : entry) {
                if (!enemy.spawnId.startsWith("dungeon_entry/") || enemy.hp > 0) return false;
                hasEnemies = true;
            }
        } else {
            for (Map.Entry<String, PlatformSave.EnemyState> enemy : savedEnemies.entrySet()) {
                if (!enemy.getKey().startsWith("dungeon_entry/")) continue;
                if (enemy.getValue().health > 0) return false;
                hasEnemies = true;
            }
        }
        return hasEnemies;
    }

    @Override public boolean objectiveComplete(JsonValue mission, JsonValue goal) {
        if ("canonical_flag".equals(goal.getString("kind"))) return hasFlag(goal.getString("flag"));
        String scene = mission.getString("sceneId"), interaction = goal.getString("interaction", null);
        if ("clear_scene_enemies".equals(goal.getString("kind"))) return defeatedEnemies(scene, goal.getString("enemyAssetId"));
        if ("local_event".equals(goal.getString("kind")) && "ending_choice_confirmed".equals(goal.getString("eventId"))) {
            return committedEnding() != null;
        }
        if (!"prop_interaction".equals(goal.getString("kind"))) return false;
        if ("camp".equals(scene)) {
            return ("talk_blacksmith".equals(interaction) && questStarted) || (rpg != null && rpg.visitedService(interaction));
        }
        return "dungeon_entry".equals(scene) && "collect_journal".equals(interaction) && journalCollected
            || campaign != null && campaign.claimed(scene, goal.getString("propId"));
    }

    private boolean defeatedEnemies(String scene, String asset) {
        DungeonEncounter.Rat[] enemies = roomEnemies.get(scene);
        boolean found = false;
        if (enemies != null) {
            for (DungeonEncounter.Rat enemy : enemies) {
                if (!asset.equals(enemy.assetId)) continue;
                if (enemy.hp > 0) return false;
                found = true;
            }
        } else {
            String prefix = scene + "/" + asset + "/";
            for (Map.Entry<String, PlatformSave.EnemyState> enemy : savedEnemies.entrySet()) {
                if (!enemy.getKey().startsWith(prefix)) continue;
                if (enemy.getValue().health > 0) return false;
                found = true;
            }
        }
        return found;
    }

    public void move(int horizontal, int climb, boolean jump, boolean jumpHeld, boolean drop, boolean dash,
                     boolean guard, int skillSlot, int testLevel) {
        if (encounter.health() == 0) return;
        if (rpg != null && rpg.healing()) {
            motion.step(0, 0, false, false, false, false, rpg.moveScale());
            return;
        }
        if (!safeArea && skillSlot >= 0 && !motion.climbing()) {
            combat.skills().request(skillSlot, Math.max(progression.current().number, testLevel), rpg == null ? weaponSchool : rpg.school());
        }
        boolean casting = combat.skills().casting() != null;
        boolean locked = encounter.actionLocked() || casting;
        float moveFactor = guard ? 0.36f : locked ? 0.63f : 1;
        float x = motion.x(), y = motion.y();
        motion.step(casting ? 0 : horizontal, casting ? 0 : climb, jump && !casting, jumpHeld, drop && !casting,
            dash && !locked, (rpg == null ? moveScale : rpg.moveScale()) * encounter.movementFactor() * moveFactor);
        if (tutorial.complete()) return;
        if (horizontal != 0 && motion.grounded() && !dodge.active()) tutorial.walk(Math.abs(motion.x() - x));
        if (motion.launched()) tutorial.record(Lesson.JUMP);
        if (motion.dodgeResult() == DodgeAction.Result.STARTED) tutorial.record(Lesson.DASH);
        if (motion.climbing() && Math.abs(motion.y() - y) > 0) tutorial.record(Lesson.CLIMB);
        if (motion.droppingThroughPlatform()) tutorial.record(Lesson.DROP);
    }

    public void resolveCombat(boolean primary, boolean secondary, boolean secondaryHeld, boolean guard, boolean reload) {
        resolveCombat(primary, secondary, secondaryHeld, guard, reload, false);
    }

    public void resolveCombat(boolean primary, boolean secondary, boolean secondaryHeld, boolean guard, boolean reload, boolean rune) {
        healthBefore = healthAfterCombat = encounter.health();
        committedRune = null;
        if (safeArea) {
            if (rpg != null) rpg.tick(PlatformMotion.STEP, healthBefore);
            return;
        }
        DungeonEncounter.Rat[] enemies = encounter.rats();
        for (int i = 0; i < enemies.length; i++) enemyHealthBefore[i] = enemies[i].hp;
        boolean onLadder = motion.climbing();
        boolean available = !onLadder && (rpg == null || !rpg.healing());
        if (rune && available && rpg != null) committedRune = rpg.castRune();
        boolean weaponInput = available && committedRune == null;
        combat.step(motion, dodge, primary && weaponInput, secondary && weaponInput, secondaryHeld && weaponInput,
            guard && available, reload && committedRune == null && (rpg == null || !rpg.healing()));
        for (PlatformHazard hazard : hazards) {
            if (hazard.disabledBy != null && hasFlag(hazard.disabledBy)) hazard.reset();
            else hazard.step(motion, encounter, dodge);
        }
        if (!tutorial.complete()) {
            if (encounter.attackCommitted() && !encounter.counterSwing()) {
                tutorial.record(encounter.heavySwing() ? Lesson.CHARGE : Lesson.ATTACK);
            }
            if (encounter.guarding()) tutorial.record(Lesson.GUARD);
        }
        healthAfterCombat = encounter.health();
        for (int i = 0; bounty == null && i < enemies.length; i++) {
            DungeonEncounter.Rat enemy = enemies[i];
            if (enemy.hp == 0 && enemyHealthBefore[i] > 0) awardEnemyXp(enemy);
        }
        if (bounty == null) applyRoomClear();
        if (rpg != null) rpg.tick(PlatformMotion.STEP, healthBefore);
    }

    public int healthBeforeCombat() { return healthBefore; }
    public String committedRune() { return committedRune; }
    public int healthAfterCombat() { return healthAfterCombat; }
    public int enemyDamage(int index) { return Math.max(0, enemyHealthBefore[index] - encounter.rats()[index].hp); }

    private void awardEnemyXp(DungeonEncounter.Rat enemy) {
        awardXp(enemy.spawnId, enemyXp.get(enemy.assetId));
    }

    private void awardXp(String id, int xp) {
        LevelProgression.Level before = progression.current();
        if (id == null) progression.award(xp);
        else progression.awardOnce(id, xp);
        LevelProgression.Level after = progression.current();
        if (before == after) return;
        encounter.applyLevelBonuses(after.hpBonus, after.attackBonus, after.defenseBonus);
        dodge.applyLevelBonus(after.staminaBonus);
        combat.skills().capacity(rpg == null ? baseEmber + after.emberBonus : rpg.emberCapacity(), true);
    }
}
