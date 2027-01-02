package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.application.BountyRun;
import gearsmith.game.application.CampaignPanels;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.application.PlatformRpg;
import gearsmith.game.application.PlatformTutorial;
import gearsmith.game.application.PlatformTutorial.Lesson;
import gearsmith.game.assets.R521Assets;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.config.R5GameplayData;
import gearsmith.game.platformer.PlatformCamera;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.AttackPress;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformHazard;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.save.LegacyCampaignMigration;
import gearsmith.game.save.PlatformSave;
import gearsmith.game.presentation.CombatEffects;
import gearsmith.game.presentation.DamageNumbers;
import gearsmith.game.presentation.DashEffects;
import gearsmith.game.presentation.ForgeLighting;
import gearsmith.game.presentation.IdleBreathing;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.presentation.SurfaceEffects;
import gearsmith.game.presentation.UiFonts;
import gearsmith.game.scene.PlatformerBindings.Action;

/** Cảnh kiểm tra riêng trước khi chuyển sơ đồ của chiến dịch. */
public final class PlatformerView implements Disposable {
    private static final int WIDTH = 960, HEIGHT = 540;
    private static final float STEP = PlatformMotion.STEP;
    private static final float HERO_HEIGHT = 116f;
    private static final float NPC_HEIGHT = 108f;
    private static final float INTERACTION_REACH = 56;
    private static final float PARRY_POSE_SECONDS = 0.18f;
    private static final float RUNE_EFFECT_SECONDS = 0.28f;
    private static final String[] HEROES = {"smith", "runebound", "rogue", "gadgeteer"};
    private static final String[] NAMES = {"Smith", "Runebound Warrior", "Rogue Gunner", "Gadgeteer"};
    private static final String[] FAMILIES = {"native", "bow", "magic"};
    private static final String[] WEAPONS = {"Vũ khí lớp", "Cung", "Trượng"};
    private static final String[] ENEMIES = {"rat", "clockwork_guard", "root_scuttler", "cinder_driller",
        "archive_warden", "jailer", "grove_sentinel", "furnace_overseer", "final_forge_guardian"};
    private static final String[] BOSS_NAMES = {"Quản ngục", "Vệ binh Rừng Tro", "Giám quản Lò Nung", "Hộ vệ Lò Rèn Cuối"};
    private static final Color HUD_GOLD = Color.valueOf("ffe0b2");
    private static final Color HUD_HEALTH = Color.valueOf("bc4742");
    private static final Color HUD_STAMINA = Color.valueOf("4a9b67");
    private static final Color HUD_XP = Color.valueOf("6d539d");
    private static final Color HUD_DARK = Color.valueOf("121016c7");
    private static final Color HUD_WARM = Color.valueOf("dca165");
    private final R521Assets art;
    private final CombatEffects effects;
    private final DamageNumbers damageNumbers = new DamageNumbers();
    private final DashEffects dashEffects = new DashEffects();
    private final IdleBreathing idleBreathing = new IdleBreathing();
    private boolean warnedIdleBinding;
    private final SurfaceEffects surfaceEffects = new SurfaceEffects();
    private final ForgeLighting lighting;
    private final R5Assets baseArt;
    private final R5Audio audio;
    private final ShapeRenderer debug = new ShapeRenderer();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final PlatformCamera camera = new PlatformCamera(WIDTH, HEIGHT);
    private final PlatformerBindings controls;
    private final JsonValue layout;
    private final PlatformSceneData scenes;
    private final PlatformSceneData.Gate[] gates;
    private final JsonValue baseData;
    private final JsonValue enemyBodies;
    private final JsonValue actions;
    private final PlatformWorld world;
    private final PlatformWorld.Surface[] surfaces;
    private final PlatformWorld.Surface[] obstacles;
    private final PlatformWorld.Ladder[] ladders;
    private final Texture background;
    private final JsonValue backgroundLight;
    private final BitmapFont font, heading;
    private final GlyphLayout hudText = new GlyphLayout();
    private final Texture pixel;
    private final boolean developer, qaShortcuts;
    private final boolean camp;
    private final R5Assets.Frame hudPanel, hudMeter, portraitFrame;
    private final R5Assets.Frame ambienceArt;
    private final float[][] enemyFeet;
    private final float[] enemyX, enemyMotionTime;
    private final float[] hitTime;
    private final PlatformSceneData.Arrival spawn, bountyLauncher;
    private final BountyRun bounty;
    private final String scene, sceneTitle, terrain;
    private final Exploration.Prop[] props;
    private final PlatformHazard[] hazards;
    private PlatformMotion motion;
    private DodgeAction dodge;
    private PlatformCombat combatInputs;
    private DungeonEncounter encounter;
    private LevelProgression progression;
    private PlatformSession session;
    private R5SceneArt baseScene;
    private String weaponSchool;
    private int hero, family, enemyType, hitstopTicks, testLevel = 1, pendingSkill = -1, lastFacing;
    private float accumulator, poseTime, defeatTime;
    private float parryPoseRemaining;
    private int parryFacing;
    private String runeVisual;
    private float runeVisualTime, runeX, runeY;
    private int runeFacing;
    private boolean reduceShake, reduceFlash, showHelp, showEffects = true;
    private float shakeLevel = 1, hudScale = 1;
    private boolean controlHints = true;
    private boolean developerMenu, developerToggleConsumed, telemetry;
    private PlatformSceneData.Arrival roomRequested;
    private String serviceRequested;
    private int developerSelection;
    private final com.badlogic.gdx.math.Matrix4 hudTransform = new com.badlogic.gdx.math.Matrix4();
    private final com.badlogic.gdx.math.Matrix4 normalTransform = new com.badlogic.gdx.math.Matrix4();
    private float shakeTime, shakeStrength, visualTime;
    private float lightX, lightY;
    private boolean showCollision, jumpPending, dropPending, dashPending, primaryPending, secondaryPending, reloadPending, runePending;
    private String pose;
    private JsonValue drawnHeroBinding;
    private int drawnHeroFrame, drawnHeroFacing;
    private final float[] debugPoint = new float[2];
    private static final String[] DEBUG_SOCKETS = {"grip", "release", "muzzle", "trailStart", "trailEnd", "ground"};

    public PlatformerView(UiFonts fonts, Texture pixel, Resources resources, PlatformSceneData.Arrival arrival,
                          PlatformerView previous, PlatformSave save, PlatformerBindings controls,
                          boolean developer, boolean qaShortcuts, BountyRun bounty) {
        this.controls = controls;
        font = fonts.body();
        heading = fonts.heading();
        this.pixel = pixel;
        this.developer = developer;
        this.qaShortcuts = qaShortcuts;
        this.bounty = bounty;
        bountyLauncher = bounty == null ? null : previous.spawn;
        art = resources.art;
        baseArt = resources.baseArt;
        lighting = resources.lighting;
        audio = resources.audio;
        scenes = resources.scenes;
        effects = new CombatEffects(art);
        hudPanel = baseArt.cell("ui.panel", "cell_0");
        hudMeter = baseArt.cell("ui.meter", "cell_0");
        portraitFrame = baseArt.cell("ui.portrait_frame", "cell_0");
        baseData = resources.baseData;
        enemyBodies = resources.enemyBodies;
        actions = baseData.require("actions");
        scene = arrival.scene;
        layout = scenes.layout(scene);
        sceneTitle = bounty == null ? layout.getString("nameVi") : "Hợp đồng săn quái";
        gates = bounty == null ? scenes.gates(scene) : new PlatformSceneData.Gate[0];
        camp = "camp".equals(scene);
        terrain = layout.getString("terrainSet");
        boolean separateBackdrop = camp || layout.getBoolean("separateBackdrop", false);
        background = separateBackdrop ? baseArt.picture("backgrounds", layout.getString("baseBackground"))
            : art.background(layout.getString("background"));
        String framePath = separateBackdrop ? "r5/" + baseArt.manifest().require("backgrounds").getString(layout.getString("baseBackground")) : "";
        backgroundLight = art.backgroundLight(framePath, background);
        JsonValue atmosphere = baseArt.manifest().require("scenes").require(scene).require("layerPlan").require("atmosphere");
        ambienceArt = baseArt.cell(atmosphere.getString("assetId"), atmosphere.getString("cell"));
        float[] extent = layout.require("worldSize").asFloatArray();
        spawn = arrival;
        JsonValue platforms = layout.require("platforms");
        surfaces = new PlatformWorld.Surface[platforms.size];
        int index = 0;
        for (JsonValue platform : platforms) {
            float[] rect = platform.require("rect").asFloatArray();
            boolean oneWay = "oneWay".equals(platform.getString("collision"));
            surfaces[index++] = new PlatformWorld.Surface(rect[0], platform.getFloat("surfaceY"), rect[2],
                rect[3], oneWay, surfaceMaterial(platform.getString("material", oneWay ? "metal" : "stone")));
        }
        props = bounty == null ? readProps(scene) : new Exploration.Prop[0];
        hazards = bounty == null ? readHazards(layout.get("hazards")) : new PlatformHazard[0];
        int obstacleCount = 0;
        for (Exploration.Prop prop : props) if ("dungeon.container".equals(prop.asset)) obstacleCount++;
        obstacles = new PlatformWorld.Surface[obstacleCount];
        index = 0;
        for (Exploration.Prop prop : props) {
            if (!"dungeon.container".equals(prop.asset)) continue;
            float width = "barrel_1".equals(prop.id) ? 22 : 27;
            obstacles[index++] = new PlatformWorld.Surface(prop.x - width / 2, prop.y - 27, width, 27, false);
        }
        JsonValue ladderData = layout.require("ladders");
        ladders = new PlatformWorld.Ladder[ladderData.size];
        index = 0;
        for (JsonValue ladder : ladderData) {
            ladders[index++] = new PlatformWorld.Ladder(ladder.getFloat("x"), ladder.getFloat("width"),
                ladder.getFloat("topY"), ladder.getFloat("bottomY"));
        }
        PlatformWorld.Surface[] collision = new PlatformWorld.Surface[surfaces.length + obstacles.length];
        System.arraycopy(surfaces, 0, collision, 0, surfaces.length);
        System.arraycopy(obstacles, 0, collision, surfaces.length, obstacles.length);
        world = new PlatformWorld(extent[0], extent[1], collision, ladders);
        JsonValue spawns = layout.require("enemySpawns");
        enemyFeet = new float[spawns.size][];
        int enemyCapacity = bounty == null ? spawns.size : bounty.maxWaveSize();
        enemyX = new float[enemyCapacity];
        enemyMotionTime = new float[enemyCapacity];
        hitTime = new float[enemyCapacity];
        index = 0;
        for (JsonValue enemy : spawns) enemyFeet[index++] = enemy.require("foot").asFloatArray();
        if (previous == null) {
            if (save != null) {
                hero = heroIndex(save.hero);
                family = indexOf(FAMILIES, save.family);
            }
            reset(save);
        } else {
            hero = previous.hero;
            family = previous.family;
            enemyType = previous.enemyType;
            testLevel = previous.testLevel;
            weaponSchool = previous.weaponSchool;
            reduceShake = previous.reduceShake;
            reduceFlash = previous.reduceFlash;
            showEffects = previous.showEffects;
            shakeLevel = previous.shakeLevel;
            hudScale = previous.hudScale;
            controlHints = previous.controlHints;
            session = previous.session.enterRoom(world, scene, spawn.x, spawn.y, camp,
                () -> bounty == null ? spawnEnemies(previous.encounter) : spawnBountyWave(previous.encounter, spawn.x), bounty);
            bindSession();
            resetPresentation();
        }
    }

