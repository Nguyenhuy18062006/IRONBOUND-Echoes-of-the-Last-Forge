package gearsmith.game.scene;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.RuneCast;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.save.CampaignSave;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Trạng thái khám phá với tọa độ chân theo quy ước gốc trên trái của manifest. */
public final class Exploration {
    private static final float SPEED = 110f;
    private static final float DODGE_DISTANCE = 128f;
    private float dodgeX, dodgeY, dodgeOriginX, dodgeOriginY, dodgeEndX, dodgeEndY;
    private int dodgeFacing;
    private DodgeAction.Result dodgeResult = DodgeAction.Result.NONE;
    private static final float TALK_RANGE = 28f;

    private final Map<String, Room> rooms;
    private final Set<String> flags = new HashSet<>();
    private final Set<String> claimed = new HashSet<>();
    private final Map<String, Integer> enemyXp, objectiveXp;
    private final Map<String, String> interactionFlags;
    private final String starterFlag;
    public Room room;
    public float x, y;
    public int facing;
    public boolean moving;
    public final DodgeAction dodge;
    public final DungeonEncounter combat;
    public final LevelProgression progression;
    private float movementScale;
    private float aimX, aimY;
    private String checkpoint;
    private String request;
    private String collectedInteraction;
    private boolean replay;
    private ClassSkill[] skills = new ClassSkill[0];
    private final float[] skillCooldowns = new float[2];
    private final ArrayList<Mine> mines = new ArrayList<>();
    private ClassSkill casting, committedSkill;
    private float castTime, mistTime, mistX, mistY, mistRadius;
    private int mistResistance;
    private float equippedThermalResistance;
    private float ember, emberMax, emberBase;

    public void configureSkills(ClassSkill[] definitions, float maximum) {
        skills = definitions;
        ember = emberMax = emberBase = maximum;
        Arrays.fill(skillCooldowns, 0);
    }

    public ClassSkill[] skills() { return skills; }
    public float skillCooldown(int index) { return skillCooldowns[index]; }
    public float ember() { return ember; }
    public float emberMax() { return emberMax; }
    void restoreEmber(float amount) { ember = Math.min(emberMax, ember + amount); }
    public ClassSkill casting() { return casting; }
    public ClassSkill committedSkill() { return committedSkill; }
    public float castProgress() { return Math.min(1, castTime / 0.39f); }

    void updateEmberCapacity(float base, boolean grantIncrease) {
        emberBase = base;
        float cap = emberBase + progression.current().emberBonus;
        if (grantIncrease) ember += Math.max(0, cap - emberMax);
        emberMax = cap;
        ember = Math.min(ember, cap);
    }

    void thermalResistance(float percent) { equippedThermalResistance = percent; }

    float[] savedSkillPools() { return new float[] {ember, skillCooldowns[0], skillCooldowns[1]}; }

    void loadSkillPools(float[] pools) {
        if (pools.length == 0) return;
        ember = Math.min(emberMax, pools[0]);
        skillCooldowns[0] = pools[1];
        skillCooldowns[1] = pools[2];
    }

    public void requestSkill(int slot, String school) {
        if (!inDungeon() || combat.cleared() || casting != null || dodge.active() || slot >= skills.length) return;
        ClassSkill skill = skills[slot];
        if (progression.current().number < skill.unlockLevel || skillCooldowns[slot] > 0
            || (skill.school != null && !skill.school.equals(school)) || !combat.canUse(skill)
            || ember < skill.ember || dodge.stamina() < skill.stamina) return;
        if (skill.action == ClassSkill.Action.MINE && mines.size() >= skill.mines) return;
        casting = skill;
        castTime = 0;
    }

    boolean castRune(RuneCast rune) {
        if (!inDungeon() || combat.cleared() || combat.health() <= 0 || dodge.active() || casting != null
            || combat.actionLocked() || combat.reloading() || !spendEmber(rune.ember)) return false;
        if (combat.castRune(rune, x, y, aimX, aimY, this::canOccupy) && combat.hammerHit() && !replay) rewardDefeatedEnemies();
        return true;
    }

    public Exploration(Map<String, Room> rooms, String starterFlag, DodgeAction dodge, DungeonEncounter combat,
                       LevelProgression progression, Map<String, Integer> enemyXp, Map<String, Integer> objectiveXp,
                       Map<String, String> interactionFlags, float movementScale) {
        this.rooms = rooms;
        this.starterFlag = starterFlag;
        this.dodge = dodge;
        this.combat = combat;
        combat.configureEmber(this::spendEmber);
        this.progression = progression;
        this.enemyXp = enemyXp;
        this.objectiveXp = objectiveXp;
        this.interactionFlags = interactionFlags;
        this.movementScale = movementScale;
        reset();
    }

