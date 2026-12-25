package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.assets.R521Assets;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformCamera;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.scene.PlatformerBindings.Action;

/** Cảnh kiểm tra riêng trước khi chuyển sơ đồ của chiến dịch. */
public final class PlatformerView implements Disposable {
    private static final int WIDTH = 960, HEIGHT = 540;
    private static final float STEP = PlatformMotion.STEP;
    private static final String[] HEROES = {"smith", "runebound", "rogue", "gadgeteer"};
    private static final String[] NAMES = {"Smith", "Runebound Warrior", "Rogue Gunner", "Gadgeteer"};
    private static final String[] RUN_SETS = {"r52.walk_smith", "r52.clean_runebound", "r52.walk_rogue", "r52.clean_gadgeteer"};
    private static final String[] FAMILIES = {"native", "bow", "magic"};
    private static final String[] WEAPONS = {"Vũ khí lớp", "Cung", "Trượng"};
    private static final String[] ENEMIES = {"rat", "clockwork_guard", "root_scuttler", "cinder_driller",
        "archive_warden", "jailer", "grove_sentinel", "furnace_overseer", "final_forge_guardian"};
    private static final float[] ENEMY_HEIGHT = {26, 94, 41, 96, 98, 164, 164, 164, 213};
    private static final int TRAIL_FRAMES = 5;
    private final R521Assets art = new R521Assets();
    private final R5Assets baseArt = new R5Assets();
    private final R5Audio audio = new R5Audio(baseArt.manifest().require("audio"), new GameSettings());
    private final ShapeRenderer debug = new ShapeRenderer();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final PlatformCamera camera = new PlatformCamera(WIDTH, HEIGHT);
    private final PlatformerBindings controls = new PlatformerBindings();
    private final JsonValue layout;
    private final JsonValue baseData;
    private final JsonValue actions;
    private final PlatformWorld world;
    private final PlatformWorld.Surface[] surfaces;
    private final PlatformWorld.Surface[] obstacles;
    private final PlatformWorld.Ladder[] ladders;
    private final Texture background;
    private final BitmapFont font;
    private final Texture pixel;
    private final float[] trailX = new float[TRAIL_FRAMES], trailY = new float[TRAIL_FRAMES];
    private final float[] trailAge = new float[TRAIL_FRAMES], trailPose = new float[TRAIL_FRAMES];
    private final int[] trailFacing = new int[TRAIL_FRAMES];
    private final boolean[] trailAir = new boolean[TRAIL_FRAMES];
    private final float[][] enemyFeet;
    private final int[] enemyHealth;
    private final float[] enemyX, enemyMotionTime;
    private final float[] hitTime, hitX, hitY;
    private final float spawnX, spawnY;
    private final String terrain;
    private PlatformMotion motion;
    private DodgeAction dodge;
    private PlatformCombat combatInputs;
    private DungeonEncounter encounter;
    private R5SceneArt baseScene;
    private String weaponSchool;
    private int hero, family, enemyType, nextTrail, dashTicks, hitstopTicks, testLevel = 1, pendingSkill = -1, lastFacing;
    private float speedScale;
    private float accumulator, poseTime, dustTime, dustX, dustY, guardEffect, muzzleTime, defeatTime;
    private boolean parried, reduceShake, reduceFlash;
    private float shakeTime, shakeStrength;
    private boolean showCollision, jumpPending, dropPending, dashPending, primaryPending, secondaryPending, reloadPending;
    private String pose;

