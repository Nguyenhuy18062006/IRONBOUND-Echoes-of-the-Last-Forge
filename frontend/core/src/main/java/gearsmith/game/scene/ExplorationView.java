package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.RuneCast;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.ui.R5Hud;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;

/** Thích ứng dữ liệu, bàn phím, hình ảnh và âm thanh LibGDX cho gameplay khám phá. */
public final class ExplorationView {
    private static final float STEP = 1f / 120f;
    private static final Color COPPER = Color.valueOf("f5bf7d");
    private static final Color CREAM = Color.valueOf("fff1d6");
    private static final Color STAMINA = Color.valueOf("84d4a3");
    private static final Color HEALTH = Color.valueOf("e17f72");
    private final Map<String, Art> art = new HashMap<>();
    private final Map<String, Sound> effects = new HashMap<>();
    private final Map<String, Float> volumes = new HashMap<>();
    private final Map<String, Integer> items = new HashMap<>();
    private final Exploration exploration;
    private final FitViewport viewport;
    private final BitmapFont font;
    private final Music music, ambience;
    private final Texture pixel;
    private final int width, height;
    private final String questTitle;
    private final DungeonEncounter.Rat[] visibleRats;
    private final R5SceneArt sceneArt;
    private final R5Hud hud;
    private final R5Audio sceneAudio;
    private final JsonValue missionCatalog;
    private final JsonValue campaign, cinematics, activeHero;
    private final ShapeRenderer warnings;
    private final String nativeSchool, heroId;
    private String weaponSchool;
    private final int startingGold, deathPenalty;
    private float accumulator, animationTime, sceneTime, defeatTime;
    private static final float DODGE_TRAIL_SECONDS = 0.46f;
    private float dodgeTrailRemaining, dodgeNoticeRemaining;
    private String dodgeNotice = "";
    private String lastAnimation = "";
    private boolean pendingDodge, pendingAttack, pendingCharge;
    private int pendingSkill = -1;
    private boolean pendingRune;
    private String runeVisual;
    private float runeVisualRemaining;
    private boolean pendingReload;
    private boolean audioEnabled = true;
    private OpeningTutorial tutorial;
    private int gold, deathLoss;
    private boolean saveDirty;
    private BountyRun bounty;
    private String bountyResult;
    private String healItem;
    private static final String SHARED_CONSUMABLE = "consumable.shared";
    private static final String HEALTH_CONSUMABLE = "consumable.health";
    private float healRemaining;
    private int healUses;
    private GearLedger gear;

    public ExplorationView(Texture pixel, R5Assets assets, R5Audio sceneAudio, JsonValue hero) {
        this.pixel = pixel;
        this.sceneAudio = sceneAudio;
        activeHero = hero;
        JsonValue data = new JsonReader().parse(Gdx.files.internal("exploration/scenes.json"));
        JsonValue render = data.get("render");
        width = render.getInt("logicalWidth");
        height = render.getInt("logicalHeight");
        viewport = new FitViewport(width, height);
        for (JsonValue asset : data.get("assets")) art.put(asset.name, new Art(asset, assets == null));
        heroId = hero == null ? "hero.smith" : hero.getString("id");
        campaign = assets == null ? null : assets.manifest().require("campaign");
        cinematics = assets == null ? null : assets.manifest().require("cinematics");
        missionCatalog = campaign == null ? null : campaign.require("missions");
        warnings = campaign == null ? null : new ShapeRenderer();
        startingGold = campaign == null ? 0 : campaign.getInt("startingGold");
        deathPenalty = campaign == null ? 0 : campaign.require("death").require("penalty").getInt("coinLossPercent");
        nativeSchool = weaponSchool = hero == null ? "hammer" : hero.require("weapon").getString("weaponSchool");
        sceneArt = assets == null ? null : new R5SceneArt(assets, height, heroId);
        hud = assets == null ? null : new R5Hud(assets, pixel, heroId);

        Map<String, Exploration.Room> rooms = new HashMap<>();
        JsonValue scenes = campaign == null ? data.get("scenes") : campaign.require("rooms");
        JsonValue spawns = null;
        for (JsonValue scene : scenes) {
            Exploration.Room room = readRoom(scene);
            rooms.put(room.id, room);
            if ("dungeon_entry".equals(room.id)) spawns = scene.get("enemySpawns");
        }
        JsonValue mission = data.get("mission");
        JsonValue objective = mission.get("requiredObjectives").get(0);
        questTitle = mission.getString("titleVi");
        DungeonEncounter encounter = readCombat(data.get("actions"), data.get("combat"), spawns, hero);
        JsonValue progress = data.get("progression");
        Map<String, Integer> enemyXp = new HashMap<>();
        Map<String, Integer> objectiveXp = new HashMap<>();
        Map<String, String> interactionFlags = new HashMap<>();
        enemyXp.put("enemy.rat", progress.getInt("ratXp"));
        if (campaign != null) {
            for (JsonValue xp : campaign.require("enemyXp")) enemyXp.put(xp.name, xp.asInt());
            for (JsonValue xp : campaign.require("objectiveXp")) objectiveXp.put(xp.name, xp.getInt("xp"));
            for (JsonValue grant : campaign.require("interactions")) interactionFlags.put(grant.name, grant.getString("setsFlag", null));
            for (JsonValue flag : campaign.require("interactionFlags")) interactionFlags.put(flag.name, flag.isNull() ? null : flag.asString());
            for (JsonValue quest : missionCatalog) {
                for (String section : new String[] {"requiredObjectives", "optionalObjectives"}) {
                    for (JsonValue goal : quest.require(section)) {
                        if ("prop_interaction".equals(goal.getString("kind"))) {
                            String interaction = goal.getString("interaction");
                            if (!interactionFlags.containsKey(interaction)) interactionFlags.put(interaction, null);
                        }
                    }
                }
            }
        }
        int maxVisible = 0;
        for (JsonValue scene : scenes) {
            Exploration.Room room = rooms.get(scene.getString("id"));
            if (campaign != null) {
                JsonValue completion = campaign.require("sceneCompletions").get(room.id);
                if (completion != null) {
                    room.clearFlag = completion.getString("flag");
                    room.clearProp = completion.getString("prop", null);
                }
                JsonValue gate = campaign.require("gates").get(room.id);
                if (gate != null) {
                    room.minimumLevel = gate.getInt("minLevel");
                    room.minimumXp = gate.getInt("minTotalXp");
                }
                JsonValue storyEvents = scene.get("storyEvents");
                if (storyEvents != null && storyEvents.size > 0) {
                    room.storyFlag = storyEvents.child.getString("setsFlag");
                    room.storyRequirements = storyEvents.child.require("requires").asStringArray();
                }
            } else if ("dungeon_entry".equals(room.id)) room.clearFlag = "entry_clear";
            JsonValue spawnList = scene.require("enemySpawns");
            room.spawnIds = new String[spawnList.size];
            room.enemies = "dungeon_entry".equals(room.id) ? encounter.rats() : new DungeonEncounter.Rat[spawnList.size];
            int index = 0;
            for (JsonValue spawn : spawnList) {
                JsonValue foot = spawn.require("foot");
                String id = spawn.getString("asset");
                room.spawnIds[index] = spawn.getString("id", room.id + "/" + id + "/" + foot.getInt(0) + "," + foot.getInt(1));
                if (!"dungeon_entry".equals(room.id)) {
                    room.enemies[index] = readEnemy(campaign.require("enemies").require(id), foot.getFloat(0), foot.getFloat(1), encounter);
                }
                index++;
            }
            maxVisible = Math.max(maxVisible, room.enemies.length);
        }
        JsonValue stats = hero == null ? data.require("combat").require("smith") : hero.require("stats");
        exploration = new Exploration(rooms, objective.getString("flag"), readDodge(data.get("actions"), stats), encounter,
            readProgression(progress.get("levels")), enemyXp, objectiveXp, interactionFlags,
            1 + stats.getFloat("moveSpeedPct", 0) / 100);
        visibleRats = new DungeonEncounter.Rat[Math.max(maxVisible, 6)];
        font = new BitmapFont(Gdx.files.internal("exploration/vietnamese.fnt"));
        if (sceneAudio != null) {
            music = ambience = null;
            return;
        }
        JsonValue audio = data.get("audio");
        JsonValue buses = data.get("busDefaultsDb");
        music = loadLoop(audio.getString("music"), buses.getFloat("master") + buses.getFloat("music"));
        ambience = loadLoop(audio.getString("ambience"), buses.getFloat("master") + buses.getFloat("ambience"));
        for (JsonValue cue : data.get("sfx")) {
            try {
                effects.put(cue.name, Gdx.audio.newSound(Gdx.files.internal(cue.getString("path"))));
                volumes.put(cue.name, (float) Math.pow(10, (buses.getFloat("master")
                    + buses.getFloat(cue.getString("bus"))) / 20));
            } catch (RuntimeException error) {
                Gdx.app.error("ExplorationView", "Không tải được hiệu ứng âm thanh " + cue.name, error);
            }
        }
    }