    private boolean spendEmber(double amount) {
        if (ember < amount) return false;
        ember -= (float) amount;
        return true;
    }

    public void reset() {
        flags.clear();
        claimed.clear();
        facing = 1;
        aimX = 1;
        aimY = 0;
        dodge.reset();
        combat.reset();
        for (Room scene : rooms.values()) for (DungeonEncounter.Rat enemy : scene.enemies) enemy.reset();
        progression.reset();
        checkpoint = "camp";
        request = null;
        collectedInteraction = null;
        replay = false;
        Room camp = rooms.get("camp");
        enter(camp, camp.spawnX, camp.spawnY);
    }

    private void enter(Room destination, float spawnX, float spawnY) {
        casting = committedSkill = null;
        castTime = mistTime = 0;
        mines.clear();
        if ("camp".equals(destination.id)) checkpoint = destination.id;
        combat.activateEnemies(destination.enemies);
        room = destination;
        if (!replay) claimed.add("visit/" + room.id);
        x = spawnX;
        y = spawnY;
        moving = false;
    }

    public void step(float dt, float dx, float dy, boolean dodgePressed) {
        step(dt, dx, dy, dodgePressed, false, false, false, false);
    }

    public void step(float dt, float dx, float dy, boolean dodgePressed, boolean attackPressed,
                     boolean chargePressed, boolean chargeHeld, boolean guardHeld) {
        committedSkill = null;
        dodgeResult = DodgeAction.Result.NONE;
        if (combat.health() == 0) return;
        for (int i = 0; i < skillCooldowns.length; i++) skillCooldowns[i] = Math.max(0, skillCooldowns[i] - dt);
        mistTime = Math.max(0, mistTime - dt);
        if (casting != null) {
            if (dodgePressed) dodgeResult = DodgeAction.Result.BUSY;
            dx = dy = 0;
            dodgePressed = attackPressed = chargePressed = chargeHeld = guardHeld = false;
        }
        boolean inDungeon = inDungeon();
        boolean activeCombat = inDungeon || combat.practicing();
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (!dodge.active() && !combat.actionLocked() && length > 0) {
            aimX = dx / length;
            aimY = dy / length;
            if (dx != 0) facing = dx < 0 ? -1 : 1;
        }
        if (dodgePressed) {
            dodgeResult = combat.actionLocked() ? DodgeAction.Result.BUSY : dodge.request();
            if (dodgeResult == DodgeAction.Result.STARTED) {
                // Space đứng yên dùng hướng mặt. Giữ phím hướng để chọn lướt ngang, sâu hoặc chéo.
                dodgeX = length > 0 ? dx / length : facing;
                dodgeY = length > 0 ? dy / length : 0;
                dodgeOriginX = x;
                dodgeOriginY = y;
                dodgeFacing = facing;
            }
        }
        if (activeCombat) {
            combat.handleInput(dt, aimX, aimY, attackPressed, chargePressed, chargeHeld, guardHeld, dodge);
        }
        float oldX = x, oldY = y;
        float dodgeBefore = dodge.elapsed();
        float time = dodge.advance(dt);
        if (time > 0) {
            float duration = dodge.duration();
            float distance = dodgeTravel(dodge.elapsed() / duration) - dodgeTravel(dodgeBefore / duration);
            moveInSteps(dodgeX, dodgeY, distance);
            dodgeEndX = x;
            dodgeEndY = y;
        } else if (length > 0 && !combat.actionLocked() && !combat.guarding()) {
            float speed = SPEED * movementScale * combat.movementFactor();
            move(aimX * speed * dt, aimY * speed * dt);
        }
        moving = x != oldX || y != oldY;
        if (activeCombat) {
            int healthBefore = combat.health();
            float mistDx = x - mistX, mistDy = y - mistY;
            combat.thermalResistance(equippedThermalResistance
                + (mistTime > 0 && mistDx * mistDx + mistDy * mistDy <= mistRadius * mistRadius ? mistResistance : 0));
            combat.step(dt, x, y, dodge, this::canOccupy);
            if (combat.health() < healthBefore && castTime < 0.18f) casting = null;
            if (combat.health() > 0) {
                advanceSkill(dt);
                advanceMines(dt);
            }
            if (inDungeon && combat.hammerHit() && !replay) rewardDefeatedEnemies();
        }
    }