    private static PlatformWorld.Material surfaceMaterial(String name) {
        for (PlatformWorld.Material material : PlatformWorld.Material.values()) {
            if (material.name().equalsIgnoreCase(name)) return material;
        }
        throw new IllegalArgumentException("Unknown surface material: " + name);
    }

    private Exploration.Prop[] readProps(String scene) {
        JsonValue room = scenes.canonical(scene), positions = layout.require("props");
        JsonValue afterClear = layout.get("afterClear");
        Exploration.Prop[] result = new Exploration.Prop[positions.size + (afterClear == null ? 0 : afterClear.size)];
        placeProps(result, 0, positions, room.require("props"), false);
        if (afterClear != null) placeProps(result, positions.size, afterClear, room.require("afterClear"), true);
        return result;
    }

    private static void placeProps(Exploration.Prop[] result, int index, JsonValue placements, JsonValue definitions, boolean afterClear) {
        for (JsonValue position : placements) {
            JsonValue prop = definitions.get(position.getInt("canonicalIndex"));
            JsonValue foot = position.require("foot"), requirements = prop.get("requires");
            result[index++] = new Exploration.Prop(prop.getString("id"), prop.getString("asset"), prop.getString("cell", null),
                prop.getString("interaction", null), foot.getFloat(0), foot.getFloat(1), null, afterClear || prop.getBoolean("afterClear", false),
                prop.getString("setsFlag", null), requirements == null ? new String[0] : requirements.asStringArray());
        }
    }

    private PlatformHazard[] readHazards(JsonValue definitions) {
        if (definitions == null) return new PlatformHazard[0];
        PlatformHazard[] result = new PlatformHazard[definitions.size];
        int index = 0;
        for (JsonValue definition : definitions) {
            String id = definition.getString("prop");
            Exploration.Prop anchor = null;
            for (Exploration.Prop prop : props) if (id.equals(prop.id)) anchor = prop;
            if (anchor == null) throw new IllegalArgumentException("Bẫy thiếu vị trí " + scene + "/" + id);
            result[index++] = new PlatformHazard(id, anchor.x, anchor.y, definition.getFloat("halfWidth"), definition.getFloat("height"),
                definition.getFloat("period"), definition.getFloat("warning"), definition.getFloat("active"), definition.getInt("damage"),
                definition.getBoolean("thermal", false), definition.getString("disabledBy", null));
        }
        return result;
    }

    public void reset() {
        reset(null);
    }

    public String pendingCinematic() {
        if (bounty != null || encounter.health() == 0) return null;
        for (JsonValue sequence : baseArt.manifest().require("cinematics")) {
            if (!scene.equals(sequence.getString("scene", null)) || session.hasFlag(sequence.getString("setsFlag"))) continue;
            switch (sequence.getString("trigger")) {
                case "flag_set":
                    if (session.hasFlag(sequence.getString("triggerFlag"))) return sequence.name;
                    break;
                case "story_event":
                    if (storyEventReady(sequence.getString("storyEventId"), sequence.getString("setsFlag"))) return sequence.name;
                    break;
                case "boss_intro":
                    if (!encounter.cleared() && flagsReady(sequence.require("requires"))) return sequence.name;
                    break;
                default: break;
            }
        }
        return null;
    }

    private boolean storyEventReady(String id, String resultFlag) {
        JsonValue events = scenes.canonical(scene).get("storyEvents");
        if (events == null) return false;
        for (JsonValue event : events) {
            if (!id.equals(event.getString("id")) || !resultFlag.equals(event.getString("setsFlag"))) continue;
            return flagsReady(event.require("requires"));
        }
        return false;
    }

    private boolean flagsReady(JsonValue flags) {
        for (JsonValue requirement : flags) if (!session.hasFlag(requirement.asString())) return false;
        return true;
    }

    public void finishCinematic(String flag) { session.rememberFlag(flag); }

    private void reset(PlatformSave save) {
        JsonValue heroData = baseArt.manifest().require("heroes").get(hero);
        JsonValue stats = heroData.require("stats");
        String nativeSchool = heroData.require("weapon").getString("weaponSchool");
        weaponSchool = family == 0 ? nativeSchool : FAMILIES[family];
        encounter = R5GameplayData.readCombat(baseData, enemyFeet, heroData, nativeSchool);
        encounter.activateEnemies(spawnEnemies(encounter));
        if (family != 0) {
            JsonValue profile = baseArt.manifest().require("campaign").require("sharedProfiles").require("shared." + weaponSchool);
            R5GameplayData.configureSharedWeapon(encounter, profile, stats);
        }
        float speedScale = 1 + stats.getFloat("moveSpeedPct", 0) / 100;
        JsonValue stamina = actions.require("stamina"), rule = actions.require("dodge");
        dodge = new DodgeAction(stats.getFloat("maxStamina"), stamina.getFloat("regenPerSec"),
            stamina.getFloat("regenDelayMs") / 1000, rule.getFloat("staminaCost"), PlatformMotion.DASH_SECONDS,
            actions.getFloat("explorationDodgeCooldownSeconds"), rule.getFloat("startsAtMs") / 1000,
            rule.getFloat("invulnerabilityMs") / 1000);
        PlatformMotion.DashProfile profile = motion == null ? PlatformMotion.DEFAULT_DASH_PROFILE : motion.dashProfile();
        motion = new PlatformMotion(world, dodge, spawn.x, spawn.y, profile);
        JsonValue abilities = heroData.require("abilities");
        ClassSkill[] skills = new ClassSkill[abilities.size];
        int skillIndex = 0;
        for (JsonValue skill : abilities) skills[skillIndex++] = new ClassSkill(skill);
        float baseEmber = stats.getFloat("maxEmber");
        combatInputs = new PlatformCombat(world, motion, encounter, dodge, skills, baseEmber);
        progression = R5GameplayData.readProgression(baseData.require("progression").require("levels"));
        session = new PlatformSession(motion, dodge, encounter, combatInputs, progression,
            R5GameplayData.readRewards(baseArt.manifest().require("campaign").require("enemyXp")), weaponSchool,
            speedScale, baseEmber, scene, camp);
        JsonValue campaign = baseArt.manifest().require("campaign");
        session.useCampaign(campaign);
        session.useRpg(new PlatformRpg(campaign, heroData, FAMILIES[family]));
        if (save != null) session.restore(save, world);
        else if (!camp && developer) session.acceptQuest();
        bindSession();
        resetPresentation();
    }

    private DungeonEncounter.Rat[] spawnEnemies(DungeonEncounter activeCombat) {
        if (enemyType == 0 || camp) {
            JsonValue definitions = baseArt.manifest().require("campaign").require("enemies");
            JsonValue canonical = scenes.canonical(scene).require("enemySpawns");
            DungeonEncounter.Rat[] result = new DungeonEncounter.Rat[enemyFeet.length];
            int index = 0;
            for (JsonValue entry : layout.require("enemySpawns")) {
                JsonValue source = canonical.get(entry.getInt("canonicalIndex"));
                String id = source.getString("asset");
                DungeonEncounter.Rat enemy = R5GameplayData.readEnemy(definitions.require(id),
                    enemyFeet[index][0], enemyFeet[index][1], activeCombat);
                enemy.setBodyHeight(enemyBodies.getFloat(id));
                enemy.spawnId = R5GameplayData.spawnId(scene, source);
                result[index++] = enemy;
            }
            return result;
        }
        String asset = "enemy." + ENEMIES[enemyType];
        JsonValue definition = baseArt.manifest().require("campaign").require("enemies").require(asset);
        DungeonEncounter.Rat preview = R5GameplayData.readEnemy(definition, enemyFeet[0][0], enemyFeet[0][1], activeCombat);
        preview.setBodyHeight(enemyBodies.getFloat(asset));
        preview.spawnId = "preview/" + scene + "/" + asset;
        return new DungeonEncounter.Rat[] {preview};
    }

    private DungeonEncounter.Rat[] spawnBountyWave(DungeonEncounter activeCombat, float playerX) {
        JsonValue definitions = baseArt.manifest().require("campaign").require("enemies");
        int count = 0;
        for (JsonValue group : bounty.enemies()) count += group.getInt("count");
        DungeonEncounter.Rat[] result = new DungeonEncounter.Rat[count];
        int index = 0;
        boolean playerOnLeft = playerX < world.width / 2;
        for (JsonValue group : bounty.enemies()) {
            String asset = group.getString("enemyAssetId");
            for (int i = 0; i < group.getInt("count"); i++) {
                float offset = 0.54f + 0.26f * (index + 1) / (count + 1);
                float x = world.width * (playerOnLeft ? offset : 1 - offset);
                if (!world.groundEnemyStep(spawn.x, spawn.y, x, spawn.y)) {
                    throw new IllegalArgumentException("Không có sàn an toàn cho hợp đồng tại " + scene);
                }
                DungeonEncounter.Rat enemy = R5GameplayData.readEnemy(definitions.require(asset), x, spawn.y, activeCombat);
                enemy.setBodyHeight(enemyBodies.getFloat(asset));
                result[index++] = enemy;
            }
        }
        return result;
    }

    public BountyRun startBounty(String definition, String variant) { return session.startBounty(definition, variant); }

    public String advanceBounty() {
        if (bounty == null) return null;
        return session.advanceBounty(() -> {
            DungeonEncounter.Rat[] enemies = spawnBountyWave(encounter, motion.x());
            for (int i = 0; i < enemies.length; i++) {
                enemyX[i] = enemies[i].x;
                enemyMotionTime[i] = hitTime[i] = 1;
            }
            return enemies;
        });
    }

    public PlatformSceneData.Arrival bountyLauncher() { return bountyLauncher; }

    private void bindSession() {
        motion = session.motion();
        dodge = session.dodge();
        encounter = session.encounter();
        progression = session.progression();
        combatInputs = session.combat();
        for (PlatformHazard hazard : hazards) hazard.reset();
        session.useHazards(hazards);
        encounter.useProjectileOrigin(this::weaponOrigin);
        syncWeaponPresentation();
    }

    private boolean weaponOrigin(float x, float y, int facing, float[] worldPoint) {
        if (family == 0 && !"firearm".equals(weaponSchool)) return false;
        String action = encounter.heavySwing() ? "heavy_release" : "attack";
        JsonValue binding = art.heroBinding(HEROES[hero], FAMILIES[family], combatPose(action));
        float time = encounter.hammerElapsed(), duration = encounter.swingDuration();
        if (contactTimed(action, binding)) {
            time = art.attackTime(binding, true, 0);
            duration = 1;
        }
        String socket = "firearm".equals(weaponSchool) ? "muzzle" : "release";
        if (!art.socketOffset(binding, socket, time, duration, HERO_HEIGHT, facing, worldPoint)) return false;
        worldPoint[0] = x + worldPoint[0];
        worldPoint[1] = y - worldPoint[1];
        return true;
    }

    private void resetPresentation() {
        if (baseScene != null) baseScene.dispose();
        baseScene = new R5SceneArt(baseArt, (int) world.height, heroId(), HERO_HEIGHT);
        camera.reset(world, spawn.x, spawn.y);
        accumulator = poseTime = defeatTime = parryPoseRemaining = runeVisualTime = 0;
        hitstopTicks = 0;
        shakeTime = 1;
        effects.clear();
        damageNumbers.clear();
        dashEffects.clear();
        idleBreathing.restart();
        surfaceEffects.clear();
        jumpPending = dropPending = dashPending = false;
        primaryPending = secondaryPending = reloadPending = runePending = false;
        pendingSkill = -1;
        controls.suspendGameplay();
        pose = "idle";
        lastFacing = motion.facing();
        for (int i = 0; i < hitTime.length; i++) {
            enemyX[i] = i < encounter.rats().length ? encounter.rats()[i].x : 0;
            enemyMotionTime[i] = hitTime[i] = 1;
        }
    }