    private static DungeonEncounter.Rat readEnemy(JsonValue profile, float x, float y, DungeonEncounter encounter) {
        JsonValue attacks = profile.require("attacks");
        EnemyAttack[] result = new EnemyAttack[attacks.size];
        int index = 0;
        String asset = profile.getString("enemyAssetId");
        for (JsonValue attack : attacks) {
            JsonValue zone = attack.require("hitZone");
            EnemyAttack.Shape shape;
            switch (zone.getString("shape")) {
                case "lane": shape = EnemyAttack.Shape.LANE; break;
                case "cone": shape = EnemyAttack.Shape.CONE; break;
                case "circle": shape = EnemyAttack.Shape.CIRCLE; break;
                case "ring": shape = EnemyAttack.Shape.RING; break;
                default: throw new IllegalArgumentException("Không nhận diện được vùng đòn " + attack.getString("id"));
            }
            float range = zone.getFloat("radiusPx", zone.getFloat("lengthPx", zone.getFloat("outerRadiusPx", 0)));
            String attackId = attack.getString("id");
            JsonValue status = attack.get("status");
            result[index++] = new EnemyAttack(attackId, shape, attack.getInt("rawDamage"),
                attack.getFloat("telegraphMs") / 1000, "enemy.rat".equals(asset) ? encounter.attackRecovery() : attack.getFloat("recoveryMs") / 1000,
                range, zone.getFloat("widthPx", 0), zone.getFloat("angleDeg", 0), zone.getFloat("innerRadiusPx", 0),
                "telegraphed_target".equals(zone.getString("origin")), "blockable".equals(attack.getString("guardRule")),
                status == null ? 0 : status.getFloat("percent") / 100, status == null ? 0 : status.getFloat("durationSec"),
                "final.double".equals(attackId) ? 0.55f : 0, "thermal".equals(attack.getString("damageType")));
        }
        DungeonEncounter.Rat enemy = new DungeonEncounter.Rat(asset, x, y, profile.getInt("maxHp"), profile.getInt("defense"),
            profile.getFloat("moveSpeedPxPerSec"), result, encounter.attackLead());
        JsonValue phases = profile.get("phases");
        if (phases != null) {
            float[] minimumHp = new float[phases.size];
            EnemyAttack[][] actionsByPhase = new EnemyAttack[phases.size][];
            index = 0;
            for (JsonValue phase : phases) {
                minimumHp[index] = phase.getFloat("hpPctMinExclusive");
                String[] ids = phase.require("attackIds").asStringArray();
                EnemyAttack[] actions = new EnemyAttack[ids.length];
                for (int i = 0; i < ids.length; i++) {
                    for (EnemyAttack attack : result) if (ids[i].equals(attack.id)) actions[i] = attack;
                }
                actionsByPhase[index++] = actions;
            }
            enemy.configurePhases(minimumHp, actionsByPhase);
        }
        return enemy;
    }

    private static LevelProgression readProgression(JsonValue levels) {
        LevelProgression.Level[] table = new LevelProgression.Level[levels.size];
        int index = 0;
        for (JsonValue level : levels) {
            JsonValue bonus = level.get("bonusStats");
            table[index++] = new LevelProgression.Level(level.getInt("level"), level.getInt("totalXpRequired"),
                bonus.getInt("maxHp"), bonus.getInt("maxStamina"), bonus.getInt("attack"), bonus.getInt("defense"), bonus.getInt("maxEmber", 0));
        }
        return new LevelProgression(table);
    }

    private DungeonEncounter readCombat(JsonValue actions, JsonValue profiles, JsonValue spawns, JsonValue hero) {
        JsonValue stats = hero == null ? profiles.get("smith") : hero.require("stats");
        JsonValue primary = hero == null ? actions.get("smithPrimary") : hero.require("primaryAttack");
        JsonValue contacts = actions.get("contactFrames");
        JsonValue attack = art.get("hero.attack").animations.get("attack");
        DungeonEncounter.Hammer hammer = new DungeonEncounter.Hammer(stats.getInt("attack"),
            primary.getInt("maxTargets", primary.getInt("maxTargetsPerProjectile", 1)),
            primary.getFloat("rangePx"), primary.getFloat("cooldownMs") / 1000f,
            duration(attack), contacts.getInt("hero.attack") / attack.getFloat("fps"),
            primary.getFloat("attackMultiplier", primary.getFloat("attackMultiplierPerProjectile", 1)), stats.getFloat("critChancePct") / 100f,
            stats.getFloat("critDamageMultiplier"));
        JsonValue stances = art.get("hero.guard_parry_heavy").animations;
        JsonValue charge = actions.get("heavy");
        JsonValue release = stances.get("heavy_release");
        JsonValue multipliers = charge.get("damageMultiplierRange");
        DungeonEncounter.Heavy heavy = new DungeonEncounter.Heavy(charge.getFloat("minChargeMs") / 1000f,
            charge.getFloat("maxChargeMs") / 1000f, charge.getFloat("staminaCost"),
            multipliers.getFloat(0), multipliers.getFloat(1), duration(release),
            charge.getInt("contactFrameIndex") / release.getFloat("fps"));
        JsonValue blocking = actions.get("guard");
        DungeonEncounter.Guard guard = new DungeonEncounter.Guard(blocking.getFloat("staminaCostPerBlockedHit"),
            blocking.getFloat("damageMitigationRatio"), duration(stances.get("guard_hit")),
            blocking.getBoolean("frontOnly"), blocking.getBoolean("breakWhenNoStamina"));
        JsonValue parryRule = actions.get("parry");
        JsonValue counter = stances.get(parryRule.getString("animation"));
        DungeonEncounter.Parry parry = new DungeonEncounter.Parry(parryRule.getFloat("windowMsFromGuardInput") / 1000f,
            parryRule.getFloat("staminaCost"), parryRule.getFloat("successStaggerMs") / 1000f, duration(counter),
            parryRule.getInt("contactFrameIndex") / counter.getFloat("fps"));
        JsonValue rat = profiles.get("rat");
        JsonValue lunge = rat.get("attacks").get(0);
        JsonValue hitZone = lunge.get("hitZone");
        JsonValue ratAttack = art.get("enemy.rat").animations.get("attack");
        float lead = contacts.getInt("enemy.rat") / ratAttack.getFloat("fps");
        DungeonEncounter.Lunge enemy = new DungeonEncounter.Lunge(rat.getInt("maxHp"), rat.getInt("defense"),
            lunge.getInt("rawDamage"), rat.getFloat("moveSpeedPxPerSec"), lunge.getFloat("telegraphMs") / 1000f,
            duration(ratAttack) - lead + lunge.getFloat("recoveryMs") / 1000f,
            hitZone.getFloat("lengthPx"), hitZone.getFloat("widthPx"), lead);
        float[][] feet = new float[spawns.size][];
        int index = 0;
        for (JsonValue spawn : spawns) feet[index++] = spawn.get("foot").asFloatArray();
        DungeonEncounter encounter = new DungeonEncounter(hammer, heavy, guard, parry, enemy, stats.getInt("maxHp"),
            stats.getInt("defense"), feet);
        if ("firearm".equals(weaponSchool) || "alchemy".equals(weaponSchool)) {
            JsonValue resource = hero.require("resource");
            float range = primary.getFloat("rangePx");
            // Vận tốc trình diễn của đạn và bình dựa trên tầm bắn và nhịp đòn; không lấy từ kích thước sprite.
            float travel = primary.getFloat("cooldownMs") / ("firearm".equals(weaponSchool) ? 4000 : 1500);
            encounter.useProjectileWeapon(new DungeonEncounter.ProjectileWeapon(primary.getInt("projectiles", 1),
                primary.getInt("ammoCost", 0), resource.getInt("capacity", 0), range / travel,
                primary.getFloat("splashRadiusPx", 0), actions.require("smithPrimary").getFloat("rangePx"),
                resource.getFloat("reloadMs", 0) / 1000f));
        }
        return encounter;
    }

    private static float duration(JsonValue clip) {
        return clip.get("frames").size / clip.getFloat("fps");
    }

    private DodgeAction readDodge(JsonValue actions, JsonValue stats) {
        JsonValue stamina = actions.get("stamina");
        JsonValue dodge = actions.get("dodge");
        JsonValue clip = art.get("hero.dodge").animations.get("dodge");
        float duration = clip.get("frames").size / clip.getFloat("fps");
        return new DodgeAction(stats.getFloat("maxStamina", stamina.getFloat("max")), stamina.getFloat("regenPerSec"),
            stamina.getFloat("regenDelayMs") / 1000f, dodge.getFloat("staminaCost"), duration,
            actions.getFloat("explorationDodgeCooldownSeconds"), dodge.getFloat("startsAtMs") / 1000f,
            dodge.getFloat("invulnerabilityMs") / 1000f);
    }

    private static Music loadLoop(String path, float volumeDb) {
        try {
            Music track = Gdx.audio.newMusic(Gdx.files.internal(path));
            track.setLooping(true);
            track.setVolume((float) Math.pow(10, volumeDb / 20));
            return track;
        } catch (RuntimeException e) {
            Gdx.app.error("ExplorationView", "Không tải được nhạc thử nghiệm " + path, e);
            return null;
        }
    }

    private static Exploration.Room readRoom(JsonValue scene) {
        JsonValue props = scene.get("props");
        JsonValue rewards = scene.get("afterClear");
        Exploration.Prop[] objects = new Exploration.Prop[props.size + (rewards == null ? 0 : rewards.size)];
        int index = 0;
        for (JsonValue prop : props) objects[index++] = readProp(prop, false);
        if (rewards != null) for (JsonValue prop : rewards) objects[index++] = readProp(prop, true);
        Arrays.sort(objects, Comparator.comparingDouble(prop -> prop.y));
        JsonValue exits = scene.get("exits");
        Exploration.Exit[] doorways = new Exploration.Exit[exits.size];
        index = 0;
        for (JsonValue exit : exits) {
            JsonValue spawn = exit.get("targetSpawn");
            doorways[index++] = new Exploration.Exit(exit.getString("target"), exit.getString("requires", null),
                region(exit.get("rect")), spawn.getFloat(0), spawn.getFloat(1));
        }
        JsonValue spawn = scene.get("playerSpawn");
        return new Exploration.Room(scene.getString("id"), scene.getString("nameVi"), scene.getString("objective"),
            scene.getString("background"), region(scene.get("walkableRect")), spawn.getFloat(0), spawn.getFloat(1),
            objects, doorways);
    }