    private static float dodgeTravel(float progress) {
        // Phần đầu bứt tốc. Phần cuối giảm về gần tốc độ đi để nối lại điều khiển tự nhiên.
        float tail = 1 - progress;
        return DODGE_DISTANCE * (0.20f * progress + 0.80f * (1 - tail * tail * tail));
    }

    DodgeAction.Result dodgeResult() { return dodgeResult; }
    float dodgeOriginX() { return dodgeOriginX; }
    float dodgeOriginY() { return dodgeOriginY; }
    float dodgeEndX() { return dodgeEndX; }
    float dodgeEndY() { return dodgeEndY; }
    int dodgeFacing() { return dodgeFacing; }

    private void advanceSkill(float dt) {
        if (casting == null) return;
        float before = castTime;
        castTime += dt;
        if (before < 0.18f && castTime >= 0.18f) {
            ClassSkill skill = casting;
            if (!combat.canUse(skill) || !dodge.spend(skill.stamina)) { casting = null; return; }
            ember -= skill.ember;
            combat.spendSkillAmmo(skill);
            for (int i = 0; i < skills.length; i++) if (skills[i] == skill) skillCooldowns[i] = skill.cooldown;
            committedSkill = skill;
            switch (skill.action) {
                case GUARD: combat.skillGuard(skill.defense, skill.duration); break;
                case SLIDE:
                    moveInSteps(aimX, aimY, skill.distance);
                    combat.skillShot(skill, x, y, aimX, aimY);
                    break;
                case PIERCE: combat.skillShot(skill, x, y, aimX, aimY); break;
                case MINE: mines.add(new Mine(skill, x, y)); break;
                case MIST:
                    mistTime = skill.duration;
                    mistRadius = skill.radius;
                    mistResistance = skill.thermalResistance;
                    mistX = x;
                    mistY = y;
                    break;
                default: combat.skillStrike(skill, x, y, aimX, aimY, this::canOccupy); break;
            }
        }
        if (castTime >= 0.39f) casting = null;
    }

    private void advanceMines(float dt) {
        for (int i = mines.size() - 1; i >= 0; i--) {
            Mine mine = mines.get(i);
            mine.remaining -= dt;
            if (mine.remaining <= 0 || combat.skillStrike(mine.skill, mine.x, mine.y, 0, 0, this::canOccupy)) mines.remove(i);
        }
    }

    public Iterable<Mine> mines() { return mines; }
    public float mistTime() { return mistTime; }
    public float mistRadius() { return mistRadius; }
    public float mistX() { return mistX; }
    public float mistY() { return mistY; }

    public static final class Mine {
        public final float x, y;
        private final ClassSkill skill;
        private float remaining;

        Mine(ClassSkill skill, float x, float y) {
            this.skill = skill;
            this.x = x;
            this.y = y;
            remaining = skill.duration;
        }
    }

    private void rewardDefeatedEnemies() {
        LevelProgression.Level previous = progression.current();
        DungeonEncounter.Rat[] rats = combat.rats();
        for (int i = 0; i < rats.length; i++) {
            if (rats[i].hp == 0) progression.awardOnce(room.spawnIds[i], enemyXp.get(rats[i].assetId));
        }
        LevelProgression.Level current = progression.current();
        if (current != previous) {
            applyLevel();
        }
        if (combat.cleared()) {
            checkpoint = room.id;
            applyClearFlag();
        }
    }

    private void applyClearFlag() {
        if (room.clearFlag != null && combat.cleared()
            && (room.clearProp == null || claimed.contains(room.id + "/" + room.clearProp))) remember(room.clearFlag);
    }

    private void applyLevel() {
        LevelProgression.Level level = progression.current();
        combat.applyLevelBonuses(level.hpBonus, level.attackBonus, level.defenseBonus);
        dodge.applyLevelBonus(level.staminaBonus);
        updateEmberCapacity(emberBase, true);
    }

    void applyGear(int hp, int attack, int defense, int stamina, float speed, boolean emergency) {
        LevelProgression.Level level = progression.current();
        combat.applyGear(hp, attack, defense, level.hpBonus, level.attackBonus, level.defenseBonus, emergency);
        dodge.applyGearCap(stamina, level.staminaBonus);
        movementScale = 1 + speed / 100;
    }

