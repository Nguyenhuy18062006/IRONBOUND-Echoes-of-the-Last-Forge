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
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.ui.R5Hud;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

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
    private final ShapeRenderer warnings;
    private final String weaponSchool, heroId;
    private final int startingGold, deathPenalty;
    private float accumulator, animationTime, sceneTime, defeatTime;
    private String lastAnimation = "";
    private boolean pendingDodge, pendingAttack, pendingCharge;
    private boolean pendingReload;
    private boolean audioEnabled = true;
    private OpeningTutorial tutorial;
    private int gold, deathLoss;
    private boolean saveDirty;

    public ExplorationView(Texture pixel, R5Assets assets, R5Audio sceneAudio, JsonValue hero) {
        this.pixel = pixel;
        this.sceneAudio = sceneAudio;
        JsonValue data = new JsonReader().parse(Gdx.files.internal("exploration/scenes.json"));
        JsonValue render = data.get("render");
        width = render.getInt("logicalWidth");
        height = render.getInt("logicalHeight");
        viewport = new FitViewport(width, height);
        for (JsonValue asset : data.get("assets")) art.put(asset.name, new Art(asset, assets == null));
        heroId = hero == null ? "hero.smith" : hero.getString("id");
        JsonValue campaign = assets == null ? null : assets.manifest().require("campaign");
        missionCatalog = campaign == null ? null : campaign.require("missions");
        warnings = campaign == null ? null : new ShapeRenderer();
        startingGold = campaign == null ? 0 : campaign.getInt("startingGold");
        deathPenalty = campaign == null ? 0 : campaign.require("death").require("penalty").getInt("coinLossPercent");
        weaponSchool = hero == null ? "hammer" : hero.require("weapon").getString("weaponSchool");
        sceneArt = assets == null ? null : new R5SceneArt(assets, height, heroId);
        hud = assets == null ? null : new R5Hud(assets, pixel, heroId);

        Map<String, Exploration.Room> rooms = new HashMap<>();
        JsonValue scenes = campaign == null ? data.get("scenes") : campaign.require("rooms");
        JsonValue spawns = null;
        for (JsonValue scene : scenes) {
            Exploration.Room room = readRoom(scene);
            rooms.put(room.id, room);
            if (sceneArt != null) sceneArt.preload(room);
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
            interactionFlags.put("activate_secret", "secret_lever_active");
            interactionFlags.put("collect_ember", "jailer_defeated_and_ember_collected");
            interactionFlags.put("open_lore_chest", null);
        }
        int maxVisible = 0;
        for (JsonValue scene : scenes) {
            Exploration.Room room = rooms.get(scene.getString("id"));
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
        visibleRats = new DungeonEncounter.Rat[maxVisible];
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
            result[index++] = new EnemyAttack(attack.getString("id"), shape, attack.getInt("rawDamage"),
                attack.getFloat("telegraphMs") / 1000, "enemy.rat".equals(asset) ? encounter.attackRecovery() : attack.getFloat("recoveryMs") / 1000,
                range, zone.getFloat("widthPx", 0), zone.getFloat("angleDeg", 0), zone.getFloat("innerRadiusPx", 0),
                "telegraphed_target".equals(zone.getString("origin")), "blockable".equals(attack.getString("guardRule")));
        }
        return new DungeonEncounter.Rat(asset, x, y, profile.getInt("maxHp"), profile.getInt("defense"),
            profile.getFloat("moveSpeedPxPerSec"), result, encounter.attackLead());
    }

    private static LevelProgression readProgression(JsonValue levels) {
        LevelProgression.Level[] table = new LevelProgression.Level[levels.size];
        int index = 0;
        for (JsonValue level : levels) {
            JsonValue bonus = level.get("bonusStats");
            table[index++] = new LevelProgression.Level(level.getInt("level"), level.getInt("totalXpRequired"),
                bonus.getInt("maxHp"), bonus.getInt("maxStamina"), bonus.getInt("attack"), bonus.getInt("defense"));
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
        return new Exploration.Prop(prop.getString("id"), prop.getString("asset"), prop.getString("cell", null),
            prop.getString("interaction", null), x, y, collision, afterClear);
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
        deathLoss = 0;
        saveDirty = false;
        accumulator = animationTime = sceneTime = defeatTime = 0;
        pendingDodge = pendingAttack = pendingCharge = false;
        pendingReload = false;
        setCampAudio(true);
    }

    public void stop() {
        if (sceneAudio == null) setCampAudio(false);
        else sceneAudio.scene("camp", false);
    }

    public void resume() {
        setCampAudio("camp".equals(exploration.room.id));
    }

    public void rememberOpening(String introFlag, String awakeningFlag) {
        exploration.remember(introFlag);
        exploration.remember(awakeningFlag);
    }

    public boolean needsJailerMemory() {
        return exploration.hasFlag("jailer_defeated_and_ember_collected") && !exploration.hasFlag("memory_1_seen");
    }

    public void remember(String flag) { exploration.remember(flag); }

    public CampaignSave snapshot() {
        return exploration.snapshot(heroId, gold, deathLoss, tutorial.stage());
    }

    public void restore(CampaignSave save) {
        begin();
        exploration.restore(save);
        tutorial.restore(save.tutorialStage);
        gold = save.gold;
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
        if (sceneAudio != null) {
            sceneAudio.scene(camp ? "camp" : "chapter_I", true);
            return;
        }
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

    public void render(SpriteBatch batch, float dt, float dx, float dy) {
        sceneTime += dt;
        if (tutorial != null && !dead() && Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            tutorial.skip();
            saveDirty = true;
        }
        pendingDodge |= Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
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
            DungeonEncounter encounter = exploration.combat;
            int health = encounter.health();
            int xp = exploration.progression.experience();
            int defeated = encounter.defeatedCount();
            int lesson = tutorial == null ? -1 : tutorial.stage();
            float previousX = exploration.x, previousY = exploration.y;
            if (pendingReload && exploration.inDungeon()) encounter.tryReload(exploration.dodge);
            exploration.step(STEP, dx, dy, pendingDodge, pendingAttack, pendingCharge, chargeHeld, guardHeld);
            if (tutorial != null) tutorial.step(exploration, previousX, previousY);
            if (tutorial != null && (lesson != tutorial.stage() || xp != exploration.progression.experience()
                || health != encounter.health() || defeated != encounter.defeatedCount()
                || encounter.projectileFired() || encounter.reloadCommitted())) saveDirty = true;
            if (!wasDodging && exploration.dodge.active()) play("combat.dodge");
            if (exploration.inDungeon() && health > 0) {
                if (encounter.hammerHit()) {
                    if ("hammer".equals(weaponSchool)) play("combat.hit.hammer");
                    else if ("blade".equals(weaponSchool)) play("combat.attack.sword");
                    else if ("alchemy".equals(weaponSchool)) play("combat.hit.flask");
                }
                if (encounter.projectileFired()) play("firearm".equals(weaponSchool) ? "combat.cast.gun" : "combat.cast.flask");
                if (encounter.reloadCommitted()) play("combat.reload");
                if (sceneAudio == null && encounter.ratContact()) play("rat.lunge");
                else if (sceneAudio != null) {
                    if (encounter.enemyImpact() != null) play(encounter.enemyImpact() + ".active");
                    if (encounter.enemyWarning() != null) play(encounter.enemyWarning() + ".telegraph");
                }
                if (encounter.parryHit()) play("combat.parry");
                if (encounter.health() == 0) {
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
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Exploration.Room previous = exploration.room;
            boolean interacted = exploration.interact();
            if (previous != exploration.room) setCampAudio("camp".equals(exploration.room.id));
            if (tutorial != null && interacted) saveDirty = true;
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
            for (DungeonEncounter.Projectile projectile : exploration.combat.projectiles()) {
                sceneArt.projectile(batch, "alchemy".equals(weaponSchool), projectile.x, projectile.y, projectile.dx);
            }
        }
        if (sceneArt != null) sceneArt.foreground(batch, exploration.room.id);
        drawHud(batch);
        batch.end();
    }

    private void drawPlayer(SpriteBatch batch, String animation) {
        DungeonEncounter encounter = exploration.combat;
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
        if (sceneArt != null && encounter.reloading() && !exploration.dodge.active() && !encounter.hurt()) {
            sceneArt.hero(batch, "reload", exploration.x, exploration.y, exploration.facing, encounter.reloadProgress(), 0);
            return;
        }
        if (exploration.dodge.active()) {
            drawClip(batch, art.get("vfx.combat"), "dodge_dust", exploration.dodge.elapsed(),
                exploration.x - exploration.facing * 7, exploration.y, exploration.facing < 0);
        }
        if (encounter.hurt()) batch.setColor(1, 0.64f, 0.56f, 1);
        if (sceneArt == null) {
            drawClip(batch, sprite, animation, time, exploration.x, exploration.y, exploration.facing < 0);
        } else {
            JsonValue clip = sprite.animations.get(animation);
            float progress = time / duration(clip);
            sceneArt.hero(batch, animation, exploration.x, exploration.y, exploration.facing, progress,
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
        for (int i = 0; i < count; i++) {
            DungeonEncounter.Rat enemy = visibleRats[i];
            if (enemy.windup <= 0 || enemy.hp == 0) continue;
            EnemyAttack attack = enemy.attack;
            float x = enemy.zoneX, y = height - enemy.zoneY;
            float angle = -(float) Math.toDegrees(Math.atan2(enemy.aimY, enemy.aimX));
            float opacity = 0.28f + 0.24f * (1 - enemy.windup / attack.windup);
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
        Art sprite = art.get("enemy.rat");
        String animation = "move";
        float elapsed = sceneTime;
        if (rat.hp == 0) {
            animation = "defeat";
            elapsed = rat.defeat;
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
                progress = rat.windup > 0 ? 0.5f * (1 - rat.windup / rat.attack.windup)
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
                : (camp ? "Hãy nhận nhiệm vụ từ thợ trưởng." : "Đường vào hành lang đang khóa.");
        }
        if (encounter.health() == 0) hint = "Bạn đã gục. Nhấn Esc để tạm dừng.";
        else if (!camp && encounter.counterReady()) hint = "Đỡ đúng nhịp. Nhấn F để phản đòn.";
        if (hud != null) {
            JsonValue mission = missionCatalog.require(exploration.room.id);
            Exploration.Prop prop = exploration.nearbyObjective();
            if (prop != null && !dead()) hint = "E — " + interactionLabel(mission, prop);
            if (hint.isEmpty()) hint = tutorial.hint(exploration.inDungeon(), weaponSchool);
            String title = mission.getString("titleVi");
            String objective = questObjective(mission);
            hud.draw(batch, font, width, height, encounter.health(), encounter.maxHealth(), exploration.dodge.stamina(),
                exploration.dodge.maxStamina(), exploration.progression, title, objective, hint,
                encounter.ammunition(), encounter.magazineCapacity());
            for (DungeonEncounter.Rat enemy : encounter.rats()) {
                if ("enemy.jailer".equals(enemy.assetId) && enemy.hp > 0) {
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
        panel(batch, 10, 9, width - 20, 30);
        font.draw(batch, hint, 20, 32);
    }

    private String questObjective(JsonValue mission) {
        for (JsonValue goal : mission.require("requiredObjectives")) {
            switch (goal.getString("kind")) {
                case "canonical_flag":
                    if (!exploration.hasFlag(goal.getString("flag"))) return goal.getString("labelVi");
                    break;
                case "clear_scene_enemies":
                    if (!exploration.combat.cleared()) return goal.getString("labelVi");
                    break;
                case "prop_interaction":
                    for (Exploration.Prop prop : exploration.room.props) {
                        if (prop.id.equals(goal.getString("propId")) && !exploration.isClaimed(prop)) return goal.getString("labelVi");
                    }
                    break;
                default: return goal.getString("labelVi");
            }
        }
        return "Đã hoàn thành mục tiêu.";
    }

    private static String interactionLabel(JsonValue mission, Exploration.Prop prop) {
        if ("collect_ember".equals(prop.interaction)) return "Thu Mảnh Tàn Lửa";
        for (JsonValue goal : mission.require("requiredObjectives")) {
            if (prop.id.equals(goal.getString("propId", ""))) return goal.getString("labelVi");
        }
        for (JsonValue goal : mission.require("optionalObjectives")) {
            if (prop.id.equals(goal.getString("propId", ""))) return goal.getString("labelVi");
        }
        return "Mở rương lấy chìa khóa";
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