    private static Exploration.Prop readProp(JsonValue prop, boolean afterClear) {
        JsonValue foot = prop.get("foot");
        float x = foot.getFloat(0), y = foot.getFloat(1);
        JsonValue box = prop.get("footbox");
        Exploration.Region collision = null;
        if (box != null) {
            float w = box.getFloat(0), h = box.getFloat(1);
            collision = new Exploration.Region(x - w / 2, y - h / 2, w, h);
        }
        JsonValue required = prop.get("requires");
        return new Exploration.Prop(prop.getString("id"), prop.getString("asset"), prop.getString("cell", null),
            prop.getString("interaction", null), x, y, collision, afterClear, prop.getString("setsFlag", null),
            required == null ? new String[0] : required.asStringArray());
    }

    private static Exploration.Region region(JsonValue rect) {
        return new Exploration.Region(rect.getFloat(0), rect.getFloat(1), rect.getFloat(2), rect.getFloat(3));
    }

    public void resize(int screenWidth, int screenHeight) {
        viewport.update(screenWidth, screenHeight, true);
    }

    public void begin() {
        exploration.reset();
        tutorial = hud == null ? null : new OpeningTutorial();
        gold = startingGold;
        items.clear();
        if (campaign != null) for (JsonValue item : campaign.require("startingItems")) items.put(item.name, item.asInt());
        if (campaign != null) {
            gear = new GearLedger(campaign.require("startingEquipped"), activeHero.require("weapon").getString("id"));
            JsonValue definitions = activeHero.require("abilities");
            ClassSkill[] skills = new ClassSkill[definitions.size];
            for (int i = 0; i < skills.length; i++) skills[i] = new ClassSkill(definitions.get(i));
            exploration.configureSkills(skills, activeHero.require("stats").getFloat("maxEmber"));
            applyEquipment();
        }
        bounty = null;
        bountyResult = null;
        healRemaining = 0;
        healItem = null;
        healUses = 0;
        deathLoss = 0;
        saveDirty = false;
        accumulator = animationTime = sceneTime = defeatTime = 0;
        dodgeTrailRemaining = dodgeNoticeRemaining = 0;
        pendingDodge = pendingAttack = pendingCharge = false;
        pendingSkill = -1;
        pendingRune = false;
        runeVisualRemaining = 0;
        pendingReload = false;
        roomChanged();
    }

    public void stop() {
        if (sceneAudio == null) setCampAudio(false);
        else sceneAudio.scene("camp", false);
    }

    public void resume() {
        roomChanged();
    }

    public void rememberOpening(String introFlag, String awakeningFlag) {
        exploration.remember(introFlag);
        exploration.remember(awakeningFlag);
    }

    public String pendingCinematic() {
        for (JsonValue sequence : cinematics) {
            String flag = sequence.getString("setsFlag");
            if (exploration.hasFlag(flag)) continue;
            switch (sequence.getString("trigger")) {
                case "flag_set":
                    if (exploration.hasFlag(sequence.getString("triggerFlag"))) return sequence.name;
                    break;
                case "story_event":
                    if (exploration.storyReady(flag)) return sequence.name;
                    break;
                case "boss_intro":
                    if (exploration.room.id.equals(sequence.getString("scene"))) return sequence.name;
                    break;
                default: break;
            }
        }
        return null;
    }

    public void remember(String flag) { exploration.remember(flag); }

    public String takeRequest() { return exploration.takeRequest(); }

    public boolean hasFlag(String flag) { return exploration.hasFlag(flag); }

    public JsonValue readyCompanion(String interaction) {
        for (JsonValue quest : campaign.require("companionQuests")) {
            JsonValue turnIn = quest.require("turnIn");
            if (!interaction.equals(turnIn.getString("interaction")) || !exploration.room.id.equals(turnIn.getString("sceneId"))) continue;
            Exploration.Prop nearby = exploration.nearbyObjective();
            if (nearby != null && nearby.id.equals(turnIn.getString("propId")) && companionReady(quest)) return quest;
        }
        return null;
    }

    public boolean companionComplete(JsonValue quest) { return exploration.claimed(quest.getString("id")); }

    private boolean companionReady(JsonValue quest) {
        String active = quest.getString("requiredActiveHeroId", null);
        return !companionComplete(quest) && hasFlag(quest.getString("unlockFlag"))
            && hasFlags(quest.require("requiredCanonicalFlags").asStringArray()) && (active == null || active.equals(heroId));
    }

    public boolean completeCompanion(JsonValue quest, JsonValue choice) {
        String interaction = quest.require("turnIn").getString("interaction");
        if (readyCompanion(interaction) != quest || choice.parent != quest.require("choices")) return false;
        if (!exploration.claimUnique(quest.getString("id"))) return false;
        exploration.claimUnique(quest.getString("id") + "/" + choice.getString("id"));
        JsonValue reward = quest.require("reward");
        exploration.grantBountyXp(reward.getInt("xp"));
        exploration.remember(reward.getString("titleId"));
        gold += choice.getInt("coins", 0);
        return true;
    }

    public void rest() { exploration.restAtCamp(); }

    public boolean hasFlags(String[] flags) { return exploration.hasFlags(flags); }

    public boolean canTravel(JsonValue route) {
        return exploration.levelOpen(route.getString("target")) && exploration.hasFlag(route.getString("requires"));
    }

    public boolean startBounty(JsonValue definition, JsonValue variant) {
        if (!hasFlag(definition.getString("unlockStoryFlag"))) return false;
        JsonValue scaling = campaign.require("bounties").require("overlevelScaling");
        bounty = new BountyRun(definition, variant, scaling, exploration.progression.current().number);
        String scene = definition.getString("reuseSceneId");
        exploration.startReplay(scene, bountyEnemies(scene));
        roomChanged();
        saveDirty = true;
        return true;
    }

    private DungeonEncounter.Rat[] bountyEnemies(String scene) {
        JsonValue groups = bounty.enemies();
        int count = 0;
        for (JsonValue group : groups) count += group.getInt("count");
        DungeonEncounter.Rat[] enemies = new DungeonEncounter.Rat[count];
        Exploration.Region floor = exploration.replayFloor(scene);
        int index = 0;
        for (JsonValue group : groups) {
            JsonValue profile = campaign.require("enemies").require(group.getString("enemyAssetId"));
            for (int i = 0; i < group.getInt("count"); i++) {
                float x = floor.atX(0.55f + 0.08f * (index % 4));
                float y = floor.atY((index + 1f) / (count + 1f));
                enemies[index++] = readEnemy(profile, x, y, exploration.combat);
            }
        }
        return enemies;
    }

    private void advanceBounty() {
        if (bounty.nextWave()) {
            exploration.replayWave(bountyEnemies(bounty.definition.getString("reuseSceneId")));
            return;
        }
        int experienceBefore = exploration.progression.experience();
        exploration.grantBountyXp(bounty.experience);
        int xp = exploration.progression.experience() - experienceBefore;
        int coin = 0;
        for (JsonValue grant : bounty.definition.require("completionGrant")) {
            int amount = (int) (grant.asInt() * bounty.lootMultiplier);
            if ("coin".equals(grant.name)) coin += amount;
            else grantItem(grant.name, amount);
        }
        gold += coin;
        String bonus = bountyDrop();
        bounty = null;
        exploration.returnToCamp();
        roomChanged();
        bountyResult = xp + " EXP · " + coin + " xu" + (bonus == null ? "" : " · " + bonus);
        saveDirty = true;
    }

    private String bountyDrop() {
        JsonValue table = null;
        for (JsonValue candidate : campaign.require("bounties").require("rareDropRules").require("tables")) {
            if (bounty.definition.getString("id").equals(candidate.getString("bountyId"))) table = candidate;
        }
        if (table == null) return null;
        double roll = gear.nextRoll(1_000_000) / 10_000.0;
        double threshold = 0;
        for (String tier : new String[] {"legendary", "epic", "rare"}) {
            threshold += table.getDouble(tier + "ChancePct") * bounty.xpMultiplier;
            if (roll >= threshold) continue;
            List<JsonValue> eligible = new ArrayList<>();
            for (JsonValue id : table.require(tier + "Pool")) {
                JsonValue item = campaign.require("items").require(id.asString());
                if (ownedCount(item.name) > 0 || item.getBoolean("questProtected") || item.getInt("availableChapter") > storyChapter()) continue;
                String flag = item.getString("requiredBossFlag", null);
                if (flag != null && !hasFlag(flag)) continue;
                JsonValue heroes = item.get("allowedHeroIds");
                boolean allowed = heroes == null;
                if (heroes != null) for (JsonValue hero : heroes) if (heroId.equals(hero.asString())) allowed = true;
                if (allowed) eligible.add(item);
            }
            if (eligible.isEmpty()) return null;
            JsonValue item = eligible.get(gear.nextRoll(eligible.size()));
            grantItem(item.name, 1);
            gear.item(item);
            return item.getString("nameVi");
        }
        return null;
    }

    public String takeBountyResult() {
        String result = bountyResult;
        bountyResult = null;
        return result;
    }

    private void grantItem(String id, int amount) {
        if (amount <= 0) return;
        int cap = campaign.require("items").require(id).getInt("maxStack");
        int grant = Math.min(amount, cap - ownedCount(id));
        if (grant > 0) items.put(id, items.getOrDefault(id, 0) + grant);
    }

    public Map<String, Integer> items() { return Collections.unmodifiableMap(items); }

    public Map<String, Integer> storage() { return gear.storage(); }

    public int ownedCount(String id) { return items.getOrDefault(id, 0) + gear.stored(id); }