    void grantBountyXp(int amount) {
        progression.award(amount);
        applyLevel();
    }

    void startReplay(String source, DungeonEncounter.Rat[] enemies) {
        Room scene = rooms.get(source);
        Room copy = new Room(scene.id, scene.name, scene.objective, scene.background, scene.walkable, scene.spawnX, scene.spawnY,
            new Prop[0], new Exit[0]);
        copy.enemies = enemies;
        checkpoint = "camp";
        replay = true;
        enter(copy, copy.spawnX, copy.spawnY);
    }

    void replayWave(DungeonEncounter.Rat[] enemies) {
        room.enemies = enemies;
        combat.activateEnemies(enemies);
    }

    boolean nearReplayExit() { return replay && x <= room.walkable.atX(0.045f); }

    Region replayFloor(String id) { return rooms.get(id).walkable; }

    CampaignSave snapshot(String hero, int gold, int deathLoss, int tutorialStage, Map<String, Integer> items, String gear) {
        String[] story = flags.toArray(new String[flags.size()]);
        Arrays.sort(story);
        String[] interactions = claimed.toArray(new String[claimed.size()]);
        Arrays.sort(interactions);
        ArrayList<String> defeated = new ArrayList<>();
        for (Room scene : rooms.values()) {
            for (int i = 0; i < scene.spawnIds.length; i++) {
                if (scene.enemies[i].hp == 0) defeated.add(scene.spawnIds[i]);
            }
        }
        return new CampaignSave(hero, checkpoint, combat.health(), dodge.stamina(), combat.savedAmmo(), progression.experience(),
            gold, deathLoss, tutorialStage, story, defeated.toArray(new String[defeated.size()]), progression.rewardedSources(), interactions, items, gear,
            savedSkillPools());
    }

    void restore(CampaignSave save) {
        reset();
        flags.addAll(Arrays.asList(save.flags));
        claimed.addAll(Arrays.asList(save.claimed));
        progression.restore(save.experience, save.rewarded);
        applyLevel();
        combat.restorePools(save.health, save.ammunition);
        dodge.restoreStamina(save.stamina, progression.current().staminaBonus);
        Set<String> defeated = new HashSet<>(Arrays.asList(save.defeated));
        for (Room scene : rooms.values()) {
            for (int i = 0; i < scene.spawnIds.length; i++) if (defeated.contains(scene.spawnIds[i])) scene.enemies[i].hp = 0;
        }
        Room entry = rooms.get("dungeon_entry");
        if (questStarted() && entry != null && allDefeated(entry)) flags.add("entry_clear");
        Room point = safeCheckpoint(save.checkpoint);
        checkpoint = point.id;
        enter(point, point.spawnX, point.spawnY);
    }

    String checkpointName() {
        return safeCheckpoint(checkpoint).name;
    }

    String roomName(String id) {
        Room target = rooms.get(id);
        return target == null ? id : target.name;
    }

    private Room safeCheckpoint(String id) {
        Room destination = rooms.get(id);
        if (destination == null || (!"camp".equals(id) && !questStarted())) return rooms.get("camp");
        return allDefeated(destination) ? destination : rooms.get("camp");
    }

    private static boolean allDefeated(Room room) {
        for (DungeonEncounter.Rat enemy : room.enemies) if (enemy.hp > 0) return false;
        return true;
    }

    void respawn(boolean camp) {
        Room destination = camp ? rooms.get("camp") : safeCheckpoint(checkpoint);
        int ammunition = combat.savedAmmo();
        DungeonEncounter.Rat[] cleared = combat.cleared() ? combat.rats() : null;
        combat.reset();
        if (cleared != null) for (DungeonEncounter.Rat rat : cleared) rat.hp = 0;
        applyLevel();
        combat.restorePools(combat.maxHealth(), ammunition);
        dodge.restoreStamina(dodge.maxStamina(), progression.current().staminaBonus);
        ember = emberMax;
        replay = false;
        enter(destination, destination.spawnX, destination.spawnY);
    }

    public boolean inDungeon() { return room.enemies.length > 0; }

    private boolean canOccupy(float footX, float footY) {
        return room.walkable.contains(footX, footY) && !blocked(footX, footY);
    }

    private void moveInSteps(float directionX, float directionY, float distance) {
        // Dò footbox dọc đường, kể cả khi bước mô phỏng đầu của cú lướt đi xa.
        for (float remaining = distance; remaining > 0; remaining -= 3) {
            float step = Math.min(3, remaining);
            move(directionX * step, directionY * step);
        }
    }