    public void selectHero(String id) {
        int selected = heroIndex(id);
        if (hero == selected) return;
        hero = selected;
        reset();
    }

    private static int heroIndex(String id) {
        if (id.startsWith("hero.")) return indexOf(HEROES, id.substring("hero.".length()));
        throw new IllegalArgumentException("Lớp phòng thử không hợp lệ: " + id);
    }

    private static int indexOf(String[] ids, String id) {
        for (int i = 0; i < ids.length; i++) if (id.equals(ids[i])) return i;
        throw new IllegalArgumentException("ID phòng thử không hợp lệ: " + id);
    }

    public PlatformSave snapshot() {
        PlatformSceneData.Arrival checkpoint = bounty == null ? spawn : bountyLauncher;
        return session.snapshot(checkpoint.scene, checkpoint.spawnId, heroId(), session.rpg().family());
    }

    public boolean canSave() { return !qaShortcuts && enemyType == 0 && testLevel == 1; }

    public boolean canOpenJournal() { return encounter.health() > 0 && !controlsOpen() && !developerMenu; }
    public CampaignPanels.Journal journal() { return session; }
    public boolean canOpenInventory() { return canOpenJournal() && !encounter.charging(); }
    public PlatformRpg rpg() { return session.rpg(); }
    public JsonValue committedEnding() { return session.committedEnding(); }
    public boolean canChooseEnding(JsonValue choice) { return session.canChooseEnding(choice); }
    public boolean chooseEnding(String id, java.util.function.BooleanSupplier persist) { return session.chooseEnding(id, persist); }

    public JsonValue readyCompanion(String interaction) {
        if (interaction == null) return null;
        Exploration.Prop prop = nearbyOpeningProp();
        return prop == null ? null : session.readyCompanion(prop.id, interaction, heroId());
    }

    public boolean completeCompanion(JsonValue quest, JsonValue choice, java.util.function.BooleanSupplier persist) {
        Exploration.Prop prop = nearbyOpeningProp();
        if (prop == null) return false;
        PlatformSave before = snapshot();
        if (!session.completeCompanion(prop.id, prop.interaction, heroId(), quest, choice)) return false;
        if (persist.getAsBoolean()) return true;
        session.restore(before, world);
        return false;
    }

    public void syncWeaponPresentation() {
        String currentSchool = session.rpg().school();
        if (currentSchool.equals(weaponSchool)) return;
        family = indexOf(FAMILIES, session.rpg().family());
        weaponSchool = currentSchool;
    }

    public void play(String cue) { audio.play(cue); }

    public String takeServiceRequest() {
        String pending = serviceRequested;
        serviceRequested = null;
        return pending;
    }
    public void replayTutorial() { session.tutorial().restart(); }

    public boolean canRespawn() { return encounter.health() == 0 && defeatTime >= 0.64f; }

    public PlatformSceneData.Arrival retryCheckpoint() {
        PlatformSceneData.Arrival retry = scenes.retryBefore(spawn);
        return retry != null && session.clearedRoom(retry.scene) ? retry : null;
    }

    public void recoverAfterDefeat() {
        session.recoverAfterDefeat();
        resetPresentation();
    }

    public String heroId() { return "hero." + HEROES[hero]; }
    public boolean usesSpawn(PlatformSceneData.Arrival arrival) {
        return scene.equals(arrival.scene) && spawn.spawnId.equals(arrival.spawnId);
    }

    public void resize(int width, int height) { viewport.update(width, height, true); }
    public boolean controlsOpen() { return controls.open(); }
    public boolean developerMenuOpen() { return developerMenu; }

    public PlatformSceneData.Arrival takeRoomRequest() {
        PlatformSceneData.Arrival pending = roomRequested;
        roomRequested = null;
        return pending;
    }

    public PlatformSceneData.Arrival debugRoomRequest() {
        return gates.length == 0 ? null : scenes.start(gates[0].arrival.scene);
    }

    public void openDeveloperMenu() {
        if (!developer) return;
        developerMenu = true;
        developerToggleConsumed = true;
        controls.suspendGameplay();
        clearPendingInput();
    }

    public void applySettings(GameSettings settings) {
        lighting.setMode(settings.lighting());
        showEffects = settings.effects();
        reduceFlash = settings.reducedFlash();
        shakeLevel = settings.shake();
        hudScale = settings.hudScale();
        controlHints = settings.hints();
        if (!showEffects) {
            effects.clear();
            dashEffects.clear();
            surfaceEffects.clear();
        }
    }

    public void clearPendingInput() {
        jumpPending = dropPending = dashPending = primaryPending = secondaryPending = reloadPending = runePending = false;
        pendingSkill = -1;
        combatInputs.clearInput();
    }

    public void render(SpriteBatch batch, float dt) {
        boolean configuring = updateDeveloper() || controls.update();
        if (qaShortcuts && !configuring) updateQaShortcuts();
        audio.update(dt);
        if (!configuring) advance(dt);
        float fraction = hitstopTicks > 0 ? 1 : accumulator / STEP;
        viewport.apply();
        float cameraX = camera.renderX(fraction), cameraY = camera.renderY(fraction);
        float shake = reduceShake || !showEffects ? 0 : Math.max(0, 1 - shakeTime / 0.09f) * shakeStrength * shakeLevel;
        float shakeX = (float) Math.sin(shakeTime * 191) * shake;
        float shakeY = (float) Math.cos(shakeTime * 157) * shake * 0.52f;
        viewport.getCamera().position.set(
            Math.max(WIDTH / 2f, Math.min(world.width - WIDTH / 2f, cameraX + shakeX)),
            world.height - Math.max(HEIGHT / 2f, Math.min(world.height - HEIGHT / 2f, cameraY + shakeY)), 0);
        viewport.getCamera().update();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        drawWorld(batch, cameraX, cameraY, fraction);
        batch.end();
        if (showCollision) drawCollision(fraction);
        viewport.getCamera().position.set(WIDTH / 2f, HEIGHT / 2f, 0);
        viewport.getCamera().update();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (hudScale != 1) {
            normalTransform.set(batch.getTransformMatrix());
            hudTransform.set(normalTransform).translate(WIDTH * 0.5f, HEIGHT * 0.5f, 0).scale(hudScale, hudScale, 1)
                .translate(-WIDTH * 0.5f, -HEIGHT * 0.5f, 0);
            batch.setTransformMatrix(hudTransform);
        }
        drawHud(batch);
        if (hudScale != 1) batch.setTransformMatrix(normalTransform);
        if ((showCollision || telemetry) && drawnHeroBinding != null) {
            font.draw(batch, drawnHeroBinding.getString("clip") + "  #" + drawnHeroFrame, 22, 110);
        }
        if (developerMenu) drawDeveloper(batch);
        batch.end();
    }