    public boolean canStore(JsonValue item) {
        return "camp".equals(currentScene()) && !item.getBoolean("questProtected") && !gear.isEquipped(item.name)
            && !gear.isSocketed(item.name) && items.getOrDefault(item.name, 0) > 0;
    }

    public boolean transferStorage(JsonValue item, boolean withdraw) {
        if (!"camp".equals(currentScene())) return false;
        if (withdraw) {
            if (!gear.withdraw(item.name)) return false;
            items.put(item.name, items.getOrDefault(item.name, 0) + 1);
        } else {
            if (!canStore(item) || !consumeItem(item.name)) return false;
            gear.store(item.name);
        }
        return true;
    }

    public int gold() { return gold; }

    public boolean inspectTutorialWeapon(String id) {
        int before = tutorial.stage();
        if (activeHero.require("weapon").getString("id").equals(id)) tutorial.inspectedStarterWeapon();
        return tutorial.stage() != before;
    }

    public boolean previewTutorialForge() {
        int before = tutorial.stage();
        tutorial.openedForge();
        return tutorial.stage() != before;
    }

    public String heroId() { return heroId; }

    public String equippedWeapon() {
        String weapon = gear.equipped("weapon");
        return weapon == null ? "" : weapon;
    }

    public String equipped(String slot) { return gear.equipped(slot); }

    public String activeRune() { return gear == null || equippedWeapon().isEmpty() ? null : gear.rune(equippedWeapon()); }

    public float activeRuneCooldown() {
        String id = activeRune();
        if (id == null) return 0;
        String effect = campaign.require("items").require(id).require("effectIds").getString(0);
        return gear.runeCooldown(effect);
    }

    private void castRune() {
        String id = activeRune();
        if (id == null || weaponBroken() || !items.containsKey(id)) return;
        JsonValue definition = campaign.require("items").require(id);
        GearLedger.Item condition = gear.item(definition);
        if (condition.durability <= 0 || !hasFlag(campaign.require("runes").getString("unlockedByFlag"))) return;
        String effectId = definition.require("effectIds").getString(0);
        if (gear.runeCooldown(effectId) > 0) return;
        RuneCast rune = new RuneCast(campaign.require("itemEffects").require(effectId));
        if (!exploration.castRune(rune)) return;
        restoreEmberFromGear("on_rune_cast");
        condition.durability--;
        wear("accessory", 5, false);
        applyEquipment();
        float bonus = total("cooldownReductionPct", activeHero.require("baseStats"));
        gear.runeCooldown(effectId, rune.cooldown * (1 - Math.max(0, Math.min(35, bonus)) / 100));
        switch (effectId) {
            case "rune_fire": runeVisual = "fire_cone"; play("rune.fire"); break;
            case "rune_ice": runeVisual = "ice_burst"; play("rune.frost"); break;
            case "rune_lightning": runeVisual = "lightning_arc"; play("rune.lightning"); break;
            default: runeVisual = "shield_arc"; play("rune.earth"); break;
        }
        runeVisualRemaining = 0.32f;
        saveDirty = true;
    }

    public GearLedger.Item condition(JsonValue item) { return gear.item(item); }

    public boolean canEquip(JsonValue item) {
        String slot = item.getString("equipSlot", null);
        if (slot == null || (exploration.inDungeon() && !exploration.combat.cleared()) || items.getOrDefault(item.name, 0) <= 0) return false;
        if (GearLedger.maxDurability(item) > 0 && gear.item(item).durability <= 0) return false;
        return GearLedger.permitsEquip(item, heroId, nativeSchool, this::hasFlag);
    }

    public boolean equip(JsonValue item) {
        if (!canEquip(item)) return false;
        String slot = item.getString("equipSlot");
        if (item.name.equals(gear.equipped(slot))) gear.unequip(slot);
        else gear.equip(slot, item.name);
        applyEquipment();
        return true;
    }

    public List<ForgeService.Offer> forgeOffers(ForgeService.Action action) {
        return forge().offers(action, gold, storyChapter());
    }

    public int executeForge(ForgeService.Offer offer) {
        int outcome = forge().execute(offer);
        gold -= offer.coin;
        applyEquipment();
        return outcome;
    }

    private ForgeService forge() { return new ForgeService(campaign, items, gear, this::hasFlag, heroId); }

    private void applyEquipment() {
        JsonValue base = activeHero.require("baseStats");
        updateWeapon();
        exploration.applyGear(Math.round(total("maxHp", base)), Math.round(total("attack", base)), Math.round(total("defense", base)),
            Math.round(total("maxStamina", base)), total("moveSpeedPct", base), equippedWeapon().isEmpty() || weaponBroken());
        exploration.updateEmberCapacity(total("maxEmber", base), false);
        exploration.thermalResistance(total("thermalResistPct", base));
    }

    private void updateWeapon() {
        String id = equippedWeapon();
        JsonValue definition = campaign.require("items").get(id);
        String school = definition == null ? nativeSchool : definition.getString("weaponSchool", nativeSchool);
        if (school.equals(weaponSchool)) return;
        weaponSchool = school;
        if (nativeSchool.equals(school)) { exploration.combat.nativeWeapon(); return; }
        JsonValue profile = campaign.require("sharedProfiles").require("shared." + school);
        JsonValue primary = profile.require("primary"), secondary = profile.require("secondary");
        JsonValue stats = activeHero.require("stats");
        float range = primary.getFloat("rangePx"), cooldown = primary.getFloat("cooldownMs") / 1000;
        DungeonEncounter.Hammer swing = new DungeonEncounter.Hammer(stats.getInt("attack"), primary.getInt("maxTargets"), range,
            cooldown, 0.38f, 0.19f, primary.getFloat("attackMultiplier"), stats.getFloat("critChancePct") / 100,
            stats.getFloat("critDamageMultiplier"), primary.getFloat("staminaCost"));
        float charge = secondary.getFloat("chargeMs") / 1000;
        float multiplier = secondary.getFloat("attackMultiplier");
        DungeonEncounter.Heavy heavy = new DungeonEncounter.Heavy(charge, charge, secondary.getFloat("staminaCost", 0),
            multiplier, multiplier, 0.42f, 0.14f);
        exploration.combat.sharedWeapon(swing, heavy, secondary.getFloat("rangePx"), secondary.getFloat("radiusPx", 0),
            secondary.getFloat("cooldownMs") / 1000, secondary.getFloat("emberCost", 0), secondary.getInt("maxTargets"), range / (cooldown / 2));
    }

    private boolean weaponBroken() {
        return !equippedWeapon().isEmpty() && gear.item(campaign.require("items").require(equippedWeapon())).durability <= 0;
    }

    private float total(String stat, JsonValue base) {
        float value = base.getFloat(stat, 0);
        JsonValue ranks = campaign.require("forgeRisk").require("refinement").require("statsPerCompletedRank");
        for (String id : gear.equippedItems()) {
            if (!items.containsKey(id)) continue;
            JsonValue definition = campaign.require("items").require(id);
            GearLedger.Item item = gear.item(definition);
            JsonValue perRank = ranks.get(definition.getString("kind"));
            float upgrading = perRank == null ? 0 : perRank.getInt(stat, 0) * item.rank;
            value += (definition.require("stats").getFloat(stat, 0) + upgrading) * item.statFactor(GearLedger.maxDurability(definition));
        }
        return value;
    }

    private boolean wear(String slot, int every, boolean receivedHit) {
        String id = gear.equipped(slot);
        if (id == null || !items.containsKey(id)) return false;
        JsonValue definition = campaign.require("items").require(id);
        GearLedger.Item item = gear.item(definition);
        if (item.durability <= 0) return false;
        int count = receivedHit ? ++item.hits : ++item.uses;
        if (every > 1 && count % every != 0) return false;
        if (--item.durability == 0) {
            if (item.ward > 0) item.ward--;
            else if (!"rune".equals(definition.getString("kind"))) {
                items.remove(id);
                gear.remove(id);
            }
        }
        return true;
    }

    public void restoreEconomy(CampaignSave before) {
        gold = before.gold;
        items.clear();
        items.putAll(before.items);
        gear.restore(before.gear);
        applyEquipment();
        exploration.combat.restorePools(before.health, before.ammunition);
    }

    public int storyChapter() {
        if (hasFlag("smith_identity_revealed")) return 5;
        if (hasFlag("furnace_overseer_defeated_and_energy_key_collected")) return 4;
        if (hasFlag("grove_sentinel_defeated_and_coordinates_collected")) return 3;
        if (hasFlag("jailer_defeated_and_ember_collected")) return 2;
        return exploration.questStarted() ? 1 : 0;
    }

    public boolean acceptsPurchase(JsonValue item) {
        String required = item.getString("requiredBossFlag", null);
        return item.has("baseBuyPrice") && item.getInt("availableChapter") <= storyChapter()
            && !item.getBoolean("questProtected") && item.getBoolean("sellable", true)
            && !"weapon".equals(item.getString("kind")) && (required == null || hasFlag(required));
    }

    public boolean buy(JsonValue item) {
        if (!"camp".equals(exploration.room.id) || !acceptsPurchase(item)) return false;
        int price = item.getInt("baseBuyPrice");
        if (gold < price || ownedCount(item.name) >= item.getInt("maxStack")) return false;
        grantItem(item.name, 1);
        gold -= price;
        return true;
    }

    public int salePrice(JsonValue item) {
        if (!item.has("baseBuyPrice") || !item.getBoolean("sellable", true) || item.getBoolean("questProtected")
            || "weapon".equals(item.getString("kind")) || "rune".equals(item.getString("kind"))) return 0;
        if (gear.isEquipped(item.name)) return 0;
        return Math.max(1, item.getInt("baseBuyPrice") * 2 / 5);
    }