    private void move(float dx, float dy) {
        float nextX = room.walkable.clampX(x + dx);
        if (!blocked(nextX, y)) x = nextX;
        float nextY = room.walkable.clampY(y + dy);
        if (!blocked(x, nextY)) y = nextY;
    }

    private boolean blocked(float nextX, float nextY) {
        for (Prop prop : room.props) {
            if (isVisible(prop) && prop.footbox != null && prop.footbox.contains(nextX, nextY)) return true;
        }
        return false;
    }

    public boolean questStarted() {
        return flags.contains(starterFlag);
    }

    void remember(String flag) {
        if (!flags.add(flag)) return;
        Integer xp = objectiveXp.get(flag);
        if (xp != null && progression.awardOnce("xp." + flag, xp)) applyLevel();
    }

    boolean hasFlag(String flag) { return flags.contains(flag); }

    boolean claimUnique(String id) { return claimed.add(id); }

    boolean claimed(String id) { return claimed.contains(id); }

    boolean visited(String id) {
        if (claimed.contains("visit/" + id)) return true;
        Room candidate = rooms.get(id);
        return candidate.clearFlag != null && hasFlag(candidate.clearFlag);
    }

    boolean defeatedInRoom(String id, String enemyId) {
        Room candidate = rooms.get(id);
        for (int i = 0; i < candidate.enemies.length; i++) {
            if (enemyId.equals(candidate.enemies[i].assetId) && candidate.enemies[i].hp > 0) return false;
        }
        return true;
    }

    String checkpointId() { return checkpoint; }

    boolean hasFlags(String[] required) {
        for (String flag : required) if (!hasFlag(flag)) return false;
        return true;
    }

    boolean levelOpen(String id) {
        Room target = rooms.get(id);
        return target != null && progression.current().number >= target.minimumLevel;
    }

    String levelHint(String id) {
        Room target = rooms.get(id);
        if (target == null) return "Lối đi đang khóa.";
        return "Cần cấp " + target.minimumLevel + " · Còn " + Math.max(0, target.minimumXp - progression.experience()) + " EXP";
    }

    boolean travel(String target, String required, float x, float y) {
        if (!"camp".equals(room.id) || !hasFlag(required) || !levelOpen(target)) return false;
        enter(rooms.get(target), x, y);
        return true;
    }

    void returnToCamp() {
        Room camp = rooms.get("camp");
        replay = false;
        enter(camp, camp.spawnX, camp.spawnY);
    }

    boolean storyReady(String flag) {
        return flag.equals(room.storyFlag) && hasFlags(room.storyRequirements);
    }

    String takeRequest() {
        String result = request;
        request = null;
        return result;
    }

    String takeCollectedInteraction() {
        String result = collectedInteraction;
        collectedInteraction = null;
        return result;
    }

    boolean isClaimed(Prop prop) { return claimed.contains(room.id + "/" + prop.id); }

    boolean isVisible(Prop prop) {
        return (!prop.afterClear || combat.cleared()) && (!isClaimed(prop) || !"item.lore".equals(prop.asset));
    }

    Prop nearbyObjective() {
        Prop nearest = null;
        float nearestDistance = TALK_RANGE * TALK_RANGE;
        for (Prop prop : room.props) {
            boolean recognized = interactionFlags.containsKey(prop.interaction) || prop.flag != null || presentsMenu(prop);
            if (!isVisible(prop) || (isClaimed(prop) && !presentsMenu(prop)) || !recognized || !hasFlags(prop.requires)) continue;
            if ("choose_ember_fate".equals(prop.interaction) && !hasFlag("final_guardian_defeated")) continue;
            float dx = x - prop.x, dy = y - prop.y;
            float distance = dx * dx + dy * dy;
            if (distance <= nearestDistance) {
                nearestDistance = distance;
                nearest = prop;
            }
        }
        return nearest;
    }

    public Prop nearbyBlacksmith() {
        for (Prop prop : room.props) {
            float dx = x - prop.x, dy = y - prop.y;
            if ("talk_blacksmith".equals(prop.interaction) && dx * dx + dy * dy <= TALK_RANGE * TALK_RANGE) {
                return prop;
            }
        }
        return null;
    }

    public Exit nearbyExit() {
        for (Exit exit : room.exits) {
            if (exit.region.contains(x, y)) return exit;
        }
        return null;
    }