    private void updateQaShortcuts() {
        boolean shortcut = Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.ALT_RIGHT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) showHelp = !showHelp;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            if (shortcut) {
                showEffects = !showEffects;
                effects.clear();
                dashEffects.clear();
                surfaceEffects.clear();
            } else {
                ForgeLighting.Mode mode = lighting.mode();
                lighting.setMode(mode == ForgeLighting.Mode.LITE ? ForgeLighting.Mode.LIT
                    : mode == ForgeLighting.Mode.LIT ? ForgeLighting.Mode.OFF : ForgeLighting.Mode.LITE);
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F4)) showCollision = !showCollision;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            hero = (hero + 1) % HEROES.length;
            reset();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F6)) {
            family = (family + 1) % FAMILIES.length;
            reset();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F7)) reset();
        if (Gdx.input.isKeyJustPressed(Input.Keys.F8)) {
            if (shortcut) {
                motion.setDashProfile(motion.dashProfile() == PlatformMotion.DashProfile.LINEAR_DECELERATION
                    ? PlatformMotion.DashProfile.FRONT_LOADED : PlatformMotion.DashProfile.LINEAR_DECELERATION);
            } else reduceShake = !reduceShake;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F9)) reduceFlash = !reduceFlash;
        if (!camp && Gdx.input.isKeyJustPressed(Input.Keys.F10)) {
            enemyType = (enemyType + 1) % ENEMIES.length;
            reset();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.L)) cycleTestLevel();
    }

    private boolean updateDeveloper() {
        if (!developer || qaShortcuts) return false;
        if (developerToggleConsumed) {
            developerToggleConsumed = false;
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F8)) {
            if (developerMenu) developerMenu = false;
            else openDeveloperMenu();
            developerToggleConsumed = false;
            return true;
        }
        if (!developerMenu) return false;
        if (controls.pressed(Action.PAUSE)) {
            developerMenu = false;
            controls.suspendGameplay();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            developerSelection = (developerSelection + 11) % 12;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            developerSelection = (developerSelection + 1) % 12;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            switch (developerSelection) {
                case 0: hero = (hero + 1) % HEROES.length; reset(); break;
                case 1: family = (family + 1) % FAMILIES.length; reset(); break;
                case 2: roomRequested = debugRoomRequest(); developerMenu = false; break;
                case 3: if (!camp) { enemyType = (enemyType + 1) % ENEMIES.length; reset(); } break;
                case 4: cycleTestLevel(); break;
                case 5:
                    encounter.restorePools(encounter.maxHealth(), encounter.magazineCapacity());
                    dodge.restoreStamina(dodge.maxStamina(), progression.current().staminaBonus);
                    combatInputs.skills().restoreEmber(combatInputs.skills().maximum());
                    break;
                case 6: reset(); break;
                case 7: showCollision = !showCollision; break;
                case 8: telemetry = !telemetry; break;
                case 9:
                    ForgeLighting.Mode[] modes = ForgeLighting.Mode.values();
                    lighting.setMode(modes[(lighting.mode().ordinal() + 1) % modes.length]);
                    break;
                case 10:
                    showEffects = !showEffects;
                    effects.clear(); dashEffects.clear(); surfaceEffects.clear();
                    break;
                default:
                    motion.setDashProfile(motion.dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED
                        ? PlatformMotion.DashProfile.LINEAR_DECELERATION : PlatformMotion.DashProfile.FRONT_LOADED);
            }
        }
        return true;
    }

    private void cycleTestLevel() { testLevel = testLevel == 1 ? 3 : testLevel == 3 ? 7 : 1; }

    private void drawDeveloper(SpriteBatch batch) {
        hudPanel.panel(batch, 260, 77, 440, 389, 55, 11);
        UiFonts.size(font, 1);
        font.setColor(HUD_GOLD);
        font.draw(batch, "Developer Mode", 285, 439);
        String[] items = {"Lớp · " + NAMES[hero], "Vũ khí · " + WEAPONS[family], "Cảnh · " + scene,
            "Địch · " + (camp ? "Vào Hầm để chọn" : ENEMIES[enemyType]), "Cấp thử · " + testLevel,
            "Nạp HP, thể lực, Ember và đạn", "Đặt lại phòng", "Va chạm, pivot và socket · " + showCollision,
            "FPS và khung animation · " + telemetry, "Shader · " + lighting.mode(), "VFX · " + showEffects,
            "Dash · " + (motion.dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED ? "B" : "A")};
        UiFonts.size(font, 0.79f);
        for (int i = 0; i < items.length; i++) {
            font.setColor(i == developerSelection ? HUD_GOLD : Color.WHITE);
            font.draw(batch, (i == developerSelection ? "> " : "  ") + items[i], 287, 407 - i * 24);
        }
        font.setColor(Color.WHITE);
        font.draw(batch, "↑/↓ Chọn · Enter Thực hiện · F8 Đóng", 285, 107);
        UiFonts.size(font, 1);
    }

    private void advance(float dt) {
        visualTime += dt;
        if (encounter.health() > 0 && controls.pressed(Action.TUTORIAL)) session.tutorial().skip();
        if (controls.pressed(Action.QUICK_ONE)) rpg().requestConsumable("health_potion");
        if (controls.pressed(Action.QUICK_TWO)) rpg().requestConsumable("energy_potion");
        if (controls.pressed(Action.INTERACT) && !encounter.actionLocked() && !dodge.active()) {
            if (canRetreatBounty()) {
                roomRequested = bountyLauncher;
                clearPendingInput();
                return;
            }
            Exploration.Prop prop = nearbyOpeningProp();
            if (prop != null) {
                switch (prop.interaction) {
                    case "talk_blacksmith": session.acceptQuest(); break;
                    case "collect_journal": session.collectJournal(); break;
                    case "rest": session.restAtCamp(); break;
                    case "choose_ember_fate": serviceRequested = prop.interaction; break;
                    default:
                        if (rpg().visitService(prop.interaction) || campService(prop.interaction)) serviceRequested = prop.interaction;
                        else session.collectStoryProp(prop.id, prop.interaction, prop.flag);
                        break;
                }
                clearPendingInput();
                return;
            }
            PlatformSceneData.Gate gate = nearbyGate();
            if (gate != null && session.meetsGateRequirement(gate.arrival.scene, gate.requirement)) {
                roomRequested = gate.arrival;
                clearPendingInput();
                return;
            }
        }
        int horizontal = controls.axis(Action.LEFT, Action.RIGHT);
        int climb = controls.axis(Action.UP, Action.DOWN);
        boolean jumpHeld = controls.held(Action.JUMP);
        if (controls.pressed(Action.JUMP)) {
            if (climb > 0) dropPending = true;
            else jumpPending = true;
        }
        dashPending |= controls.pressed(Action.DASH);
        AttackPress attack = controls.attack(dt);
        primaryPending |= attack.tap();
        secondaryPending |= attack.chargeStart();
        reloadPending |= controls.pressed(Action.RELOAD);
        runePending |= controls.pressed(Action.RUNE);
        if (controls.pressed(Action.SKILL_ONE)) pendingSkill = 0;
        if (controls.pressed(Action.SKILL_TWO)) pendingSkill = 1;
        boolean secondaryHeld = attack.chargeHeld();
        boolean guard = controls.held(Action.GUARD);
        accumulator += dt;
        while (accumulator >= STEP) {
            if (hitstopTicks > 0) hitstopTicks--;
            else tick(horizontal, climb, jumpHeld, secondaryHeld, guard);
            shakeTime += STEP;
            accumulator -= STEP;
        }
    }

    private PlatformSceneData.Gate nearbyGate() {
        if (!motion.grounded() || encounter.health() == 0) return null;
        for (PlatformSceneData.Gate gate : gates) {
            if (gate.inRange(motion.x(), motion.y())) return gate;
        }
        return null;
    }

    private Exploration.Prop nearbyOpeningProp() {
        if (!motion.grounded() || encounter.health() == 0) return null;
        Exploration.Prop nearest = null;
        float reach = INTERACTION_REACH;
        for (Exploration.Prop prop : props) {
            if (prop.interaction == null || !propReady(prop)) continue;
            boolean available = camp ? "talk_blacksmith".equals(prop.interaction) && !session.questStarted()
                || "rest".equals(prop.interaction) && session.canRestAtCamp()
                || campService(prop.interaction)
                : "collect_journal".equals(prop.interaction) && !session.journalCollected();
            available |= !camp && session.canCollect(prop.id, prop.interaction, prop.flag);
            if ("choose_ember_fate".equals(prop.interaction)) available = session.canOpenEnding();
            if ("collect_journal".equals(prop.interaction) && session.journalCollected()) continue;
            float distance = Math.abs(prop.x - motion.x());
            if (available && distance <= reach && Math.abs(prop.y - motion.y()) < 4) {
                nearest = prop;
                reach = distance;
            }
        }
        return nearest;
    }

    private boolean campService(String interaction) {
        switch (interaction) {
            case "open_forge": case "open_shop": case "talk_merchant": case "open_storage":
            case "open_quest_log": case "talk_guard": case "talk_archivist": return camp;
            default: return false;
        }
    }

    public boolean canTravel(JsonValue route) {
        return bounty == null && scene.equals(route.getString("from")) && encounter.health() > 0
            && session.meetsGateRequirement(route.getString("target"), route.getString("requires"));
    }

    private boolean propReady(Exploration.Prop prop) {
        if (prop.afterClear && !encounter.cleared()) return false;
        for (String flag : prop.requires) if (!session.hasFlag(flag)) return false;
        return true;
    }

    private void tick(int horizontal, int climb, boolean jumpHeld, boolean secondaryHeld, boolean guard) {
        session.move(horizontal, climb, jumpPending, jumpHeld, dropPending, dashPending, guard, pendingSkill, testLevel);
        boolean pauseClimbPose = climb == 0 || combatInputs.skills().casting() != null;
        jumpPending = dropPending = dashPending = false;
        pendingSkill = -1;
        camera.step(world, motion.x(), motion.y(), motion.velocityX());
        if (encounter.health() == 0) defeatTime += STEP;
        effects.advance(STEP);
        damageNumbers.advance(STEP);
        parryPoseRemaining = Math.max(0, parryPoseRemaining - STEP);
        runeVisualTime = Math.max(0, runeVisualTime - STEP);
        dashEffects.advance(STEP);
        surfaceEffects.advance(STEP);
        boolean dashStarted = motion.dodgeResult() == DodgeAction.Result.STARTED && encounter.health() > 0;
        if (dashStarted) {
            dashEffects.start(hero, motion.facing(), motion.airDash());
            float x = motion.renderX(0), y = motion.renderY(0);
            PlatformWorld.Surface floor = !showEffects || motion.airDash() ? null : world.support(x, y, PlatformMotion.RADIUS);
            if (floor != null) surfaceEffects.dash(floor.material, contactX(floor, x - motion.facing() * 12),
                world.height - floor.top, motion.facing(), hero);
            audio.play("combat.dodge");
        }
        if (showEffects && dodge.active() && dashEffects.ready(motion.x())) {
            String action = motion.airDash() ? "dash_air" : "dash_ground";
            JsonValue binding = art.heroBinding(HEROES[hero], FAMILIES[family], action);
            int frame = art.bindingFrame(binding, dodge.elapsed(), PlatformMotion.DASH_SECONDS);
            dashEffects.sample(binding, frame, motion.x(), world.height - motion.y(), motion.facing());
        }
        if (!camp) updateCombat(secondaryHeld, guard);
        else {
            session.resolveCombat(false, false, false, false, false);
            primaryPending = secondaryPending = reloadPending = runePending = false;
        }
        syncWeaponPresentation();
        String next = motionPose();
        if ("idle".equals(next)) {
            if (!next.equals(pose)) idleBreathing.restart();
            idleBreathing.advance(STEP, hero, nearbyEnemy(), dodge.staminaFraction());
        }
        float animationStep = motion.climbing() && pauseClimbPose ? 0 : STEP;
        float nextTime = next.equals(pose) ? poseTime + animationStep : 0;
        if (showEffects && motion.grounded() && !dodge.active() && !dashStarted) updateSurfaceEffects(next, nextTime);
        poseTime = nextTime;
        pose = next;
        lastFacing = motion.facing();
    }

    private void updateSurfaceEffects(String action, float time) {
        PlatformWorld.Surface floor = world.support(motion.x(), motion.y(), PlatformMotion.RADIUS);
        if (floor == null) return;
        float y = world.height - floor.top;
        int facing = motion.facing();
        if (motion.landed()) {
            surfaceEffects.land(floor.material, contactX(floor, motion.x()), y, facing, motion.landingSpeed());
            return;
        }
        if (!SurfaceEffects.leavesFootprintEffect(floor.material) || !action.equals(pose)
            || !("run".equals(action) || "walk".equals(action)) || encounter.actionLocked() || encounter.hurt()
            || encounter.guarding() || encounter.reloading() || encounter.health() == 0
            || combatInputs.skills().casting() != null) return;
        JsonValue binding = art.heroBinding(HEROES[hero], FAMILIES[family], action);
        if (binding == null) return;
        int slot = art.bindingSlot(binding, time);
        // Slot 0 và nửa chu kỳ là hai tư thế đặt chân trong các clip walk/run đã đối chiếu.
        int secondContact = family == 0 && "run".equals(action) ? 4 : 2;
        if ((slot == 0 || slot == secondContact) && slot != art.bindingSlot(binding, poseTime)) {
            surfaceEffects.step(floor.material, contactX(floor, motion.x() + facing * 9), y, facing);
        }
    }

    private static float contactX(PlatformWorld.Surface floor, float x) {
        return Math.max(floor.left, Math.min(floor.right, x));
    }

    private boolean nearbyEnemy() {
        if (camp) return false;
        for (DungeonEncounter.Rat rat : encounter.rats()) {
            if (rat.hp > 0 && Math.abs(rat.x - motion.x()) < 235 && Math.abs(rat.y - motion.y()) < 56) return true;
        }
        return false;
    }

    private boolean canRetreatBounty() {
        return bounty != null && encounter.health() > 0 && motion.grounded() && !nearbyEnemy()
            && Math.abs(motion.x() - spawn.x) <= INTERACTION_REACH && Math.abs(motion.y() - spawn.y) < 4;
    }

    private String motionPose() {
        if (dodge.active()) return motion.airDash() ? "dash_air" : "dash_ground";
        if (motion.climbing()) return "climb";
        if (!motion.grounded()) return motion.velocityY() < 38 ? "jump_launch" : "fall_land";
        if (motion.landed() || "land".equals(pose) && poseTime < 0.09f) return "land";
        if (family == 0 && (lastFacing != motion.facing() || "turn".equals(pose) && poseTime < 0.055f)) return "turn";
        float speed = Math.abs(motion.velocityX());
        if (speed <= 12) return "idle";
        return family == 0 && speed < 118 ? "walk" : "run";
    }

    private void updateCombat(boolean secondaryHeld, boolean guard) {
        DungeonEncounter.Rat[] rats = encounter.rats();
        for (int i = 0; i < rats.length; i++) hitTime[i] += STEP;
        boolean wasSwinging = encounter.swinging();
        session.resolveCombat(primaryPending, secondaryPending, secondaryHeld, guard, reloadPending, runePending);
        primaryPending = secondaryPending = reloadPending = runePending = false;
        int before = session.healthBeforeCombat(), after = session.healthAfterCombat();
        if (before == 0) return;
        if (session.committedRune() != null) presentRune(session.committedRune());
        if (showEffects) damageNumbers.emit(before - after, motion.x(),
            world.height - motion.y() + HERO_HEIGHT + 6, true);
        if (!wasSwinging && encounter.swinging()) emitHeroEffect("AttackStarted", weaponSchool);
        if (encounter.attackCommitted()) emitHeroEffect("AttackActive", weaponSchool);
        if (encounter.enemyWarning() != null) {
            for (DungeonEncounter.Rat rat : rats) {
                if (rat.attack != null && rat.windup == rat.warningDuration && rat.attack.id.equals(encounter.enemyWarning())) {
                    effects.emit("EnemyTelegraph", rat.attack.id, rat.zoneX, world.height - rat.zoneY, rat.facing);
                }
            }
            audio.play(encounter.enemyWarning() + ".telegraph");
        }
        if (encounter.enemyImpact() != null) {
            for (DungeonEncounter.Rat rat : rats) {
                if (!rat.attackActive) continue;
                JsonValue fx = art.attackBinding(rat.attack.id).require("effect");
                effects.emitClip(fx, rat.impactX(), world.height - rat.impactY() + 12, rat.facing, 80);
            }
            audio.play(encounter.enemyImpact() + ".active");
        }
        if (encounter.projectileFired()) {
            DungeonEncounter.Projectile release = encounter.lastRelease();
            if (release != null && release.socketShot) {
                effects.emitAt("ProjectileReleased", weaponSchool, release.originX, world.height - release.originY, encounter.actionFacing());
            } else emitHeroEffect("ProjectileReleased", weaponSchool);
            String cue = "firearm".equals(weaponSchool) ? "gun" : "alchemy".equals(weaponSchool) ? "flask" : weaponSchool;
            audio.play("combat.cast." + cue);
        }
        if (encounter.reloadCommitted()) audio.play("combat.reload");
        ClassSkill skill = combatInputs.skills().committed();
        if (skill != null) {
            emitHeroEffect("SkillCommitted", skill.id);
            audio.play(skill.id);
        }
        if (encounter.parryHit()) {
            parryFacing = encounter.actionFacing();
            parryPoseRemaining = PARRY_POSE_SECONDS;
            effects.emit("ParryConfirmed", weaponSchool, motion.x(), world.height - motion.y(), parryFacing);
            audio.play("combat.parry");
        } else if (encounter.blockCommitted()) {
            emitHeroEffect("BlockConfirmed", weaponSchool);
            audio.play("combat.guard");
        } else if (after < before) audio.play(after == 0 ? "death.commit" : "combat.hurt");
        for (int i = 0; i < rats.length; i++) {
            DungeonEncounter.Rat rat = rats[i];
            enemyMotionTime[i] = rat.x == enemyX[i] ? 0 : enemyMotionTime[i] + STEP;
            enemyX[i] = rat.x;
            int damage = session.enemyDamage(i);
            if (damage > 0) {
                hitTime[i] = 0;
                if (showEffects) damageNumbers.emit(damage, rat.x, world.height - rat.y + rat.bodyHeight() + 8, false);
                DungeonEncounter.Projectile impact = encounter.socketImpact(rat);
                if (impact != null) {
                    effects.emitAt("HitConfirmed", weaponSchool, impact.x, world.height - impact.y, impact.dx < 0 ? -1 : 1);
                } else effects.emit("HitConfirmed", weaponSchool, rat.x, world.height - rat.y, encounter.actionFacing());
                if (encounter.heavySwing() && encounter.hammerHit()) {
                    effects.emit("HeavyHitConfirmed", weaponSchool, rat.x, world.height - rat.y, encounter.actionFacing());
                }
                if (rat.hp == 0) effects.emit("EnemyDefeated", rat.assetId, rat.x, world.height - rat.y, rat.facing);
            }
        }
        if (encounter.hammerHit()) {
            boolean heavy = encounter.heavySwing();
            hitstopTicks = heavy ? 5 : 3;
            shakeTime = 0;
            shakeStrength = heavy ? 4 : "hammer".equals(weaponSchool) ? 3 : 2;
            if ("hammer".equals(weaponSchool)) audio.play("combat.hit.hammer");
            if ("blade".equals(weaponSchool)) audio.play("combat.attack.sword");
            if ("alchemy".equals(weaponSchool)) audio.play("combat.hit.flask");
        }
    }

    private void drawWorld(SpriteBatch batch, float cameraX, float cameraY, float fraction) {
        drawBackdrop(batch, cameraX, cameraY);
        if ("ember_core_arena".equals(scene)) drawEmberCore(batch);
        if (showEffects) drawAtmosphere(batch, cameraX, cameraY);
        drawSupports(batch);
        for (PlatformWorld.Surface surface : surfaces) drawSurface(batch, surface);
        R521Assets.Frame ladderTile = art.tile(terrain, "ladder");
        for (PlatformWorld.Ladder ladder : ladders) {
            int segments = (int) Math.ceil((ladder.bottom - ladder.top) / 54);
            float length = (ladder.bottom - ladder.top) / segments;
            for (int i = 0; i < segments; i++) {
                ladderTile.ladderAt(batch, ladder.x, world.height - ladder.top - length * i, ladder.halfWidth * 2, length);
            }
        }
        for (Exploration.Prop prop : props) {
            if (prop.afterClear && !encounter.cleared() || "collect_journal".equals(prop.interaction) && session.journalCollected()
                || session.claimed(prop.id) && ("item.lore".equals(prop.asset) || "item.loot".equals(prop.asset)
                    || "clear_roots".equals(prop.interaction) || "break_cart".equals(prop.interaction))
                || "unlock_after_pressure".equals(prop.interaction) && session.hasFlag("pressure_regulated_and_hall_clear")) continue;
            if (prop.asset.startsWith("npc.")) baseScene.shadow(batch, prop.x, prop.y, 41, 11, 0.82f);
            boolean activatedMechanism = session.claimed(prop.id) && ("activate_relay".equals(prop.interaction)
                || "activate_glasshouse_relay".equals(prop.interaction) || "regulate_pressure".equals(prop.interaction)
                || "restore_coolant_flow".equals(prop.interaction) || "activate_memory_console".equals(prop.interaction)
                || "activate_memory_pod".equals(prop.interaction) || "decode_full_memory".equals(prop.interaction)
                || "project_memory".equals(prop.interaction));
            if (activatedMechanism) batch.setColor(0.72f, 1, 0.79f, 1);
            baseScene.prop(batch, prop, prop.cell, NPC_HEIGHT);
            if (activatedMechanism) batch.setColor(Color.WHITE);
        }
        batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        debug.setProjectionMatrix(viewport.getCamera().combined);
        debug.begin(ShapeRenderer.ShapeType.Filled);
        for (PlatformHazard hazard : hazards) {
            if (!hazard.warning() && !hazard.active()) continue;
            if (hazard.disabledBy != null && session.hasFlag(hazard.disabledBy)) continue;
            debug.setColor(1, hazard.active() ? 0.28f : 0.66f, 0.17f, hazard.active() ? 0.34f : 0.22f);
            debug.rect(hazard.x - hazard.halfWidth, world.height - hazard.y, 2 * hazard.halfWidth,
                hazard.active() ? hazard.height : 4);
        }
        for (DungeonEncounter.Rat enemy : encounter.rats()) CombatWarnings.draw(debug, enemy, world.height);
        debug.end();
        batch.begin();
        if (showEffects) effects.draw(batch, false, reduceFlash);
        drawEnemies(batch);
        if (showEffects && runeVisualTime > 0) {
            baseScene.impact(batch, runeVisual, runeX, runeY, RUNE_EFFECT_SECONDS - runeVisualTime, runeFacing);
        }
        baseScene.gadgets(batch, combatInputs.skills());
        for (DungeonEncounter.Projectile shot : encounter.projectiles()) {
            if (shot.socketShot) {
                baseScene.projectileAt(batch, weaponSchool, shot.renderX(fraction), shot.renderY(fraction), shot.dx, shot.dy);
            } else baseScene.projectile(batch, weaponSchool, shot.x, shot.y - 8, shot.dx);
        }
        float x = motion.renderX(fraction), y = motion.renderY(fraction);
        if (showEffects) {
            surfaceEffects.draw(batch, pixel, reduceFlash);
            dashEffects.draw(batch, pixel, art, HERO_HEIGHT, x, reduceFlash);
        }
        float floor = world.floorBelow(x, y - 0.02f);
        float gap = Math.max(0, floor - y);
        float shadowWeight = Math.max(0, 1 - gap / 170);
        if (shadowWeight > 0) baseScene.shadow(batch, x, floor + 2, 28 + 24 * shadowWeight, 11, shadowWeight);
        drawnHeroBinding = null;
        float animationTime = dodge.active() ? Math.max(0, dodge.elapsed() - STEP * (1 - fraction)) : poseTime;
        if (!drawCombatHero(batch, x, y)) drawHero(batch, pose, animationTime, x, y, motion.facing());
        if (showEffects && hero == 3 && "dash_ground".equals(pose) && dodge.active()
            && art.socketOffset(drawnHeroBinding, "device", animationTime, PlatformMotion.DASH_SECONDS,
                HERO_HEIGHT, drawnHeroFacing, debugPoint)) {
            dashEffects.drawDevice(batch, pixel, x + debugPoint[0], world.height - y + debugPoint[1], reduceFlash);
        }
        if (showEffects && encounter.swinging() && "hammer".equals(weaponSchool) && drawnHeroBinding != null
            && !art.hasContactMarker(drawnHeroBinding)
            && art.socketOffset(drawnHeroBinding, "trailEnd", encounter.hammerElapsed(), encounter.swingDuration(),
                HERO_HEIGHT, drawnHeroFacing, debugPoint)) {
            batch.setColor(1, 1, 1, reduceFlash ? 0.25f : 0.62f);
            art.drawClip(batch, "r522.pose.hammer.impact0", "hammer_arc", encounter.hammerElapsed(),
                encounter.swingDuration(), x + debugPoint[0], world.height - y + debugPoint[1], 48, drawnHeroFacing);
            batch.setColor(Color.WHITE);
        }
        if (!showEffects) return;
        effects.draw(batch, true, reduceFlash);
        damageNumbers.draw(batch, font, 0.86f);
        ClassActions skills = combatInputs.skills();
        ClassSkill casting = skills.casting();
        if (casting != null && (casting.action == ClassSkill.Action.AREA || casting.action == ClassSkill.Action.GUARD
            || casting.action == ClassSkill.Action.BREAKER)) {
            String effect = casting.action == ClassSkill.Action.AREA ? "molten_impact" : "rune_cast";
            float time = skills.progress() * ClassActions.CAST_TIME;
            batch.setColor(1, 1, 1, reduceFlash ? 0.32f : 0.70f);
            art.drawClip(batch, "r52.magicfx", effect, time, ClassActions.CAST_TIME, x,
                world.height - y, 90, motion.facing());
            batch.setColor(Color.WHITE);
        }
    }

    private void drawEmberCore(SpriteBatch batch) {
        JsonValue appearance = scenes.canonical(scene).require("backgroundOverlays").child;
        JsonValue ending = session.committedEnding();
        String cell = ending == null ? appearance.getString("cell") : ending.getString("coreCell");
        JsonValue size = appearance.require("drawSize");
        float width = size.getFloat(0), height = size.getFloat(1);
        baseArt.cell(appearance.getString("asset"), cell).fit(batch, world.width / 2 - width / 2,
            world.height - 320, width, height, false);
    }

    private void drawBackdrop(SpriteBatch batch, float cameraX, float cameraY) {
        float cover = Math.max(WIDTH / (float) background.getWidth(), HEIGHT / (float) background.getHeight());
        float scale = cover * (camp ? 1.08f : 1.10f);
        float width = background.getWidth() * scale, height = background.getHeight() * scale;
        float left = cameraX - WIDTH / 2f;
        float bottom = world.height - cameraY - HEIGHT / 2f;
        float horizontalPan = left / Math.max(1, world.width - WIDTH);
        float verticalPan = (cameraY - HEIGHT / 2f) / Math.max(1, world.height - HEIGHT);
        float y = bottom - (height - HEIGHT) * (1 - verticalPan);
        if (camp) {
            float horizon = world.height - surfaces[0].top - height * 0.29f;
            y = Math.max(bottom + HEIGHT - height, Math.min(bottom, horizon));
        }
        float x = left - (width - WIDTH) * horizontalPan;
        batch.draw(background, x, y, width, height);
        lightX = x + width * (camp ? 0.117f : 0.82f);
        lightY = y + height * (camp ? 0.30f : 0.35f);
        if (lighting.enabled() && backgroundLight != null) {
            int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
            int srcAlpha = batch.getBlendSrcFuncAlpha(), dstAlpha = batch.getBlendDstFuncAlpha();
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1, 1, 1, backgroundLight.getFloat("alpha") * (reduceFlash ? 0.35f : 1));
            batch.draw(art.lightOverlay(backgroundLight), x, y, width, height);
            batch.setBlendFunctionSeparate(src, dst, srcAlpha, dstAlpha);
            batch.setColor(Color.WHITE);
        }
    }

    private void drawAtmosphere(SpriteBatch batch, float cameraX, float cameraY) {
        float drift = (float) Math.sin(visualTime * 0.38f) * 19;
        batch.setColor(1, 1, 1, reduceFlash ? 0.08f : camp ? 0.19f : 0.16f);
        ambienceArt.fit(batch, cameraX - 414 + drift, world.height - cameraY - 108, 470, 211, true);
        batch.setColor(Color.WHITE);
        if (!camp) return;
        for (int i = 0; i < 15; i++) {
            float age = (visualTime * (0.31f + (i % 3) * 0.07f) + i * 0.173f) % 1;
            float alpha = age * (1 - age) * (reduceFlash ? 1 : 2.5f);
            float x = 133 + i * 6 + (float) Math.sin(visualTime * 1.4f + i) * 14 * age;
            float y = world.height - surfaces[0].top + 40 + 132 * age;
            float size = (i % 3 == 0 ? 3 : 2) - age;
            batch.setColor(1, 0.49f + age * 0.18f, 0.17f, alpha);
            batch.draw(pixel, x, y, size, size);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSupports(SpriteBatch batch) {
        R521Assets.Frame pillar = art.tile(terrain, "pillar");
        R521Assets.Frame chain = art.tile(terrain, "chain");
        batch.setColor(0.68f, 0.70f, 0.75f, 0.94f);
        for (PlatformWorld.Surface surface : surfaces) {
            if (!surface.oneWay) continue;
            float width = surface.right - surface.left;
            int count = width < 140 ? 1 : 2;
            for (int i = 0; i < count; i++) {
                float x = count == 1 ? surface.left + width / 2 : i == 0 ? surface.left + 25 : surface.right - 25;
                if (camp || count == 1) {
                    float floor = world.floorBelow(x, surface.top + 1);
                    pillar.supportAt(batch, x, world.height - floor, floor - surface.top - 8);
                } else {
                    float height = surface.top - 10;
                    int pieces = (int) Math.ceil(height / 96);
                    float length = height / pieces;
                    for (int segment = 0; segment < pieces; segment++) {
                        chain.supportAt(batch, x, world.height - surface.top + 10 + segment * length, length + 2);
                    }
                }
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void drawEnemies(SpriteBatch batch) {
        DungeonEncounter.Rat[] rats = encounter.rats();
        for (int i = 0; i < rats.length; i++) {
            DungeonEncounter.Rat rat = rats[i];
            String enemy = rat.assetId.substring("enemy.".length());
            int type = java.util.Arrays.asList(ENEMIES).indexOf(enemy);
            float height = rat.bodyHeight();
            JsonValue newAttack = rat.attack == null ? null : art.reviewedAttack(rat.attack.id);
            String action = rat.hp == 0 ? "defeat" : rat.hurt > 0 || rat.stagger > 0 ? "hurt"
                : rat.phaseTransition > 0 ? "phase_transition" : newAttack == null && rat.boss() && rat.windup > 0
                    && !rat.attackActive ? "telegraph"
                    : rat.windup > 0 || rat.recovery > 0 ? "attack" : enemyMotionTime[i] == 0 ? "idle" : "move";
            float time = "defeat".equals(action) ? rat.defeat : "hurt".equals(action) ? hitTime[i]
                : "phase_transition".equals(action) ? 0.45f - rat.phaseTransition
                : "telegraph".equals(action) ? rat.warningDuration - rat.windup
                : "attack".equals(action) ? type >= 5 ? rat.attack.recovery - rat.recovery
                    : rat.warningDuration - rat.windup + (rat.recovery > 0 ? rat.attack.recovery - rat.recovery : 0)
                    : enemyMotionTime[i];
            float duration = "attack".equals(action) ? type >= 5 ? 0.35f : rat.warningDuration + 0.12f
                : "telegraph".equals(action) ? rat.warningDuration : "phase_transition".equals(action) ? 0.45f : 0;
            JsonValue binding;
            if ("attack".equals(action) && rat.attack != null) {
                binding = newAttack == null ? art.attackBinding(rat.attack.id) : newAttack;
                boolean startup = rat.windup > 0 && !rat.attackActive;
                float progress = rat.attackActive ? 0 : startup ? 1 - rat.windup / rat.warningDuration
                    : 1 - rat.recovery / rat.attack.recovery;
                time = art.attackTime(binding, !startup, progress);
                duration = 1;
            } else {
                if ("idle".equals(action)) time = visualTime;
                String key = "phase_transition".equals(action) ? "phase_roar" : action;
                binding = art.enemyBinding(enemy, key);
            }
            baseScene.shadow(batch, rat.x, rat.y, height * 0.94f, height * 0.24f);
            if (binding.has("asset")) {
                drawActor(batch, binding, art.bindingFrame(binding, time, duration), rat.x, rat.y, height, rat.facing);
            } else {
                baseScene.enemy(batch, binding.getString("group"), binding.getString("action"),
                    rat.x, rat.y, rat.facing, Math.min(time / 0.65f, 1), (int) (time * 10));
            }

        }
    }

    private boolean drawCombatHero(SpriteBatch batch, float x, float y) {
        if (dodge.active() && encounter.health() > 0) return false;
        ClassActions skills = combatInputs.skills();
        if (skills.casting() != null && encounter.health() > 0) {
            String skill = skills.casting().id;
            JsonValue cast = art.heroBinding(HEROES[hero], FAMILIES[family], skill);
            if (cast != null) {
                drawBinding(batch, cast, skills.progress() * ClassActions.CAST_TIME, ClassActions.CAST_TIME, x, y, motion.facing());
                return true;
            }
            if (family == 0) {
                baseScene.hero(batch, weaponSchool, skill, x, y, motion.facing(), skills.progress(), 0);
                return true;
            }
        }
        String action;
        float time, duration;
        if (encounter.health() == 0) {
            action = "defeat";
            time = defeatTime;
            duration = 0.64f;
        } else if (encounter.swinging()) {
            action = encounter.counterSwing() ? "parry_counter" : encounter.heavySwing() ? "heavy_release" : "attack";
            time = encounter.hammerElapsed();
            duration = encounter.swingDuration();
        } else if (encounter.charging()) {
            action = "heavy_prepare";
            time = encounter.chargeTime();
            duration = 0.64f;
        } else if (parryPoseRemaining > 0 && !encounter.hurt()) {
            action = "parry";
            time = PARRY_POSE_SECONDS - parryPoseRemaining;
            duration = PARRY_POSE_SECONDS;
        } else if (encounter.guarding()) {
            action = encounter.guardHit() ? "guard_hit" : "guard_enter";
            time = encounter.guardHit() ? 0.24f : Math.min(0.12f, encounter.guardElapsed());
            duration = 0.40f;
        } else if (encounter.hurt()) {
            action = "hurt";
            time = encounter.hurtElapsed();
            duration = 0.30f;
        } else if (encounter.reloading()) {
            action = "reload";
            time = encounter.reloadProgress();
            duration = 1;
        } else return false;

        int facing = "parry".equals(action) ? parryFacing
            : encounter.actionLocked() || encounter.guarding() ? encounter.actionFacing() : motion.facing();
        String key = combatPose(action);
        JsonValue binding = art.heroBinding(HEROES[hero], FAMILIES[family], key);
        if (binding != null) {
            if (family != 0 && "heavy_prepare".equals(action)) time = Math.min(time, duration * 0.40f);
            if (contactTimed(action, binding)) {
                time = heroContactTime(binding, time);
                duration = 1;
            }
            drawBinding(batch, binding, time, duration, x, y, facing);
        } else {
            baseScene.hero(batch, weaponSchool, action, x, y, facing, Math.min(1, time / duration), (int) (time * 10));
        }
        return true;
    }

    private String combatPose(String action) {
        if ("attack".equals(action)) {
            if (family != 0) {
                if (combatInputs.airborne()) return "air_attack";
                return combatInputs.combo() < 2 ? "primary_attack" : "combo_" + combatInputs.combo();
            }
            if (combatInputs.airborne()) return hero < 2 && combatInputs.descending() ? "descending_attack" : "air_attack";
            return "combo_" + Math.max(1, combatInputs.combo());
        }
        if (family == 0 || "defeat".equals(action) || "hurt".equals(action)) return action;
        if ("parry".equals(action)) return "parry";
        if ("parry_counter".equals(action)) return "counter";
        if ("guard_enter".equals(action)) return encounter.guardElapsed() < 0.12f ? "guard_enter" : "guard_hold";
        return action.startsWith("heavy") ? "secondary" : "guard_parry_sequence";
    }

    private void emitHeroEffect(String event, String variant) {
        ClassActions skills = combatInputs.skills();
        String action = encounter.counterSwing() ? "parry_counter" : encounter.heavySwing() ? "heavy_release" : "attack";
        boolean casting = skills.casting() != null;
        JsonValue binding = art.heroBinding(HEROES[hero], FAMILIES[family], casting ? skills.casting().id : combatPose(action));
        float time = casting ? skills.progress() * ClassActions.CAST_TIME : encounter.hammerElapsed();
        float duration = casting ? ClassActions.CAST_TIME : encounter.swingDuration();
        if (!casting && contactTimed(action, binding)) {
            time = heroContactTime(binding, time);
            duration = 1;
        }
        float x = motion.x(), y = world.height - motion.y();
        int facing = encounter.actionFacing();
        if (!effects.emitSuggested(event, binding, x, y, facing, time, duration, HERO_HEIGHT)) {
            effects.emit(event, variant, x, y, facing, binding, time, duration, HERO_HEIGHT);
        }
    }

    private boolean contactTimed(String action, JsonValue binding) {
        return binding != null && ("attack".equals(action) || "heavy_release".equals(action)) && art.hasContactMarker(binding);
    }

    private float heroContactTime(JsonValue binding, float elapsed) {
        float contact = encounter.swingContact();
        boolean active = elapsed >= contact;
        float progress = active ? (elapsed - contact) / Math.max(STEP, encounter.swingDuration() - contact)
            : elapsed / contact;
        return art.attackTime(binding, active, progress);
    }

    private void drawBinding(SpriteBatch batch, JsonValue binding, float time, float duration, float x, float y, int facing) {
        drawnHeroBinding = binding;
        drawnHeroFacing = facing;
        drawnHeroFrame = art.bindingFrame(binding, time, duration);
        drawActor(batch, binding, drawnHeroFrame, x, y, HERO_HEIGHT, facing);
    }

    private void drawActor(SpriteBatch batch, JsonValue binding, int frame, float x, float y, float height, int facing) {
        Texture material = lighting.usesMaterial() ? art.material(binding) : null;
        lighting.begin(batch, material, material != null && art.flipped(binding, facing), lightX, lightY, reduceFlash);
        try {
            art.drawBinding(batch, binding, frame, x, world.height - y, height, facing);
        } finally {
            lighting.end(batch);
        }
    }

    private void drawSurface(SpriteBatch batch, PlatformWorld.Surface surface) {
        int tiles = Math.max(1, (int) Math.ceil((surface.right - surface.left) / (surface.oneWay ? 122 : 177)));
        float tileWidth = (surface.right - surface.left) / tiles;
        for (int i = 0; i < tiles; i++) {
            String tile = !surface.oneWay ? "solid_block" : tiles == 1 ? "one_way"
                : i == 0 ? "platform_left" : i == tiles - 1 ? "platform_right" : "platform_middle";
            float leftOverlap = i == 0 ? 0 : 3;
            float rightOverlap = i == tiles - 1 ? 0 : 3;
            float tint = surface.oneWay ? 1 : 0.92f + (i * 7 % 5) * 0.018f;
            batch.setColor(tint, tint, tint, 1);
            art.tile(terrain, tile).tileAt(batch, surface.left + i * tileWidth - leftOverlap, world.height - surface.top,
                tileWidth + leftOverlap + rightOverlap, surface.bottom - surface.top);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawHero(SpriteBatch batch, String action, float time, float x, float y, int facing) {
        drawHero(batch, action, time, action.startsWith("dash") ? PlatformMotion.DASH_SECONDS : 0, x, y, facing);
    }

    private void drawHero(SpriteBatch batch, String action, float time, float duration, float x, float y, int facing) {
        String id = HEROES[hero];
        if ("idle".equals(action)) {
            drawIdle(batch, id, x, y, facing);
            return;
        }
        if ("land".equals(action)) {
            action = "fall_land";
            duration = 0.3f;
            time = 0.16f + Math.min(0.13f, time);
        } else if ("fall_land".equals(action)) {
            duration = 0.3f;
            time = Math.min(0.14f, time);
        }
        JsonValue binding = art.heroBinding(id, FAMILIES[family], action);
        if (binding != null) {
            if ("turn".equals(action)) duration = 0.093f;
            drawBinding(batch, binding, time, duration, x, y, facing);
        } else throw new IllegalArgumentException("Missing hero binding " + id + "/" + FAMILIES[family] + "/" + action);
    }

    private void drawIdle(SpriteBatch batch, String id, float x, float y, int facing) {
        String familyId = FAMILIES[family];
        String action = idleBreathing.mode().action;
        JsonValue active = art.heroBinding(id, familyId, action);
        if (active != null) {
            if (art.prepareIdle(active, lighting.usesMaterial())) {
                drawBinding(batch, active, idleBreathing.phase(), 1f, x, y, facing);
                return;
            }
        } else if (!warnedIdleBinding) {
            Gdx.app.error("IRONBOUND idle", "Thiếu binding " + id + "/" + familyId + "/" + action);
            warnedIdleBinding = true;
        }
        int slot = idleBreathing.slot();
        JsonValue binding = art.heroBinding(id, familyId, "idle");
        if (binding != null) {
            drawnHeroBinding = binding;
            drawnHeroFrame = art.bindingPoseFrame(binding, slot);
            drawnHeroFacing = facing;
            drawActor(batch, binding, drawnHeroFrame, x, y, HERO_HEIGHT, facing);
            return;
        }
        String group = "hero." + id + "/native";
        JsonValue idle = baseArt.action(group, "idle");
        R5Assets.Frame first = baseArt.frame(idle, 0);
        drawnHeroFrame = slot;
        lighting.begin(batch, null, false, lightX, lightY, reduceFlash);
        try {
            baseArt.frame(idle, slot).drawAt(batch, x, world.height - y, first.scaleForHeight(HERO_HEIGHT),
                baseArt.flipped(group, facing));
        } finally {
            lighting.end(batch);
        }
    }

    private void drawHud(SpriteBatch batch) {
        float scaleX = font.getData().scaleX, scaleY = font.getData().scaleY;
        batch.setColor(HUD_DARK);
        batch.draw(pixel, 29, 462, 220, 67);
        batch.setColor(Color.WHITE);
        portraitFrame.fit(batch, 12, 465, 67, 62, true);
        baseArt.cell("ui.hero_portraits", HEROES[hero] + "_portrait").fit(batch, 23, 474, 44, 44, true);
        UiFonts.hudSize(font, 0.79f);
        font.setColor(HUD_GOLD);
        UiFonts.fit(font, hudText, NAMES[hero] + " / " + WEAPONS[family], 169);
        font.draw(batch, hudText, 76, 522);
        UiFonts.hudSize(font, 0.72f);
        drawMeter(batch, 76, 495, 169, HUD_HEALTH, encounter.health() / (float) encounter.maxHealth(),
            "HP " + encounter.health() + "/" + encounter.maxHealth());
        drawMeter(batch, 76, 480, 169, HUD_STAMINA, dodge.staminaFraction(), "Thể lực " + Math.round(dodge.stamina()));
        boolean capped = progression.atCap();
        int threshold = progression.current().threshold;
        float xpFill = capped ? 1 : (progression.experience() - threshold) / (float) (progression.nextThreshold() - threshold);
        drawMeter(batch, 76, 465, 169, HUD_XP, xpFill, "XP " + progression.experience() + "/" + progression.nextThreshold());
        font.setColor(HUD_GOLD);
        font.draw(batch, "Cấp " + progression.current().number, 16, 464, 60, com.badlogic.gdx.utils.Align.center, false);
        if (encounter.magazineCapacity() > 0) {
            font.draw(batch, "Đạn " + encounter.ammunition() + "/" + encounter.magazineCapacity(), 78, 460);
        }
        drawBossHud(batch);
        hudPanel.panel(batch, 789, 501, 159, 27, 55, 8);
        UiFonts.hudSize(heading, 0.86f);
        heading.setColor(HUD_GOLD);
        UiFonts.fit(heading, hudText, sceneTitle, 145);
        heading.draw(batch, hudText, 789 + (159 - hudText.width) / 2, 521);
        if (controlHints) {
            UiFonts.hudSize(font, 0.70f);
            font.setColor(Color.WHITE);
            UiFonts.fit(font, hudText, controlHint(), camp ? 690 : 384);
            font.draw(batch, hudText, 23, 27);
        }
        if (showHelp) {
            hudPanel.panel(batch, 12, 33, 690, 83, 55, 8);
            drawHelp(batch);
        }
        if (!camp) drawSkillSlots(batch);
        if (showCollision || telemetry) font.draw(batch, Gdx.graphics.getFramesPerSecond() + " FPS  ·  " + pose
            + "  ·  " + Math.round(motion.velocityX()) + " px/s", 771, 482);
        font.getData().setScale(scaleX, scaleY);
    }

    private String controlHint() {
        if (encounter.health() == 0) {
            if (!canRespawn()) return "";
            String campAction = controls.label(Action.INTERACT) + " · Hồi sinh tại Trại";
            return retryCheckpoint() == null ? campAction : controls.label(Action.RELOAD) + " · Thử lại tại chốt  |  " + campAction;
        }
        if (bounty != null) return canRetreatBounty() ? controls.label(Action.INTERACT) + " · Rút về Trại" : bounty.objective();
        Exploration.Prop prop = nearbyOpeningProp();
        if (prop != null) {
            String action;
            switch (prop.interaction) {
                case "rest": action = "Nghỉ bên lửa trại"; break;
                case "talk_blacksmith": action = "Nói chuyện với thợ trưởng"; break;
                case "open_forge": action = "Xem lò rèn"; break;
                case "open_shop":
                case "talk_merchant": action = "Giao dịch với thương nhân"; break;
                case "open_storage": action = "Mở kho đồ"; break;
                case "open_quest_log": action = "Xem hợp đồng săn quái"; break;
                case "talk_guard": action = "Hỏi lính gác về đường đi"; break;
                case "talk_archivist": action = "Hỏi quản thư về đường đi"; break;
                case "collect_journal": action = "Thu nhật ký"; break;
                case "collect_prison_key": action = "Lấy chìa khóa hầm ngục"; break;
                case "activate_secret": action = "Gạt cần mở phòng ẩn"; break;
                case "collect_ember": action = "Thu Mảnh Tàn Lửa"; break;
                case "clear_roots": action = "Dọn rễ chắn đường"; break;
                case "activate_relay": case "activate_glasshouse_relay": action = "Kích hoạt trạm dẫn"; break;
                case "open_greenhouse_route": action = "Mở lối vào nhà kính"; break;
                case "collect_relay_record": action = "Đọc ghi chép trạm dẫn"; break;
                case "collect_core_coordinates": action = "Thu tọa độ Ember Core"; break;
                case "break_cart": action = "Phá xe quặng"; break;
                case "collect_hot_ore": action = "Nhặt quặng nóng"; break;
                case "regulate_pressure": action = "Điều áp"; break;
                case "open_cooling_route": action = "Mở lối vào trạm làm nguội"; break;
                case "restore_coolant_flow": action = "Mở dòng làm nguội"; break;
                case "collect_mine_memory": case "collect_final_mine_record": action = "Đọc ghi chép trong mỏ"; break;
                case "collect_energy_key": action = "Thu chìa dẫn năng lượng"; break;
                case "collect_city_record": action = "Đọc ghi chép thành phố"; break;
                case "activate_memory_console": action = "Bật bảng điều khiển xưởng"; break;
                case "activate_memory_pod": action = "Khởi động khoang ký ức"; break;
                case "decode_full_memory": action = "Giải mã ký ức"; break;
                case "project_memory": action = "Chiếu lại ký ức"; break;
                case "unlock_forge_approach": action = "Mở lối vào tuyến phòng thủ"; break;
                case "disable_defense_relay": action = "Ngắt trạm điều khiển cuối"; break;
                case "collect_final_forge_record": action = "Đọc bản ghi của Lò Rèn"; break;
                case "choose_ember_fate": action = "Chọn số phận Ember Core"; break;
                default: action = "Tương tác";
            }
            return controls.label(Action.INTERACT) + " · " + action;
        }
        PlatformSceneData.Gate gate = nearbyGate();
        if (gate != null) {
            if (session.meetsGateRequirement(gate.arrival.scene, gate.requirement)) return controls.label(Action.INTERACT) + " · " + gate.destinationName;
            int level = session.minimumGateLevel(gate.arrival.scene);
            if (session.meetsGateRequirement(gate.requirement) && session.progression().current().number < level) {
                return "Cần cấp " + level + " · Xem hợp đồng tại Trại";
            }
            return camp ? "Nói chuyện với thợ trưởng để mở cổng Hầm" : "Hoàn thành mục tiêu để mở lối đi";
        }
        String lesson = tutorialHint();
        if (!lesson.isEmpty()) return lesson + "  ·  " + controls.label(Action.TUTORIAL) + " Bỏ qua";
        if (motion.canClimb()) return controls.label(Action.UP) + "/" + controls.label(Action.DOWN) + " Leo thang";
        PlatformWorld.Surface floor = motion.grounded() ? world.support(motion.x(), motion.y(), PlatformMotion.RADIUS) : null;
        if (floor != null && floor.oneWay) return controls.label(Action.DOWN) + " + " + controls.label(Action.JUMP) + " Rơi xuyên bục";
        if (camp) return session.questStarted() ? "Tới cổng Hầm ngục ở phía đông"
            : "Tìm thợ trưởng cạnh lò rèn   ·   " + controls.label(Action.JUMP) + " Nhảy   " + controls.label(Action.DASH) + " Lướt";
        if (!encounter.reloading() && encounter.ammunition() < encounter.magazineCapacity()) {
            return controls.label(Action.RELOAD) + " Nạp đạn";
        }
        return controls.label(Action.PRIMARY) + " Đánh / giữ tích lực   " + controls.label(Action.GUARD) + " Đỡ";
    }

    private String tutorialHint() {
        PlatformTutorial tutorial = session.tutorial();
        if (tutorial.complete()) return "";
        if (camp) {
            if (!tutorial.done(Lesson.MOVE)) return controls.label(Action.LEFT) + "/" + controls.label(Action.RIGHT) + " Di chuyển";
            if (!tutorial.done(Lesson.JUMP)) return controls.label(Action.JUMP) + " Nhảy";
            if (!tutorial.done(Lesson.DASH)) return controls.label(Action.DASH) + " Lướt";
            return "";
        }
        if (!tutorial.done(Lesson.CLIMB) && motion.canClimb()) {
            return controls.label(Action.UP) + "/" + controls.label(Action.DOWN) + " Leo thang";
        }
        PlatformWorld.Surface floor = motion.grounded() ? world.support(motion.x(), motion.y(), PlatformMotion.RADIUS) : null;
        if (!tutorial.done(Lesson.DROP) && floor != null && floor.oneWay) {
            return controls.label(Action.DOWN) + " + " + controls.label(Action.JUMP) + " Rơi xuyên bục";
        }
        if (!nearbyEnemy()) return "";
        if (!tutorial.done(Lesson.ATTACK)) return "Nhấn rồi nhả " + controls.label(Action.PRIMARY) + " để tấn công";
        if (!tutorial.done(Lesson.CHARGE)) return "Giữ rồi nhả " + controls.label(Action.PRIMARY) + " để tích lực";
        if (!tutorial.done(Lesson.GUARD)) return "Giữ " + controls.label(Action.GUARD) + " để đỡ, bấm sát nhịp để parry";
        return "";
    }

    private void drawBossHud(SpriteBatch batch) {
        for (DungeonEncounter.Rat rat : encounter.rats()) {
            if (rat.hp <= 0 || !rat.boss() || Math.abs(rat.x - motion.x()) > WIDTH * 0.5f) continue;
            int index = java.util.Arrays.asList(ENEMIES).indexOf(rat.assetId.substring("enemy.".length())) - 5;
            UiFonts.hudSize(heading, 0.91f);
            heading.setColor(HUD_GOLD);
            heading.draw(batch, BOSS_NAMES[index], 271, 533, 418, com.badlogic.gdx.utils.Align.center, false);
            UiFonts.hudSize(font, 0.68f);
            drawMeter(batch, 271, 498, 418, HUD_HEALTH, rat.hp / (float) rat.maxHealth, rat.hp + " / " + rat.maxHealth);
            break;
        }
    }

    private void drawSkillSlots(SpriteBatch batch) {
        ClassActions state = combatInputs.skills();
        ClassSkill[] definitions = state.definitions();
        R5Assets.Frame slot = baseArt.cell("ui.slots", "normal");
        float y = showHelp ? 118 : 10;
        batch.setColor(HUD_WARM);
        batch.draw(pixel, 414, y + 17, 21, 1);
        String rune = rpg().activeRune();
        batch.draw(pixel, rune == null ? 525 : 569, y + 17, 21, 1);
        batch.setColor(Color.WHITE);
        for (int i = 0; i < definitions.length; i++) {
            ClassSkill skill = definitions[i];
            float x = 437 + i * 44;
            slot.fit(batch, x, y + 7, 42, 40, true);
            boolean weaponAllowed = skill.school == null || skill.school.equals(weaponSchool);
            boolean usable = Math.max(progression.current().number, testLevel) >= skill.unlockLevel && weaponAllowed;
            if (!usable) batch.setColor(0.48f, 0.48f, 0.48f, 1);
            baseArt.cell("ui.class_skills", skill.id).fit(batch, x + 10, y + 16, 22, 22, true);
            batch.setColor(Color.WHITE);
            font.setColor(HUD_GOLD);
            String label = !weaponAllowed ? "Vũ khí" : !usable ? "Cấp " + skill.unlockLevel : state.cooldown(i) > 0
                ? (int) Math.ceil(state.cooldown(i)) + "s" : controls.label(i == 0 ? Action.SKILL_ONE : Action.SKILL_TWO);
            UiFonts.hudSize(font, 0.62f);
            UiFonts.fit(font, hudText, label, 42);
            font.draw(batch, hudText, x + (42 - hudText.width) / 2, y + 11);
        }
        if (rune != null) {
            float x = 525;
            JsonValue icon = baseArt.manifest().require("campaign").require("itemIcons").require(rune);
            slot.fit(batch, x, y + 7, 42, 40, true);
            if (!rpg().runeReady()) batch.setColor(0.48f, 0.48f, 0.48f, 1);
            baseArt.cell(icon.getString("assetId"), icon.getString("cell")).fit(batch, x + 10, y + 16, 22, 22, true);
            batch.setColor(Color.WHITE);
            float cooldown = rpg().activeRuneCooldown();
            font.setColor(HUD_GOLD);
            UiFonts.hudSize(font, 0.62f);
            UiFonts.fit(font, hudText, cooldown > 0 ? (int) Math.ceil(cooldown) + "s" : controls.label(Action.RUNE), 42);
            font.draw(batch, hudText, x + (42 - hudText.width) / 2, y + 11);
        }
        font.setColor(Color.WHITE);
    }

    private void presentRune(String effect) {
        switch (effect) {
            case "rune_fire": runeVisual = "fire_cone"; audio.play("rune.fire"); break;
            case "rune_ice": runeVisual = "ice_burst"; audio.play("rune.frost"); break;
            case "rune_lightning": runeVisual = "lightning_arc"; audio.play("rune.lightning"); break;
            case "rune_earth": runeVisual = "shield_arc"; audio.play("rune.earth"); break;
            default: return;
        }
        runeVisualTime = RUNE_EFFECT_SECONDS;
        runeX = motion.x();
        runeY = motion.y() - HERO_HEIGHT * 0.45f;
        runeFacing = motion.facing();
    }

    private void drawMeter(SpriteBatch batch, float x, float y, float width, Color color, float fill, String label) {
        hudMeter.panel(batch, x, y, width, 14, 37, 5);
        batch.setColor(color);
        float amount = (width - 10) * Math.max(0, Math.min(1, fill));
        batch.draw(pixel, x + 5, y + 3, amount, 8);
        batch.setColor(HUD_WARM.r, HUD_WARM.g, HUD_WARM.b, 0.55f);
        batch.draw(pixel, x + 5, y + 10, amount, 1);
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, label, x, y + 12, width, com.badlogic.gdx.utils.Align.center, false);
    }

    private void drawHelp(SpriteBatch batch) {
        UiFonts.hudSize(font, 0.76f);
        font.draw(batch, "F5 Đổi lớp   F6 Vũ khí   F7 Đặt lại   F4 Va chạm", 23, 76);
        font.draw(batch, controls.label(Action.UP) + "/" + controls.label(Action.DOWN) + " Leo thang   "
            + controls.label(Action.DOWN) + "+" + controls.label(Action.JUMP) + " Rơi   Tab Đổi phím   "
            + controls.label(Action.PAUSE) + " Tạm dừng", 23, 62);
        font.draw(batch, controls.label(Action.PRIMARY) + " Đánh / giữ tích lực   "
            + controls.label(Action.GUARD) + " Đỡ   " + controls.label(Action.RELOAD) + " Nạp   "
            + controls.label(Action.SKILL_ONE) + "/" + controls.label(Action.SKILL_TWO) + " Kỹ năng   L Cấp thử " + testLevel
            + "   Ember " + Math.round(combatInputs.skills().ember()), 23, 46);
        font.draw(batch, "F2 Ánh sáng " + lighting.mode().name() + "   F8 Rung " + (reduceShake ? "tắt" : "bật") + "   F9 Chớp "
            + (reduceFlash ? "giảm" : "bật") + "   F10 Địch " + ENEMIES[enemyType].replace('_', ' '), 23, 30);
        font.draw(batch, "Alt+F2 VFX " + (showEffects ? "bật" : "tắt") + "   Alt+F8 Dash "
            + (motion.dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED ? "B" : "A"), 23, 92);
    }

    private void drawCollision(float fraction) {
        debug.setProjectionMatrix(viewport.getCamera().combined);
        debug.begin(ShapeRenderer.ShapeType.Line);
        for (PlatformWorld.Surface surface : surfaces) {
            debug.setColor(surface.oneWay ? Color.CYAN : Color.GOLD);
            debug.rect(surface.left, world.height - surface.bottom, surface.right - surface.left, surface.bottom - surface.top);
        }
        debug.setColor(Color.ORANGE);
        for (PlatformWorld.Surface obstacle : obstacles) {
            debug.rect(obstacle.left, world.height - obstacle.bottom, obstacle.right - obstacle.left, obstacle.bottom - obstacle.top);
        }
        debug.setColor(Color.LIME);
        debug.rect(motion.renderX(fraction) - PlatformMotion.RADIUS, world.height - motion.renderY(fraction),
            PlatformMotion.RADIUS * 2, PlatformMotion.BODY_HEIGHT);
        float footX = motion.renderX(fraction), footY = world.height - motion.renderY(fraction);
        debug.setColor(Color.WHITE);
        debug.circle(footX, footY, 3, 8);
        for (int i = 0; i < DEBUG_SOCKETS.length; i++) {
            if (art.debugSocket(drawnHeroBinding, drawnHeroFrame, DEBUG_SOCKETS[i], HERO_HEIGHT, drawnHeroFacing, debugPoint)) {
                debug.setColor(i == 3 || i == 4 ? Color.ORANGE : Color.CYAN);
                debug.circle(footX + debugPoint[0], footY + debugPoint[1], 2 + i % 3, 8);
            }
        }
        debug.setColor(Color.SALMON);
        for (DungeonEncounter.Rat rat : encounter.rats()) {
            if (rat.hp > 0) debug.rect(rat.x - 7, world.height - rat.y, 14, 20);
        }
        debug.end();
    }

    @Override
    public void dispose() {
        debug.dispose();
        baseScene.dispose();
    }

    public static final class Resources implements Disposable {
        private final R521Assets art = new R521Assets();
        private final R5Assets baseArt = new R5Assets();
        private final ForgeLighting lighting = new ForgeLighting();
        private final R5Audio audio;
        private final JsonValue baseData;
        private final JsonValue enemyBodies;
        private final PlatformSceneData scenes;

        public Resources(R5Audio.Mix mix) {
            JsonReader reader = new JsonReader();
            baseData = reader.parse(Gdx.files.internal("exploration/scenes.json"));
            enemyBodies = reader.parse(Gdx.files.internal("r521/enemy-bodies.json"));
            scenes = new PlatformSceneData(reader.parse(Gdx.files.internal("r521/layouts.json")), baseArt.manifest().require("campaign"));
            audio = new R5Audio(baseArt.manifest().require("audio"), mix);
        }

        public PlatformSceneData.Arrival start(String scene) {
            return scenes.start(scene);
        }

        public boolean supports(String scene) { return scenes.playable(scene); }

        public String sceneName(String scene) { return scenes.layout(scene).getString("nameVi"); }

        public Texture chapterBackdrop(String scene) {
            return baseArt.picture("backgrounds", scenes.layout(scene).getString("baseBackground"));
        }

        public PlatformSceneData.Arrival resume(PlatformSave save) {
            int hero = heroIndex(save.hero);
            indexOf(FAMILIES, save.family);
            PlatformRpg.validateSave(baseArt.manifest().require("campaign"), baseArt.manifest().require("heroes").get(hero), save);
            return scenes.arrival(save.scene, save.spawn);
        }

        public PlatformSave migrate(CampaignSave legacy) {
            JsonValue manifest = baseArt.manifest();
            PlatformSave save = LegacyCampaignMigration.convert(legacy, manifest.require("campaign"),
                manifest.require("heroes").get(heroIndex(legacy.hero)), baseData.require("progression").require("levels"), scenes::layout);
            resume(save);
            return save;
        }

        @Override public void dispose() {
            audio.dispose();
            lighting.dispose();
            art.dispose();
            baseArt.dispose();
        }
    }
}