    public boolean sell(JsonValue item) {
        int value = salePrice(item);
        if (!"camp".equals(exploration.room.id) || value <= 0 || !consumeItem(item.name)) return false;
        gold += value;
        if (ownedCount(item.name) == 0) gear.remove(item.name);
        return true;
    }

    public boolean canUseConsumable(String item) {
        if (!canStartConsumable(item)) return false;
        if ("energy_potion".equals(item)) return exploration.ember() < exploration.emberMax();
        return ("health_potion".equals(item) || "repair_kit".equals(item))
            && exploration.combat.health() < exploration.combat.maxHealth()
            && gear.itemCooldown(HEALTH_CONSUMABLE) == 0
            && (!inEncounter() || healUses < (bossRoom() ? 4 : 3));
    }

    private boolean canStartConsumable(String item) {
        return !dead() && !exploration.combat.practicing() && healRemaining == 0 && gear.itemCooldown(SHARED_CONSUMABLE) == 0
            && gear.itemCooldown(item) == 0 && items.getOrDefault(item, 0) > 0;
    }

    private JsonValue consumableEffect(String item) {
        String id = campaign.require("items").require(item).require("effectIds").getString(0);
        return campaign.require("itemEffects").require(id);
    }

    private void setConsumableCooldown(String item, JsonValue effect) {
        gear.itemCooldown(SHARED_CONSUMABLE, 2);
        gear.itemCooldown(item, effect.getFloat("cooldownSec"));
    }

    public boolean requestConsumable(String item) {
        if (!canUseConsumable(item)) return false;
        healItem = item;
        if (inEncounter()) healRemaining = 0.65f;
        else commitConsumable(false);
        return true;
    }

    public boolean canFieldRepair(JsonValue item) {
        return canStartConsumable("repair_kit") && !inEncounter() && !exploration.combat.practicing()
            && items.containsKey(item.name) && GearLedger.maxDurability(item) > 0
            && gear.item(item).durability < GearLedger.maxDurability(item);
    }

    public boolean fieldRepair(JsonValue item) {
        if (!canFieldRepair(item) || !consumeItem("repair_kit")) return false;
        GearLedger.Item target = gear.item(item);
        target.durability = Math.min(GearLedger.maxDurability(item), target.durability + 20);
        setConsumableCooldown("repair_kit", consumableEffect("repair_kit"));
        applyEquipment();
        return true;
    }

    private boolean inEncounter() { return exploration.inDungeon() && !exploration.combat.cleared(); }

    private boolean bossRoom() {
        for (DungeonEncounter.Rat enemy : exploration.combat.rats()) if (boss(enemy.assetId)) return true;
        return false;
    }

    private boolean consumeItem(String id) {
        int count = items.getOrDefault(id, 0);
        if (count == 0) return false;
        if (count == 1) items.remove(id);
        else items.put(id, count - 1);
        return true;
    }

    private void commitConsumable(boolean combat) {
        JsonValue effect = consumableEffect(healItem);
        JsonValue params = effect.require("params");
        boolean restoresEmber = "restore_ember".equals(effect.getString("action"));
        boolean applied;
        if (restoresEmber) {
            float before = exploration.ember();
            exploration.restoreEmber(params.getFloat("amount"));
            applied = exploration.ember() > before;
        } else applied = exploration.combat.heal(params.getInt("hp"));
        if (applied) {
            consumeItem(healItem);
            setConsumableCooldown(healItem, effect);
            if (!restoresEmber) gear.itemCooldown(HEALTH_CONSUMABLE, 6);
            if (combat && !restoresEmber) healUses++;
            saveDirty = true;
        }
        healItem = null;
    }

    private void restoreEmberFromGear(String trigger) {
        JsonValue catalog = campaign.require("items");
        for (String itemId : gear.equippedItems()) {
            if (!items.containsKey(itemId)) continue;
            JsonValue item = catalog.require(itemId);
            JsonValue hidden = item.get("hiddenEffectIds");
            if (hidden == null || gear.item(item).durability == 0) continue;
            for (JsonValue id : hidden) {
                JsonValue effect = campaign.require("itemEffects").require(id.asString());
                if (!trigger.equals(effect.getString("trigger")) || !"restore_ember".equals(effect.getString("action"))) continue;
                if (!isHiddenEffectRevealed(itemId, effect)) {
                    JsonValue rule = effect.require("revealCondition");
                    if ("counter_at_least".equals(rule.getString("type"))) {
                        gear.countEffect(itemId, rule.getString("counter"), rule.getInt("value"));
                        saveDirty = true;
                    }
                    continue;
                }
                if (gear.itemCooldown(id.asString()) > 0) continue;
                exploration.restoreEmber(effect.require("params").getFloat("amount"));
                gear.itemCooldown(id.asString(), effect.getFloat("cooldownSec"));
                saveDirty = true;
            }
        }
    }

    public boolean isHiddenEffectRevealed(String itemId, JsonValue effect) {
        JsonValue rule = effect.require("revealCondition");
        if ("counter_at_least".equals(rule.getString("type"))) {
            return gear.effectCount(itemId, rule.getString("counter")) >= rule.getInt("value");
        }
        if ("all_flags".equals(rule.getString("type"))) {
            for (JsonValue flag : rule.require("flags")) if (!hasFlag(flag.asString())) return false;
            return true;
        }
        return false;
    }

    public String emberEffectDescription(String itemId, String effectId) {
        JsonValue effect = campaign.require("itemEffects").require(effectId);
        if (!"restore_ember".equals(effect.getString("action"))) return "";
        return isHiddenEffectRevealed(itemId, effect) ? effect.getString("descriptionVi") : "Hiệu ứng ẩn: ???";
    }

    private void awardChapterRewards() {
        for (JsonValue reward : campaign.require("chapterRewards")) {
            if (!hasFlag(reward.getString("triggerFlag"))) continue;
            if (reward.getBoolean("availableAtCamp") && !"camp".equals(exploration.room.id)) continue;
            if (!exploration.claimUnique(reward.getString("id"))) continue;
            for (JsonValue grant : reward.require("grants")) {
                if ("coin".equals(grant.name)) gold += grant.asInt();
                else grantItem(grant.name, grant.asInt());
            }
            saveDirty = true;
        }
    }

    public String travelLabel(JsonValue route) {
        String target = route.getString("target");
        return exploration.roomName(target) + (canTravel(route) ? "" : " · " + exploration.levelHint(target));
    }

    public boolean travel(JsonValue route) {
        JsonValue spawn = route.require("targetSpawn");
        boolean moved = exploration.travel(route.getString("target"), route.getString("requires"), spawn.getFloat(0), spawn.getFloat(1));
        if (moved) roomChanged();
        return moved;
    }

    public void returnToCamp() {
        exploration.returnToCamp();
        roomChanged();
    }

    public CampaignSave snapshot() {
        return exploration.snapshot(heroId, gold, deathLoss, tutorial.stage(), items, gear.encode());
    }

    public void restore(CampaignSave save) {
        begin();
        gold = save.gold;
        if (!save.gear.isEmpty() || !save.items.isEmpty()) {
            items.clear();
            items.putAll(save.items);
        }
        gear.restore(save.gear);
        applyEquipment();
        exploration.restore(save);
        exploration.loadSkillPools(save.skillPools);
        tutorial.restore(save.tutorialStage);
        deathLoss = save.deathLoss;
        resume();
    }

    public boolean takeSaveDirty() {
        boolean dirty = saveDirty;
        saveDirty = false;
        return dirty;
    }

    public boolean dead() { return exploration.combat.health() == 0; }

    public boolean showDeathMenu() { return dead() && defeatTime >= 0.8f; }

    public String deathSummary() {
        return "Mất " + deathLoss + " xu · Còn " + gold + " xu · " + exploration.checkpointName();
    }

    public void respawn(boolean camp) {
        bounty = null;
        exploration.respawn(camp);
        pendingDodge = pendingAttack = pendingCharge = pendingReload = false;
        accumulator = defeatTime = 0;
        deathLoss = 0;
        resume();
    }

    public void setAudioEnabled(boolean enabled) {
        audioEnabled = enabled;
    }

    private void setCampAudio(boolean camp) {
        boolean play = camp && audioEnabled;
        if (music != null) {
            if (play) music.play();
            else music.pause();
        }
        if (ambience != null) {
            if (play) ambience.play();
            else ambience.pause();
        }
    }

    private void roomChanged() {
        dodgeTrailRemaining = dodgeNoticeRemaining = 0;
        if (sceneArt == null) setCampAudio("camp".equals(exploration.room.id));
        else {
            sceneArt.preload(exploration.room);
            healUses = 0;
            healRemaining = 0;
            healItem = null;
            awardChapterRewards();
            String[] audioChapters = {"camp", "chapter_I", "chapter_II", "chapter_III", "chapter_IV", "chapter_V"};
            sceneAudio.scene(audioChapters[missionCatalog.require(exploration.room.id).getInt("chapter")], true);
        }
    }