    public PlatformerView(BitmapFont font, Texture pixel) {
        this.font = font;
        this.pixel = pixel;
        JsonReader reader = new JsonReader();
        baseData = reader.parse(Gdx.files.internal("exploration/scenes.json"));
        actions = baseData.require("actions");
        layout = reader.parse(Gdx.files.internal("r521/layouts.json")).require("scenes").require("dungeon_entry");
        terrain = layout.getString("terrainSet");
        background = art.background(layout.getString("background"));
        float[] extent = layout.require("worldSize").asFloatArray();
        float[] spawn = layout.require("playerSpawn").require("foot").asFloatArray();
        spawnX = spawn[0];
        spawnY = spawn[1];
        JsonValue platforms = layout.require("platforms");
        surfaces = new PlatformWorld.Surface[platforms.size];
        int index = 0;
        for (JsonValue platform : platforms) {
            float[] rect = platform.require("rect").asFloatArray();
            surfaces[index++] = new PlatformWorld.Surface(rect[0], platform.getFloat("surfaceY"), rect[2],
                rect[3], "oneWay".equals(platform.getString("collision")));
        }
        JsonValue props = layout.require("props");
        int obstacleCount = 0;
        for (JsonValue prop : props) if ("dungeon.container".equals(prop.getString("asset"))) obstacleCount++;
        obstacles = new PlatformWorld.Surface[obstacleCount];
        index = 0;
        for (JsonValue prop : props) {
            if (!"dungeon.container".equals(prop.getString("asset"))) continue;
            JsonValue foot = prop.require("foot");
            float width = "barrel_1".equals(prop.getString("id")) ? 22 : 27;
            obstacles[index++] = new PlatformWorld.Surface(foot.getFloat(0) - width / 2, foot.getFloat(1) - 27,
                width, 27, false);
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
        enemyHealth = new int[spawns.size];
        enemyX = new float[spawns.size];
        enemyMotionTime = new float[spawns.size];
        hitX = new float[spawns.size];
        hitY = new float[spawns.size];
        hitTime = new float[spawns.size];
        index = 0;
        for (JsonValue enemy : spawns) enemyFeet[index++] = enemy.require("foot").asFloatArray();
        reset();
    }

    public void reset() {
        JsonValue heroData = baseArt.manifest().require("heroes").get(hero);
        JsonValue stats = heroData.require("stats");
        String nativeSchool = heroData.require("weapon").getString("weaponSchool");
        weaponSchool = family == 0 ? nativeSchool : FAMILIES[family];
        encounter = ExplorationView.readCombat(baseData, enemyFeet, heroData, nativeSchool);
        if (enemyType != 0) {
            String asset = "enemy." + ENEMIES[enemyType];
            JsonValue definition = baseArt.manifest().require("campaign").require("enemies").require(asset);
            encounter.activateEnemies(new DungeonEncounter.Rat[] {
                ExplorationView.readEnemy(definition, enemyFeet[0][0], enemyFeet[0][1], encounter)
            });
        }
        if (family != 0) {
            JsonValue profile = baseArt.manifest().require("campaign").require("sharedProfiles").require("shared." + weaponSchool);
            ExplorationView.configureSharedWeapon(encounter, profile, stats);
        }
        if (baseScene != null) baseScene.dispose();
        baseScene = new R5SceneArt(baseArt, (int) world.height, heroData.getString("id"));
        speedScale = 1 + stats.getFloat("moveSpeedPct", 0) / 100;
        JsonValue stamina = actions.require("stamina"), rule = actions.require("dodge");
        dodge = new DodgeAction(stats.getFloat("maxStamina"), stamina.getFloat("regenPerSec"),
            stamina.getFloat("regenDelayMs") / 1000, rule.getFloat("staminaCost"), PlatformMotion.DASH_SECONDS,
            actions.getFloat("explorationDodgeCooldownSeconds"), rule.getFloat("startsAtMs") / 1000,
            rule.getFloat("invulnerabilityMs") / 1000);
        motion = new PlatformMotion(world, dodge, spawnX, spawnY);
        JsonValue abilities = heroData.require("abilities");
        ClassSkill[] skills = new ClassSkill[abilities.size];
        int skillIndex = 0;
        for (JsonValue skill : abilities) skills[skillIndex++] = new ClassSkill(skill);
        combatInputs = new PlatformCombat(world, motion, encounter, dodge, skills, stats.getFloat("maxEmber"));
        camera.reset(world, spawnX, spawnY);
        accumulator = poseTime = defeatTime = 0;
        hitstopTicks = 0;
        shakeTime = 1;
        dustTime = guardEffect = muzzleTime = 1;
        jumpPending = dropPending = dashPending = false;
        primaryPending = secondaryPending = reloadPending = false;
        pendingSkill = -1;
        pose = "idle";
        nextTrail = dashTicks = 0;
        lastFacing = motion.facing();
        for (int i = 0; i < TRAIL_FRAMES; i++) trailAge[i] = 1;
        for (int i = 0; i < hitTime.length; i++) {
            enemyX[i] = enemyFeet[i][0];
            enemyMotionTime[i] = hitTime[i] = 1;
        }
    }

    public void resize(int width, int height) { viewport.update(width, height, true); }
    public boolean controlsOpen() { return controls.open(); }

    public void render(SpriteBatch batch, float dt) {
        boolean configuring = controls.update();
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F4)) showCollision = !showCollision;
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            hero = (hero + 1) % HEROES.length;
            reset();
        }
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F6)) {
            family = (family + 1) % FAMILIES.length;
            reset();
        }
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F7)) reset();
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F8)) reduceShake = !reduceShake;
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F9)) reduceFlash = !reduceFlash;
        if (!configuring && Gdx.input.isKeyJustPressed(Input.Keys.F10)) {
            enemyType = (enemyType + 1) % ENEMIES.length;
            reset();
        }
        audio.update(dt);
        if (!configuring) advance(dt);
        float fraction = hitstopTicks > 0 ? 1 : accumulator / STEP;
        viewport.apply();
        float cameraX = camera.renderX(fraction), cameraY = camera.renderY(fraction);
        float shake = reduceShake ? 0 : Math.max(0, 1 - shakeTime / 0.09f) * shakeStrength;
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
        drawHud(batch);
        if (controls.open()) controls.draw(batch, font, pixel);
        batch.end();
    }

    private void advance(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.L)) testLevel = testLevel == 1 ? 3 : testLevel == 3 ? 7 : 1;
        int horizontal = controls.axis(Action.LEFT, Action.RIGHT);
        int climb = controls.axis(Action.UP, Action.DOWN);
        boolean jumpHeld = controls.held(Action.JUMP);
        if (controls.pressed(Action.JUMP)) {
            if (climb > 0) dropPending = true;
            else jumpPending = true;
        }
        dashPending |= controls.pressed(Action.DASH);
        primaryPending |= controls.pressed(Action.PRIMARY) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        secondaryPending |= controls.pressed(Action.SECONDARY) || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        reloadPending |= controls.pressed(Action.RELOAD);
        if (controls.pressed(Action.SKILL_ONE)) pendingSkill = 0;
        if (controls.pressed(Action.SKILL_TWO)) pendingSkill = 1;
        boolean secondaryHeld = controls.held(Action.SECONDARY) || Gdx.input.isButtonPressed(Input.Buttons.RIGHT);
        boolean guard = controls.held(Action.GUARD);
        accumulator += dt;
        while (accumulator >= STEP) {
            if (hitstopTicks > 0) hitstopTicks--;
            else tick(horizontal, climb, jumpHeld, secondaryHeld, guard);
            shakeTime += STEP;
            accumulator -= STEP;
        }
    }

    private void tick(int horizontal, int climb, boolean jumpHeld, boolean secondaryHeld, boolean guard) {
        if (encounter.health() > 0) {
            if (pendingSkill >= 0 && !motion.climbing()) combatInputs.skills().request(pendingSkill, testLevel, weaponSchool);
            boolean casting = combatInputs.skills().casting() != null;
            boolean locked = encounter.actionLocked() || casting;
            if (casting) {
                horizontal = climb = 0;
                jumpPending = dropPending = false;
            }
            motion.step(horizontal, climb, jumpPending, jumpHeld, dropPending, dashPending && !locked,
                speedScale * encounter.movementFactor() * (guard ? 0.36f : locked ? 0.63f : 1));
        }
        jumpPending = dropPending = dashPending = false;
        pendingSkill = -1;
        camera.step(world, motion.x(), motion.y(), motion.velocityX());
        dustTime += STEP;
        if (encounter.health() == 0) defeatTime += STEP;
        guardEffect += STEP;
        muzzleTime += STEP;
        for (int i = 0; i < TRAIL_FRAMES; i++) trailAge[i] += STEP;
        if (motion.dodgeResult() == DodgeAction.Result.STARTED && encounter.health() > 0) {
            dashTicks = 0;
            audio.play("combat.dodge");
        }
        if (dodge.active() && dashTicks++ % 4 == 0) {
            trailX[nextTrail] = motion.renderX(0);
            trailY[nextTrail] = motion.renderY(0);
            trailFacing[nextTrail] = motion.facing();
            trailAge[nextTrail] = 0;
            trailPose[nextTrail] = Math.max(0, dodge.elapsed() - STEP);
            trailAir[nextTrail] = motion.airDash();
            nextTrail = (nextTrail + 1) % TRAIL_FRAMES;
        }
        if (motion.landed() || (motion.grounded() && (motion.dodgeResult() == DodgeAction.Result.STARTED
            || Math.abs(motion.velocityX()) > 180 && dustTime > 0.22f))) {
            dustTime = 0;
            dustX = motion.x();
            dustY = motion.y();
        }
        updateCombat(secondaryHeld, guard);
        String next = motionPose();
        float animationStep = motion.climbing() && climb == 0 ? 0 : STEP;
        poseTime = next.equals(pose) ? poseTime + animationStep : 0;
        pose = next;
        lastFacing = motion.facing();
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
        for (int i = 0; i < rats.length; i++) {
            enemyHealth[i] = rats[i].hp;
            hitTime[i] += STEP;
        }
        int before = encounter.health();
        combatInputs.step(motion, dodge, primaryPending && !motion.climbing(), secondaryPending && !motion.climbing(),
            secondaryHeld, guard && !motion.climbing(), reloadPending);
        primaryPending = secondaryPending = reloadPending = false;
        if (before == 0) return;
        if (encounter.enemyWarning() != null) audio.play(encounter.enemyWarning() + ".telegraph");
        if (encounter.enemyImpact() != null) audio.play(encounter.enemyImpact() + ".active");
        if (encounter.projectileFired()) {
            muzzleTime = 0;
            String cue = "firearm".equals(weaponSchool) ? "gun" : "alchemy".equals(weaponSchool) ? "flask" : weaponSchool;
            audio.play("combat.cast." + cue);
        }
        if (encounter.reloadCommitted()) audio.play("combat.reload");
        ClassSkill skill = combatInputs.skills().committed();
        if (skill != null) audio.play(skill.id);
        if (encounter.parryHit() || encounter.blockCommitted()) {
            guardEffect = 0;
            parried = encounter.parryHit();
            audio.play(encounter.parryHit() ? "combat.parry" : "combat.guard");
        } else if (encounter.health() < before) audio.play(encounter.health() == 0 ? "death.commit" : "combat.hurt");
        for (int i = 0; i < rats.length; i++) {
            DungeonEncounter.Rat rat = rats[i];
            enemyMotionTime[i] = rat.x == enemyX[i] ? 0 : enemyMotionTime[i] + STEP;
            enemyX[i] = rat.x;
            if (rat.hp < enemyHealth[i]) {
                hitTime[i] = 0;
                hitX[i] = rat.x;
                hitY[i] = rat.y;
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
        float scale = Math.max((WIDTH + 120f) / background.getWidth(), (HEIGHT + 64f) / background.getHeight());
        float parallaxX = (cameraX - world.width / 2) * 0.19f;
        float parallaxY = (cameraY - world.height / 2) * 0.18f;
        batch.draw(background, cameraX - background.getWidth() * scale / 2 - parallaxX,
            world.height - cameraY - background.getHeight() * scale / 2 + parallaxY,
            background.getWidth() * scale, background.getHeight() * scale);
        for (PlatformWorld.Surface surface : surfaces) drawSurface(batch, surface);
        R521Assets.Frame ladderTile = art.tile(terrain, "ladder");
        for (PlatformWorld.Ladder ladder : ladders) {
            int segments = (int) Math.ceil((ladder.bottom - ladder.top) / 54);
            float length = (ladder.bottom - ladder.top) / segments;
            for (int i = 0; i < segments; i++) {
                ladderTile.ladderAt(batch, ladder.x, world.height - ladder.top - length * i, ladder.halfWidth * 2, length);
            }
        }
        for (JsonValue prop : layout.require("props")) {
            JsonValue foot = prop.require("foot");
            String id = prop.getString("asset");
            String cell = "item.lore".equals(id) ? "journal"
                : "barrel_1".equals(prop.getString("id")) ? "barrel_closed" : "crate_closed";
            R5Assets.Frame frame = baseArt.cell(id, cell);
            frame.drawAt(batch, foot.getFloat(0), world.height - foot.getFloat(1), frame.scaleForHeight(32), false);
        }
        batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        debug.setProjectionMatrix(viewport.getCamera().combined);
        debug.begin(ShapeRenderer.ShapeType.Filled);
        for (DungeonEncounter.Rat enemy : encounter.rats()) CombatWarnings.draw(debug, enemy, world.height);
        debug.end();
        batch.begin();
        drawEnemies(batch);
        baseScene.gadgets(batch, combatInputs.skills());
        for (DungeonEncounter.Projectile shot : encounter.projectiles()) {
            baseScene.projectile(batch, weaponSchool, shot.x, shot.y - 8, shot.dx);
        }
        if (dustTime < 0.2f) art.drawClip(batch, "r52.vfx_impact", "dust", dustTime, 0.2f,
            dustX, world.height - dustY, 66, motion.facing());
        for (int i = 0; i < TRAIL_FRAMES; i++) {
            int slot = (i + nextTrail) % TRAIL_FRAMES;
            if (trailAge[slot] >= 0.13f) continue;
            batch.setColor(0.63f, 0.78f, 1, 0.40f * (1 - trailAge[slot] / 0.13f));
            drawHero(batch, trailAir[slot] ? "dash_air" : "dash_ground", trailPose[slot], trailX[slot],
                trailY[slot], trailFacing[slot]);
        }
        batch.setColor(Color.WHITE);
        float x = motion.renderX(fraction), y = motion.renderY(fraction);
        if (!drawCombatHero(batch, x, y)) drawHero(batch, pose, dodge.active() ? dodge.elapsed() : poseTime, x, y, motion.facing());
        if (dodge.active() && encounter.health() > 0) {
            batch.setColor(1, 1, 1, reduceFlash ? 0.32f : 0.73f);
            art.drawClip(batch, "r52.dashfx", HEROES[hero] + "_dash", dodge.elapsed(), PlatformMotion.DASH_SECONDS,
                x - motion.facing() * 38, world.height - y + 22, 90, motion.facing());
            batch.setColor(Color.WHITE);
        }
        if (guardEffect < 0.18f) {
            if (reduceFlash) batch.setColor(1, 1, 1, 0.38f);
            art.drawClip(batch, "r52.vfx_impact", parried ? "parry" : "armored_sparks", guardEffect, 0.18f,
                x + motion.facing() * 20, world.height - y + 42, 75, motion.facing());
            batch.setColor(Color.WHITE);
        }
        if (muzzleTime < 0.16f) {
            String release = "firearm".equals(weaponSchool) ? "muzzle"
                : "magic".equals(weaponSchool) ? "glyph_cast" : "alchemy".equals(weaponSchool) ? "bomb" : null;
            if (release != null) {
                if (reduceFlash) batch.setColor(1, 1, 1, 0.38f);
                int facing = encounter.actionFacing();
                art.drawClip(batch, "r52.vfx_elements", release, muzzleTime, 0.16f,
                    x + facing * 22, world.height - y + 29, 58, facing);
                batch.setColor(Color.WHITE);
            }
        }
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

    private void drawEnemies(SpriteBatch batch) {
        DungeonEncounter.Rat[] rats = encounter.rats();
        String enemy = ENEMIES[enemyType];
        float height = ENEMY_HEIGHT[enemyType];
        for (int i = 0; i < rats.length; i++) {
            DungeonEncounter.Rat rat = rats[i];
            String action = rat.hp == 0 ? "defeat" : rat.hurt > 0 || rat.stagger > 0 ? "hurt"
                : rat.phaseTransition > 0 ? "phase_transition" : enemyType >= 5 && rat.windup > 0 ? "telegraph"
                    : rat.windup > 0 || rat.recovery > 0 ? "attack" : enemyMotionTime[i] == 0 && enemyType != 0 ? "idle" : "move";
            float time = "defeat".equals(action) ? rat.defeat : "hurt".equals(action) ? hitTime[i]
                : "phase_transition".equals(action) ? 0.45f - rat.phaseTransition
                : "telegraph".equals(action) ? rat.warningDuration - rat.windup
                : "attack".equals(action) ? enemyType >= 5 ? rat.attack.recovery - rat.recovery
                    : rat.warningDuration - rat.windup + (rat.recovery > 0 ? rat.attack.recovery - rat.recovery : 0)
                    : enemyMotionTime[i];
            float duration = "attack".equals(action) ? enemyType >= 5 ? 0.35f : rat.warningDuration + 0.12f
                : "telegraph".equals(action) ? rat.warningDuration : "phase_transition".equals(action) ? 0.45f : 0;
            JsonValue binding = art.enemyBinding(enemy, action);
            baseScene.shadow(batch, rat.x, rat.y, height * 0.94f, height * 0.24f);
            if (binding.has("asset")) {
                art.drawClip(batch, binding.getString("asset"), binding.getString("clip"), time, duration,
                    rat.x, world.height - rat.y, height, rat.facing);
            } else {
                baseScene.enemy(batch, binding.getString("group"), binding.getString("action"),
                    rat.x, rat.y, rat.facing, Math.min(time / 0.65f, 1), (int) (time * 10));
            }
            if (hitTime[i] < 0.22f) {
                String effect = "hammer".equals(weaponSchool) ? "hammer_impact" : "armored_sparks";
                if (reduceFlash) batch.setColor(1, 1, 1, 0.38f);
                art.drawClip(batch, "r52.vfx_impact", effect, hitTime[i], 0.22f, hitX[i], world.height - hitY[i] + 12,
                    72, encounter.actionFacing());
                batch.setColor(Color.WHITE);
            }
        }
    }

    private boolean drawCombatHero(SpriteBatch batch, float x, float y) {
        if (dodge.active() && encounter.health() > 0) return false;
        ClassActions skills = combatInputs.skills();
        if (skills.casting() != null && family == 0 && encounter.health() > 0) {
            baseScene.hero(batch, weaponSchool, skills.casting().id, x, y, motion.facing(), skills.progress(), 0);
            return true;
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

        int facing = encounter.actionLocked() || encounter.guarding() ? encounter.actionFacing() : motion.facing();
        if (family == 0 && "attack".equals(action)) {
            String clip = combatInputs.airborne()
                ? hero < 2 && combatInputs.descending() ? "descending_attack" : "air_attack"
                : "combo_" + Math.max(1, combatInputs.combo());
            art.drawClip(batch, "r52.combat_" + HEROES[hero], clip, time, duration,
                x, world.height - y, art.heroHeight(), facing);
        } else if (family != 0) {
            String binding = "attack".equals(action) ? combatInputs.airborne() ? "air_attack" : "primary_attack"
                : action.startsWith("heavy") ? "secondary"
                : "defeat".equals(action) || "hurt".equals(action) ? action : "guard_parry_sequence";
            if ("heavy_prepare".equals(action)) time = Math.min(time, duration * 0.40f);
            drawHero(batch, binding, time, duration, x, y, facing);
        } else {
            baseScene.hero(batch, weaponSchool, action, x, y, facing, Math.min(1, time / duration), (int) (time * 10));
        }
        return true;
    }

    private void drawSurface(SpriteBatch batch, PlatformWorld.Surface surface) {
        int tiles = Math.max(1, (int) Math.ceil((surface.right - surface.left) / (surface.oneWay ? 108 : 151)));
        float tileWidth = (surface.right - surface.left) / tiles;
        for (int i = 0; i < tiles; i++) {
            String tile = !surface.oneWay ? "solid_block" : tiles == 1 ? "one_way"
                : i == 0 ? "platform_left" : i == tiles - 1 ? "platform_right" : "platform_middle";
            art.tile(terrain, tile).tileAt(batch, surface.left + i * tileWidth, world.height - surface.top,
                tileWidth, surface.bottom - surface.top);
        }
    }

    private void drawHero(SpriteBatch batch, String action, float time, float x, float y, int facing) {
        drawHero(batch, action, time, action.startsWith("dash") ? PlatformMotion.DASH_SECONDS : 0, x, y, facing);
    }

    private void drawHero(SpriteBatch batch, String action, float time, float duration, float x, float y, int facing) {
        String id = HEROES[hero], asset, clip;
        if ("land".equals(action)) {
            action = "fall_land";
            duration = 0.3f;
            time = 0.16f + Math.min(0.13f, time);
        } else if ("fall_land".equals(action)) {
            duration = 0.3f;
            time = Math.min(0.14f, time);
        }
        if (family != 0) {
            JsonValue binding = art.sharedBinding(id, FAMILIES[family], action);
            asset = binding.getString("asset");
            clip = binding.getString("clip");
        } else if ("idle".equals(action)) {
            String group = "hero." + id + "/native";
            JsonValue idle = baseArt.action(group, "idle");
            int frame = (int) (time * 7) % idle.require("frames").size;
            R5Assets.Frame first = baseArt.frame(idle, 0);
            baseArt.frame(idle, frame).drawAt(batch, x, world.height - y, first.scaleForHeight(art.heroHeight()),
                baseArt.flipped(group, facing));
            return;
        } else if ("run".equals(action) || "walk".equals(action)) {
            asset = RUN_SETS[hero];
            clip = action;
        } else if ("turn".equals(action)) {
            asset = "r52.combat_" + id;
            clip = "turn";
            duration = 0.093f;
        } else if (action.startsWith("dash")) {
            asset = "r52.polish_" + id;
            clip = action + "_refined";
        } else {
            asset = "r52." + id;
            clip = "jump_launch".equals(action) ? "jump_launch_rise" : action;
        }
        art.drawClip(batch, asset, clip, time, duration, x, world.height - y, art.heroHeight(), facing);
    }

    private void drawHud(SpriteBatch batch) {
        batch.setColor(0.09f, 0.07f, 0.065f, 0.93f);
        batch.draw(pixel, 18, 449, 451, 73);
        batch.setColor(0.64f, 0.43f, 0.24f, 1);
        batch.draw(pixel, 18, 449, 451, 2);
        batch.setColor(0.41f, 0.65f, 0.48f, 1);
        batch.draw(pixel, 30, 463, 180 * dodge.staminaFraction(), 5);
        batch.setColor(Color.WHITE);
        font.setColor(Color.valueOf("ffe0b2"));
        font.draw(batch, "Lối vào Hầm ngục  ·  Phòng thử R5.2.1", 30, 510);
        font.setColor(Color.WHITE);
        font.draw(batch, NAMES[hero] + "  /  " + WEAPONS[family], 30, 488);
        font.draw(batch, "HP " + encounter.health() + "/" + encounter.maxHealth() + "   Thể lực " + Math.round(dodge.stamina())
            + (encounter.magazineCapacity() > 0 ? "   Đạn " + encounter.ammunition() : ""), 225, 477);
        batch.setColor(0.07f, 0.065f, 0.06f, 0.9f);
        batch.draw(pixel, 16, 9, 635, 84);
        batch.setColor(Color.WHITE);
        font.draw(batch, controls.label(Action.LEFT) + "/" + controls.label(Action.RIGHT) + " Chạy   "
            + controls.label(Action.JUMP) + " Nhảy   " + controls.label(Action.UP) + "/" + controls.label(Action.DOWN) + " Thang   "
            + controls.label(Action.DOWN) + "+" + controls.label(Action.JUMP) + " Rơi   " + controls.label(Action.DASH) + " Lướt", 23, 86);
        font.draw(batch, controls.label(Action.PRIMARY) + " Đánh   " + controls.label(Action.SECONDARY) + " Tích lực   "
            + controls.label(Action.GUARD) + " Đỡ   " + controls.label(Action.RELOAD) + " Nạp   Chuột trái/phải Đánh/tích lực", 23, 65);
        font.draw(batch, controls.label(Action.SKILL_ONE) + "/" + controls.label(Action.SKILL_TWO) + " Kỹ năng   L Cấp mở khóa thử " + testLevel
            + "   Ember " + Math.round(combatInputs.skills().ember()), 23, 44);
        font.draw(batch, "Tab Đổi phím   F4 Va chạm   F5 Lớp   F6 Vũ khí   F7 Đặt lại   Esc Về menu", 23, 24);
        font.draw(batch, "F8 Rung " + (reduceShake ? "tắt" : "bật") + "   F9 Chớp " + (reduceFlash ? "giảm" : "bật"), 720, 42);
        font.draw(batch, "F10 Địch   " + ENEMIES[enemyType].replace('_', ' '), 720, 24);
        if (showCollision) font.draw(batch, Gdx.graphics.getFramesPerSecond() + " FPS  ·  " + pose
            + "  ·  " + Math.round(motion.velocityX()) + " px/s", 680, 510);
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
        debug.setColor(Color.SALMON);
        for (DungeonEncounter.Rat rat : encounter.rats()) {
            if (rat.hp > 0) debug.rect(rat.x - 7, world.height - rat.y, 14, 20);
        }
        debug.end();
    }

    @Override
    public void dispose() {
        debug.dispose();
        audio.dispose();
        baseScene.dispose();
        art.dispose();
        baseArt.dispose();
    }
}