    public boolean isOpen(Exit exit) {
        return levelOpen(exit.target) && (exit.requires == null || flags.contains(exit.requires));
    }

    public boolean interact() {
        if (combat.health() == 0 || dodge.active() || combat.actionLocked()) return false;
        if (replay) {
            if (!nearReplayExit()) return false;
            returnToCamp();
            request = "retreat_bounty";
            return true;
        }
        if (nearbyBlacksmith() != null) {
            claimed.add(room.id + "/" + nearbyBlacksmith().id);
            return flags.add(starterFlag);
        }
        Exit exit = nearbyExit();
        if (exit != null && isOpen(exit)) {
            enter(rooms.get(exit.target), exit.spawnX, exit.spawnY);
            return true;
        }
        if (exit != null && "ember_core_arena".equals(exit.target) && hasFlag("defense_clear_and_relay_disabled")) {
            request = "open_quest_log";
            return false;
        }
        Prop prop = nearbyObjective();
        if (prop == null) return false;
        if (presentsMenu(prop)) {
            request = prop.interaction;
            return claimed.add(room.id + "/" + prop.id);
        }
        claimed.add(room.id + "/" + prop.id);
        collectedInteraction = prop.interaction;
        String flag = prop.flag == null ? interactionFlags.get(prop.interaction) : prop.flag;
        if (flag != null) remember(flag);
        applyClearFlag();
        return true;
    }

    private static boolean presentsMenu(Prop prop) {
        return "talk_guard".equals(prop.interaction) || "talk_archivist".equals(prop.interaction)
            || "open_quest_log".equals(prop.interaction) || "choose_ember_fate".equals(prop.interaction)
            || "open_shop".equals(prop.interaction) || "open_forge".equals(prop.interaction)
            || "talk_merchant".equals(prop.interaction) || "rest".equals(prop.interaction) || "open_storage".equals(prop.interaction);
    }

    void restAtCamp() {
        if (!"camp".equals(room.id) || combat.health() <= 0) return;
        combat.heal(combat.maxHealth());
        dodge.restoreStamina(dodge.maxStamina(), progression.current().staminaBonus);
        ember = emberMax;
    }

    public static final class Room {
        public final String id, name, objective, background;
        public final Region walkable;
        public final float spawnX, spawnY;
        public final Prop[] props;
        public final Exit[] exits;
        DungeonEncounter.Rat[] enemies = new DungeonEncounter.Rat[0];
        String[] spawnIds = new String[0];
        String clearFlag, clearProp, storyFlag;
        String[] storyRequirements = new String[0];
        int minimumLevel = 1, minimumXp;

        public Room(String id, String name, String objective, String background, Region walkable,
                    float spawnX, float spawnY, Prop[] props, Exit[] exits) {
            this.id = id;
            this.name = name;
            this.objective = objective;
            this.background = background;
            this.walkable = walkable;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
            this.props = props;
            this.exits = exits;
        }
    }

    public static final class Region {
        private final float x, y, right, bottom;

        public Region(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            right = x + width;
            bottom = y + height;
        }

        boolean contains(float px, float py) {
            return px >= x && px <= right && py >= y && py <= bottom;
        }

        float clampX(float value) {
            return Math.max(x, Math.min(value, right));
        }

        float clampY(float value) {
            return Math.max(y, Math.min(value, bottom));
        }

        float atX(float fraction) { return x + (right - x) * fraction; }

        float atY(float fraction) { return y + (bottom - y) * fraction; }
    }

    public static final class Prop {
        public final String id, asset, cell, interaction;
        public final float x, y;
        final Region footbox;
        final boolean afterClear;
        final String flag;
        final String[] requires;

        public Prop(String id, String asset, String cell, String interaction, float x, float y, Region footbox,
                    boolean afterClear, String flag, String[] requires) {
            this.id = id;
            this.asset = asset;
            this.cell = cell;
            this.interaction = interaction;
            this.x = x;
            this.y = y;
            this.footbox = footbox;
            this.afterClear = afterClear;
            this.flag = flag;
            this.requires = requires;
        }
    }

    public static final class Exit {
        final Region region;
        final String target, requires;
        final float spawnX, spawnY;

        public Exit(String target, String requires, Region region, float spawnX, float spawnY) {
            this.target = target;
            this.requires = requires;
            this.region = region;
            this.spawnX = spawnX;
            this.spawnY = spawnY;
        }
    }
}