    public void render(SpriteBatch batch, float dt, float dx, float dy) {
        sceneTime += dt;
        if (tutorial != null && !dead() && "camp".equals(currentScene()) && Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
            tutorial.restart();
            saveDirty = true;
        }
        if (tutorial != null && !dead() && Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            tutorial.skip();
            saveDirty = true;
        }
        pendingDodge |= Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) pendingSkill = 0;
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) pendingSkill = 1;
        pendingRune |= Gdx.input.isKeyJustPressed(Input.Keys.NUM_3);
        pendingAttack |= Gdx.input.isKeyJustPressed(Input.Keys.F)
            || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        pendingCharge |= Gdx.input.isKeyJustPressed(Input.Keys.R)
            || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        pendingReload |= Gdx.input.isKeyJustPressed(Input.Keys.X);
        boolean chargeHeld = Gdx.input.isKeyPressed(Input.Keys.R) || Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        boolean guardHeld = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        accumulator += dt;
        while (accumulator >= STEP) {
            boolean wasDodging = exploration.dodge.active();
            if (tutorial != null) tutorial.prepare(exploration);
            DungeonEncounter encounter = exploration.combat;
            int health = encounter.health();
            int xp = exploration.progression.experience();
            int defeated = encounter.defeatedCount();
            int lesson = tutorial == null ? -1 : tutorial.stage();
            float previousX = exploration.x, previousY = exploration.y;
            if (gear != null) gear.advance(STEP);
            boolean healing = healRemaining > 0;
            if (!healing && pendingReload && exploration.inDungeon()) encounter.tryReload(exploration.dodge);
            if (!healing && pendingSkill >= 0) exploration.requestSkill(pendingSkill, weaponSchool);
            pendingSkill = -1;
            exploration.step(STEP, healing ? 0 : dx, healing ? 0 : dy, !healing && pendingDodge, !healing && pendingAttack,
                !healing && pendingCharge, !healing && chargeHeld, !healing && guardHeld);
            updateDodgeFeedback(wasDodging, healing);
            if (healing) {
                healRemaining = Math.max(0, healRemaining - STEP);
                if (encounter.health() < health) { healRemaining = 0; healItem = null; }
                else if (healRemaining == 0) commitConsumable(true);
            }
            if (tutorial != null) tutorial.step(exploration, previousX, previousY, STEP);
            if (tutorial != null && (lesson != tutorial.stage() || xp != exploration.progression.experience()
                || health != encounter.health() || defeated != encounter.defeatedCount()
                || encounter.projectileFired() || encounter.reloadCommitted())) saveDirty = true;
            if (gear != null && exploration.inDungeon()) {
                if (encounter.parryHit()) restoreEmberFromGear("on_successful_parry");
                runeVisualRemaining = Math.max(0, runeVisualRemaining - STEP);
                if (pendingRune && !healing) castRune();
                boolean worn = false;
                ClassSkill committed = exploration.committedSkill();
                if (committed != null) {
                    play(committed.id);
                    if (committed.school != null) worn = wear("weapon", 1, false);
                    saveDirty = true;
                }
                if (encounter.attackCommitted()) {
                    worn |= wear("weapon", encounter.heavySwing() ? 1 : 3, false);
                    saveDirty = true;
                }
                if (health > encounter.health()) {
                    worn |= wear("head", 4, true);
                    worn |= wear("body", 4, true);
                    worn |= wear("hands", 4, true);
                    worn |= wear("feet", 4, true);
                    worn |= wear("accessory", 10, true);
                }
                if (encounter.blockCommitted()) {
                    worn |= wear("offhand", 3, true);
                    saveDirty = true;
                }
                if (worn) applyEquipment();
            }
            pendingRune = false;
            if ((exploration.inDungeon() || encounter.practicing()) && health > 0) {
                if (encounter.hammerHit()) {
                    if ("hammer".equals(weaponSchool)) play("combat.hit.hammer");
                    else if ("blade".equals(weaponSchool)) play("combat.attack.sword");
                    else if ("alchemy".equals(weaponSchool)) play("combat.hit.flask");
                }
                if (encounter.projectileFired()) {
                    String cast = "firearm".equals(weaponSchool) ? "gun" : "alchemy".equals(weaponSchool) ? "flask" : weaponSchool;
                    play("combat.cast." + cast);
                }
                if (encounter.reloadCommitted()) play("combat.reload");
                if (sceneAudio == null && encounter.ratContact()) play("rat.lunge");
                else if (sceneAudio != null) {
                    if (encounter.enemyImpact() != null) play(encounter.enemyImpact() + ".active");
                    if (encounter.enemyWarning() != null) play(encounter.enemyWarning() + ".telegraph");
                }
                if (encounter.parryHit()) play("combat.parry");
                if (encounter.health() == 0) {
                    bounty = null;
                    deathLoss = (int) ((long) gold * deathPenalty / 100);
                    gold -= deathLoss;
                    play("death.commit");
                }
                else if (health != encounter.health()) play(encounter.guardHit() ? "combat.guard" : "combat.hurt");
            }
            pendingDodge = pendingAttack = pendingCharge = false;
            pendingReload = false;
            accumulator -= STEP;
        }
        if (bounty != null && exploration.combat.cleared()) advanceBounty();
        if (campaign != null) awardChapterRewards();
        if (healRemaining == 0 && Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Exploration.Room previous = exploration.room;
            boolean interacted = exploration.interact();
            if (previous != exploration.room) roomChanged();
            if (tutorial != null && interacted) saveDirty = true;
            if (campaign != null) {
                String collection = exploration.takeCollectedInteraction();
                JsonValue grant = collection == null ? null : campaign.require("interactions").get(collection);
                if (grant != null) grantItem(grant.getString("itemId"), grant.getInt("quantity"));
                if (bounty != null && "camp".equals(exploration.room.id)) bounty = null;
            }
        }
        if (exploration.combat.health() == 0) defeatTime += dt;

        String animation = exploration.dodge.active() ? "dodge" : exploration.moving ? "run" : "idle";
        animationTime = animation.equals(lastAnimation) ? animationTime + dt : 0;
        lastAnimation = animation;
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (sceneArt == null) batch.draw(art.get(exploration.room.background).texture, 0, 0);
        else {
            sceneArt.background(batch, exploration.room, width);
            if ("ember_core_arena".equals(exploration.room.id)) {
                String core = "unstable";
                for (JsonValue choice : campaign.require("ending").require("choices")) {
                    if (hasFlag(choice.getString("setsFlag"))) core = choice.getString("coreCell");
                }
                sceneArt.emberCore(batch, core);
            }
            sceneArt.atmosphere(batch, exploration.room.id, width, sceneTime);
        }
        DungeonEncounter.Rat[] enemies = exploration.combat.rats();
        int ratCount = enemies.length;
        if (ratCount > 0) {
            System.arraycopy(enemies, 0, visibleRats, 0, ratCount);
            Arrays.sort(visibleRats, 0, ratCount, Comparator.comparingDouble(rat -> rat.y));
            if (warnings == null) drawLanes(batch, ratCount);
            else {
                batch.end();
                drawWarnings(ratCount);
                batch.begin();
            }
        }
        int ratIndex = 0;
        boolean playerDrawn = false;
        for (Exploration.Prop prop : exploration.room.props) {
            if (!exploration.isVisible(prop)) continue;
            while (ratIndex < ratCount && visibleRats[ratIndex].y <= prop.y) {
                DungeonEncounter.Rat rat = visibleRats[ratIndex++];
                if (!playerDrawn && exploration.y < rat.y) {
                    drawPlayer(batch, animation);
                    playerDrawn = true;
                }
                drawRat(batch, rat);
            }
            if (!playerDrawn && exploration.y < prop.y) {
                drawPlayer(batch, animation);
                playerDrawn = true;
            }
            String cell = "enter_dungeon".equals(prop.interaction) && !exploration.questStarted()
                ? "closed" : prop.cell;
            if ("chest_closed".equals(cell) && exploration.isClaimed(prop)) cell = "chest_open";
            if (sceneArt != null) sceneArt.prop(batch, prop, cell);
            else {
                Art sprite = art.get(prop.asset);
                sprite.draw(batch, height, prop.x, prop.y, cell == null ? null : sprite.cells.get(cell), false);
            }
        }
        while (ratIndex < ratCount) {
            DungeonEncounter.Rat rat = visibleRats[ratIndex++];
            if (!playerDrawn && exploration.y < rat.y) {
                drawPlayer(batch, animation);
                playerDrawn = true;
            }
            drawRat(batch, rat);
        }
        if (!playerDrawn) drawPlayer(batch, animation);
        if (sceneArt != null && exploration.inDungeon()) {
            sceneArt.gadgets(batch, exploration);
            if (runeVisualRemaining > 0) sceneArt.impact(batch, runeVisual, exploration.x, exploration.y,
                0.32f - runeVisualRemaining, exploration.facing);
            for (DungeonEncounter.Projectile projectile : exploration.combat.projectiles()) {
                sceneArt.projectile(batch, weaponSchool, projectile.x, projectile.y, projectile.dx);
            }
        }
        if (sceneArt != null) sceneArt.foreground(batch, exploration.room.id);
        drawHud(batch);
        batch.end();
    }

    private void updateDodgeFeedback(boolean wasDodging, boolean healing) {
        dodgeTrailRemaining = Math.max(0, dodgeTrailRemaining - STEP);
        dodgeNoticeRemaining = Math.max(0, dodgeNoticeRemaining - STEP);
        if (dead()) return;
        DodgeAction.Result result = healing && pendingDodge ? DodgeAction.Result.BUSY : exploration.dodgeResult();
        switch (result) {
            case STARTED:
                dodgeTrailRemaining = DODGE_TRAIL_SECONDS;
                dodgeNoticeRemaining = 0;
                play("combat.dodge");
                break;
            case COOLDOWN: showDodgeNotice("Lướt né đang hồi."); break;
            case STAMINA: showDodgeNotice("Thiếu thể lực để lướt."); break;
            case BUSY: showDodgeNotice("Chờ hết động tác để lướt."); break;
            default:
                if (wasDodging && !exploration.dodge.active()) {
                    float dx = exploration.x - exploration.dodgeOriginX();
                    float dy = exploration.y - exploration.dodgeOriginY();
                    if (dx * dx + dy * dy < 18 * 18) showDodgeNotice("Vướng vật cản. Giữ hướng khác để lướt.");
                }
                break;
        }
        if (exploration.inDungeon() && exploration.combat.dodgeAvoidedHit()) showDodgeNotice("Đã né được đòn!");
    }

    private void showDodgeNotice(String text) {
        dodgeNotice = text;
        dodgeNoticeRemaining = 0.95f;
    }

    private void drawPlayer(SpriteBatch batch, String animation) {
        DungeonEncounter encounter = exploration.combat;
        if (sceneArt != null && !dead() && exploration.casting() != null) {
            sceneArt.hero(batch, weaponSchool, exploration.casting().id, exploration.x, exploration.y, exploration.facing, exploration.castProgress(), 0);
            return;
        }
        Art sprite = art.get("hero." + animation);
        float time = exploration.dodge.active() ? exploration.dodge.elapsed() : animationTime;
        if (encounter.health() == 0) {
            sprite = art.get("hero.hurt_defeat");
            animation = "defeat";
            time = defeatTime;
        } else if (encounter.swinging()) {
            animation = encounter.counterSwing() ? "parry_counter" : encounter.heavySwing() ? "heavy_release" : "attack";
            sprite = art.get("attack".equals(animation) ? "hero.attack" : "hero.guard_parry_heavy");
            time = encounter.hammerElapsed();
        } else if (encounter.charging()) {
            sprite = art.get("hero.guard_parry_heavy");
            animation = "heavy_prepare";
            time = encounter.chargeTime();
        } else if (encounter.guarding()) {
            sprite = art.get("hero.guard_parry_heavy");
            animation = encounter.guardHit() ? "guard_hit" : "guard_enter";
            time = encounter.guardHit() ? encounter.guardHitElapsed() : encounter.guardElapsed();
        } else if (encounter.hurt() && !exploration.dodge.active()) {
            sprite = art.get("hero.hurt_defeat");
            animation = "hurt";
            time = encounter.hurtElapsed();
        }
        if (sceneArt != null) sceneArt.shadow(batch, exploration.x, exploration.y, 39, 12);
        if (sceneArt != null && dodgeTrailRemaining > 0 && !dead()) {
            sceneArt.dodgeTrail(batch, pixel, weaponSchool, exploration, 1 - dodgeTrailRemaining / DODGE_TRAIL_SECONDS);
        }
        if (sceneArt != null && encounter.reloading() && !exploration.dodge.active() && !encounter.hurt()) {
            sceneArt.hero(batch, weaponSchool, "reload", exploration.x, exploration.y, exploration.facing, encounter.reloadProgress(), 0);
            return;
        }
        if (sceneArt == null && exploration.dodge.active()) {
            drawClip(batch, art.get("vfx.combat"), "dodge_dust", exploration.dodge.elapsed(),
                exploration.x - exploration.facing * 7, exploration.y, exploration.facing < 0);
        }
        if (encounter.hurt()) batch.setColor(1, 0.64f, 0.56f, 1);
        if (sceneArt == null) {
            drawClip(batch, sprite, animation, time, exploration.x, exploration.y, exploration.facing < 0);
        } else {
            JsonValue clip = sprite.animations.get(animation);
            float progress = time / duration(clip);
            sceneArt.hero(batch, weaponSchool, animation, exploration.x, exploration.y, exploration.facing, progress,
                (int) (time * clip.getInt("fps")));
        }
        batch.setColor(Color.WHITE);
    }

    private void drawClip(SpriteBatch batch, Art sprite, String animation, float time, float x, float y, boolean flip) {
        JsonValue clip = sprite.animations.get(animation);
        JsonValue frames = clip.get("frames");
        int elapsedFrames = (int) (time * clip.getInt("fps"));
        if (sceneArt != null) {
            sceneArt.effect(batch, animation, x, y, flip ? -1 : 1, time / duration(clip), elapsedFrames);
            return;
        }
        int index = clip.getBoolean("loop") ? elapsedFrames % frames.size : Math.min(elapsedFrames, frames.size - 1);
        sprite.draw(batch, height, x, y, frames.get(index), flip);
    }

    private void drawLanes(SpriteBatch batch, int count) {
        DungeonEncounter encounter = exploration.combat;
        for (int i = 0; i < count; i++) {
            DungeonEncounter.Rat rat = visibleRats[i];
            if (rat.windup <= 0 || rat.hp == 0) continue;
            float laneWidth = encounter.laneWidth();
            float angle = -(float) Math.toDegrees(Math.atan2(rat.aimY, rat.aimX));
            batch.setColor(1, 0.37f, 0.16f, 0.56f);
            batch.draw(pixel, rat.x, height - rat.y - laneWidth / 2, 0, laneWidth / 2,
                encounter.laneLength(), laneWidth, 1, 1, angle, 0, 0, 1, 1, false, false);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawWarnings(int count) {
        warnings.setProjectionMatrix(viewport.getCamera().combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        warnings.begin(ShapeRenderer.ShapeType.Filled);
        if (tutorial != null && tutorial.warning() && exploration.combat.practicing()) {
            warnings.setColor(1, 0.64f, 0.24f, 0.42f);
            warnings.circle(tutorial.warningX(), height - tutorial.warningY(), OpeningTutorial.WARNING_RADIUS, 32);
        }
        for (int i = 0; i < count; i++) {
            DungeonEncounter.Rat enemy = visibleRats[i];
            if (enemy.windup <= 0 || enemy.hp == 0) continue;
            EnemyAttack attack = enemy.attack;
            float x = enemy.zoneX, y = height - enemy.zoneY;
            float angle = -(float) Math.toDegrees(Math.atan2(enemy.aimY, enemy.aimX));
            float opacity = 0.28f + 0.24f * (1 - enemy.windup / enemy.warningDuration);
            warnings.setColor(1, attack.blockable ? 0.52f : 0.17f, 0.08f, opacity);
            switch (attack.shape) {
                case LANE:
                    warnings.rect(x, y - attack.width / 2, 0, attack.width / 2, attack.range, attack.width, 1, 1, angle);
                    break;
                case CONE: warnings.arc(x, y, attack.range, angle - attack.spread / 2, attack.spread, 20); break;
                case CIRCLE: warnings.circle(x, y, attack.range, 32); break;
                case RING:
                    for (int segment = 0; segment < 40; segment++) {
                        float degrees = segment * 9;
                        float startX = MathUtils.cosDeg(degrees);
                        float startY = MathUtils.sinDeg(degrees);
                        float endX = MathUtils.cosDeg(degrees + 9);
                        float endY = MathUtils.sinDeg(degrees + 9);
                        float ax = x + startX * attack.innerRadius, ay = y + startY * attack.innerRadius;
                        float bx = x + endX * attack.innerRadius, by = y + endY * attack.innerRadius;
                        float cx = x + endX * attack.range, cy = y + endY * attack.range;
                        warnings.triangle(ax, ay, bx, by, cx, cy);
                        warnings.triangle(ax, ay, cx, cy, x + startX * attack.range, y + startY * attack.range);
                    }
                    break;
                default: break;
            }
        }
        warnings.end();
    }

    private void drawRat(SpriteBatch batch, DungeonEncounter.Rat rat) {
        if (OpeningTutorial.TARGET_ID.equals(rat.assetId)) {
            boolean ranged = "firearm".equals(weaponSchool) || "bow".equals(weaponSchool) || "magic".equals(weaponSchool);
            sceneArt.trainingTarget(batch, rat.x, rat.y, ranged, rat.hurt > 0);
            return;
        }
        Art sprite = art.get("enemy.rat");
        String animation = "move";
        float elapsed = sceneTime;
        if (rat.hp == 0) {
            animation = "defeat";
            elapsed = rat.defeat;
        } else if (rat.phaseTransition > 0) {
            sceneArt.enemy(batch, rat.assetId, "phase_transition", rat.x, rat.y, rat.facing, 1 - rat.phaseTransition / 0.45f, 0);
            return;
        } else if (rat.windup > 0 || rat.recovery > 0) {
            animation = "attack";
            elapsed = rat.windup > 0 ? Math.max(0, rat.attackLead - rat.windup)
                : rat.attackLead + rat.attack.recovery - rat.recovery;
        } else if (rat.hurt > 0 || rat.stagger > 0) {
            animation = "hurt";
            elapsed = rat.stagger > 0 ? 0.2f : 0.3f - rat.hurt;
        }
        if (rat.hp > 0 && rat.hurt > 0) batch.setColor(1, 0.68f, 0.60f, 1);
        if (sceneArt == null) drawClip(batch, sprite, animation, elapsed, rat.x, rat.y, rat.facing > 0);
        else {
            boolean mechanical = !"enemy.rat".equals(rat.assetId);
            sceneArt.shadow(batch, rat.x, rat.y, mechanical ? 67 : 27, mechanical ? 18 : 8);
            JsonValue clip = sprite.animations.get(animation);
            float progress = elapsed / duration(clip);
            if (mechanical && "attack".equals(animation)) {
                progress = rat.windup > 0 ? 0.5f * (1 - rat.windup / rat.warningDuration)
                    : 0.5f + 0.5f * (1 - rat.recovery / rat.attack.recovery);
            }
            sceneArt.enemy(batch, rat.assetId, animation, rat.x, rat.y, rat.facing, progress,
                (int) (elapsed * clip.getInt("fps")));
        }
        batch.setColor(Color.WHITE);
        if (rat.hurt > 0 && rat.defeat < 0.3f) {
            float impactTime = rat.hp == 0 ? rat.defeat : 0.3f - rat.hurt;
            if ("hammer".equals(weaponSchool)) {
                drawClip(batch, art.get("vfx.combat"), "hammer_impact", impactTime, rat.x, rat.y, false);
            } else if ("blade".equals(weaponSchool) || "alchemy".equals(weaponSchool)) {
                sceneArt.impact(batch, "blade".equals(weaponSchool) ? "blade_slash" : "flask_splash",
                    rat.x, rat.y, impactTime, exploration.facing);
            }
        }
    }

    private void play(String event) {
        if (sceneAudio != null) {
            sceneAudio.play(event);
            return;
        }
        Sound effect = effects.get(event);
        if (audioEnabled && effect != null) effect.play(volumes.get(event));
    }

    private void drawHud(SpriteBatch batch) {
        boolean camp = "camp".equals(exploration.room.id);
        DungeonEncounter encounter = exploration.combat;
        Exploration.Exit exit = exploration.nearbyExit();
        String hint = "";
        if (exploration.nearbyBlacksmith() != null) {
            hint = exploration.questStarted() ? ""
                : "E — Nói chuyện với thợ trưởng và nhận nhiệm vụ";
        } else if (exit != null) {
            hint = exploration.isOpen(exit) ? "E — Đi đến " + exploration.roomName(exit.target)
                : (camp ? "Hãy nhận nhiệm vụ từ thợ trưởng." : !exploration.levelOpen(exit.target) ? exploration.levelHint(exit.target)
                : "Hãy hoàn thành mục tiêu để mở lối.");
        }
        if (encounter.health() == 0) hint = "Bạn đã gục. Nhấn Esc để tạm dừng.";
        else if (!camp && encounter.counterReady()) hint = "Đỡ đúng nhịp. Nhấn F để phản đòn.";
        if (hud != null) {
            JsonValue mission = missionCatalog.require(exploration.room.id);
            Exploration.Prop prop = exploration.nearbyObjective();
            if (prop != null && !dead()) hint = "E — " + interactionLabel(mission, prop);
            if (hint.isEmpty()) hint = tutorial.hint(exploration.inDungeon(), weaponSchool);
            if (healRemaining > 0) hint = "Đang dùng vật phẩm hồi phục…";
            String title = mission.getString("titleVi");
            String objective = questObjective(mission);
            if (bounty != null) {
                title = bounty.definition.getString("nameVi");
                objective = bounty.objective();
                if (exploration.nearReplayExit()) hint = "E — Rút lui về Trại Tro Tàn";
            }
            if (dodgeNoticeRemaining > 0 && !dead()) hint = dodgeNotice;
            hud.draw(batch, font, width, height, encounter.health(), encounter.maxHealth(), exploration.dodge.stamina(),
                exploration.dodge.maxStamina(), exploration.progression, title, objective, hint,
                encounter.ammunition(), encounter.magazineCapacity());
            hud.skills(batch, font, width, height, exploration, activeRune(), activeRuneCooldown());
            for (DungeonEncounter.Rat enemy : encounter.rats()) {
                if (boss(enemy.assetId) && enemy.hp > 0) {
                    hud.boss(batch, font, width, height, title, enemy.hp, enemy.maxHealth);
                }
            }
            return;
        }
        panel(batch, 10, height - 63, width - 20, 53);
        font.setColor(COPPER);
        font.draw(batch, exploration.room.name, 20, height - 17);
        LevelProgression progress = exploration.progression;
        String experience = "Lv " + progress.current().number + "  EXP " + progress.experience();
        if (!progress.atCap()) experience += "/" + progress.nextThreshold();
        font.draw(batch, experience, width - 355, height - 17);
        font.draw(batch, "Thể lực", width - 205, height - 17);
        batch.setColor(0.2f, 0.18f, 0.17f, 1);
        batch.draw(pixel, width - 145, height - 28, 122, 5);
        batch.setColor(STAMINA);
        batch.draw(pixel, width - 145, height - 28, 122 * exploration.dodge.staminaFraction(), 5);
        batch.setColor(Color.WHITE);
        font.setColor(CREAM);
        String objective = camp
            ? exploration.questStarted() ? questTitle + " — Đã nhận nhiệm vụ Mảnh Tàn Lửa." : exploration.room.objective
            : encounter.cleared() ? "Đã dọn hết chuột. Hành lang tiếp theo đang được xây dựng."
            : "Dọn đàn chuột ở lối vào Hầm ngục.";
        font.draw(batch, objective, 20, height - 39);

        if (!camp) {
            font.setColor(HEALTH);
            font.draw(batch, "HP " + encounter.health() + "/" + encounter.maxHealth(), width - 112, height - 39);
            font.setColor(CREAM);
        }
        if (hint.isEmpty()) hint = camp ? "WASD / Phím hướng: Di chuyển    Space: Né    Esc: Trở về menu"
            : "F: Đánh    Giữ R: Tích lực    Shift: Đỡ    Space: Né    Esc: Menu";
        if (dodgeNoticeRemaining > 0 && !dead()) hint = dodgeNotice;
        panel(batch, 10, 9, width - 20, 30);
        font.draw(batch, hint, 20, 32);
    }

    private static boolean boss(String id) {
        return "enemy.jailer".equals(id) || "enemy.grove_sentinel".equals(id) || "enemy.furnace_overseer".equals(id)
            || "enemy.final_forge_guardian".equals(id);
    }

    private String questObjective(JsonValue mission) {
        for (JsonValue goal : mission.require("requiredObjectives")) {
            if (!objectiveComplete(mission, goal)) return goal.getString("labelVi");
        }
        return "Đã hoàn thành mục tiêu.";
    }

    public String currentScene() { return exploration.room.id; }

    public boolean visited(String scene) { return exploration.visited(scene); }

    public boolean isCheckpoint(String scene) { return exploration.checkpointId().equals(scene); }

    public boolean missionComplete(JsonValue mission) {
        for (JsonValue goal : mission.require("requiredObjectives")) {
            if (!objectiveComplete(mission, goal)) return false;
        }
        return true;
    }

    public boolean objectiveComplete(JsonValue mission, JsonValue goal) {
        String scene = mission.getString("sceneId");
        switch (goal.getString("kind")) {
            case "canonical_flag": return hasFlag(goal.getString("flag"));
            case "clear_scene_enemies": return exploration.defeatedInRoom(scene, goal.getString("enemyAssetId"));
            case "prop_interaction":
                return exploration.claimed(scene + "/" + goal.getString("propId"))
                    || ("talk_blacksmith".equals(goal.getString("interaction")) && exploration.questStarted());
            case "local_event":
                if ("ending_choice_confirmed".equals(goal.getString("eventId"))) {
                    for (JsonValue choice : campaign.require("ending").require("choices")) {
                        if (hasFlag(choice.getString("setsFlag"))) return true;
                    }
                }
                return false;
            default: return false;
        }
    }

    private static String interactionLabel(JsonValue mission, Exploration.Prop prop) {
        if ("collect_ember".equals(prop.interaction)) return "Thu Mảnh Tàn Lửa";
        if ("talk_guard".equals(prop.interaction) || "talk_archivist".equals(prop.interaction)) return "Xem đường đi";
        if ("open_quest_log".equals(prop.interaction)) return "Xem hợp đồng săn quái";
        if ("open_shop".equals(prop.interaction)) return "Mua bán với thương nhân";
        if ("talk_merchant".equals(prop.interaction)) return "Nói chuyện với thương nhân";
        if ("rest".equals(prop.interaction)) return "Nghỉ bên lửa trại";
        if ("open_forge".equals(prop.interaction)) return "Mở lò rèn";
        if ("open_storage".equals(prop.interaction)) return "Mở kho của Trại";
        if ("choose_ember_fate".equals(prop.interaction)) return "Chọn số phận Ember Core";
        for (JsonValue goal : mission.require("requiredObjectives")) {
            if (prop.id.equals(goal.getString("propId", ""))) return goal.getString("labelVi");
        }
        for (JsonValue goal : mission.require("optionalObjectives")) {
            if (prop.id.equals(goal.getString("propId", ""))) return goal.getString("labelVi");
        }
        return "collect_prison_key".equals(prop.interaction) ? "Mở rương lấy chìa khóa" : "Tương tác";
    }

    private void panel(SpriteBatch batch, int x, int y, int w, int h) {
        batch.setColor(0.065f, 0.052f, 0.05f, 0.94f);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(COPPER);
        batch.draw(pixel, x, y + h - 1, w, 1);
        batch.setColor(Color.WHITE);
    }

    public void dispose() {
        font.dispose();
        if (warnings != null) warnings.dispose();
        if (sceneArt != null) sceneArt.dispose();
        for (Art sprite : art.values()) if (sprite.texture != null) sprite.texture.dispose();
        for (Sound effect : effects.values()) effect.dispose();
        if (music != null) music.dispose();
        if (ambience != null) ambience.dispose();
    }

    private static final class Art {
        final Texture texture;
        final int width, height, anchorX, anchorY;
        final JsonValue cells, animations;

        Art(JsonValue asset, boolean loadTexture) {
            texture = loadTexture ? new Texture(Gdx.files.internal(asset.getString("path"))) : null;
            if (texture != null) texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            JsonValue grid = asset.get("grid");
            width = grid == null ? asset.getInt("width") : grid.getInt("cellWidth");
            height = grid == null ? asset.getInt("height") : grid.getInt("cellHeight");
            JsonValue anchor = asset.get("anchorPx");
            anchorX = anchor == null ? width / 2 : anchor.getInt(0);
            anchorY = anchor == null ? height : anchor.getInt(1);
            cells = asset.get("cells");
            animations = asset.get("animations");
        }

        void draw(SpriteBatch batch, int viewHeight, float x, float y, JsonValue cell, boolean flip) {
            int u = cell == null ? 0 : cell.getInt(0) * width;
            int v = cell == null ? 0 : cell.getInt(1) * height;
            int left = Math.round(x) - (flip ? width - anchorX : anchorX);
            int bottom = viewHeight - Math.round(y) + anchorY - height;
            batch.draw(texture, left, bottom, width, height, u, v, width, height, flip, false);
        }
    }
}
