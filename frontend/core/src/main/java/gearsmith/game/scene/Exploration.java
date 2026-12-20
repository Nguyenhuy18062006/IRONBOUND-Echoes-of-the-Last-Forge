package gearsmith.game.scene;

import gearsmith.game.combat.DodgeAction;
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
    private static final float DODGE_SPEED = 172f;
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
    private final float movementScale;
    private float aimX, aimY;
    private String checkpoint;

    public Exploration(Map<String, Room> rooms, String starterFlag, DodgeAction dodge, DungeonEncounter combat,
                       LevelProgression progression, Map<String, Integer> enemyXp, Map<String, Integer> objectiveXp,
                       Map<String, String> interactionFlags, float movementScale) {
        this.rooms = rooms;
        this.starterFlag = starterFlag;
        this.dodge = dodge;
        this.combat = combat;
        this.progression = progression;
        this.enemyXp = enemyXp;
        this.objectiveXp = objectiveXp;
        this.interactionFlags = interactionFlags;
        this.movementScale = movementScale;
        reset();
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
        Room camp = rooms.get("camp");
        enter(camp, camp.spawnX, camp.spawnY);
    }

    private void enter(Room destination, float spawnX, float spawnY) {
        if ("camp".equals(destination.id)) checkpoint = destination.id;
        combat.activateEnemies(destination.enemies);
        room = destination;
        x = spawnX;
        y = spawnY;
        moving = false;
    }

    public void step(float dt, float dx, float dy, boolean dodgePressed) {
        step(dt, dx, dy, dodgePressed, false, false, false, false);
    }

    public void step(float dt, float dx, float dy, boolean dodgePressed, boolean attackPressed,
                     boolean chargePressed, boolean chargeHeld, boolean guardHeld) {
        if (combat.health() == 0) return;
        boolean inDungeon = inDungeon();
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (!dodge.active() && !combat.actionLocked() && length > 0) {
            aimX = dx / length;
            aimY = dy / length;
            if (dx != 0) facing = dx < 0 ? -1 : 1;
        }
        if (dodgePressed && !combat.actionLocked()) dodge.tryStart();
        if (inDungeon) {
            combat.handleInput(dt, aimX, aimY, attackPressed, chargePressed, chargeHeld, guardHeld, dodge);
        }
        float oldX = x, oldY = y;
        float time = dodge.advance(dt);
        if (time > 0) {
            move(aimX * DODGE_SPEED * time, aimY * DODGE_SPEED * time);
        } else if (length > 0 && !combat.actionLocked() && !combat.guarding()) {
            move(aimX * SPEED * movementScale * dt, aimY * SPEED * movementScale * dt);
        }
        moving = x != oldX || y != oldY;
        if (inDungeon) {
            combat.step(dt, x, y, dodge, this::canOccupy);
            if (combat.hammerHit()) rewardDefeatedEnemies();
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
            if ("dungeon_entry".equals(room.id)) flags.add("entry_clear");
            else if ("holding_hall".equals(room.id) && claimed.contains("holding_hall/key_chest")) flags.add("hall_clear_and_key");
        }
    }

    private void applyLevel() {
        LevelProgression.Level level = progression.current();
        combat.applyLevelBonuses(level.hpBonus, level.attackBonus, level.defenseBonus);
        dodge.applyLevelBonus(level.staminaBonus);
    }

    CampaignSave snapshot(String hero, int gold, int deathLoss, int tutorialStage) {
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
        return new CampaignSave(hero, checkpoint, combat.health(), dodge.stamina(), combat.ammunition(), progression.experience(),
            gold, deathLoss, tutorialStage, story, defeated.toArray(new String[defeated.size()]), progression.rewardedSources(), interactions);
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
        int ammunition = combat.ammunition();
        DungeonEncounter.Rat[] cleared = combat.cleared() ? combat.rats() : null;
        combat.reset();
        if (cleared != null) for (DungeonEncounter.Rat rat : cleared) rat.hp = 0;
        applyLevel();
        combat.restorePools(combat.maxHealth(), ammunition);
        dodge.restoreStamina(dodge.maxStamina(), progression.current().staminaBonus);
        enter(destination, destination.spawnX, destination.spawnY);
    }

    public boolean inDungeon() { return room.enemies.length > 0; }

    private boolean canOccupy(float footX, float footY) {
        return room.walkable.contains(footX, footY) && !blocked(footX, footY);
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
        flags.add(flag);
    }

    boolean hasFlag(String flag) { return flags.contains(flag); }

    boolean isClaimed(Prop prop) { return claimed.contains(room.id + "/" + prop.id); }

    boolean isVisible(Prop prop) {
        return (!prop.afterClear || combat.cleared()) && (!isClaimed(prop) || !"item.lore".equals(prop.asset));
    }

    Prop nearbyObjective() {
        Prop nearest = null;
        float nearestDistance = TALK_RANGE * TALK_RANGE;
        for (Prop prop : room.props) {
            if (!isVisible(prop) || isClaimed(prop) || !interactionFlags.containsKey(prop.interaction)) continue;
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
        return rooms.containsKey(exit.target) && (exit.requires == null || flags.contains(exit.requires));
    }

    public boolean interact() {
        if (combat.health() == 0 || dodge.active() || combat.actionLocked()) return false;
        if (nearbyBlacksmith() != null) {
            return flags.add(starterFlag);
        }
        Exit exit = nearbyExit();
        if (exit != null && isOpen(exit)) {
            enter(rooms.get(exit.target), exit.spawnX, exit.spawnY);
            return true;
        }
        Prop prop = nearbyObjective();
        if (prop == null) return false;
        claimed.add(room.id + "/" + prop.id);
        String flag = interactionFlags.get(prop.interaction);
        if (flag != null) {
            flags.add(flag);
            Integer xp = objectiveXp.get(flag);
            if (xp != null && progression.awardOnce("xp." + flag, xp)) applyLevel();
        }
        if ("collect_prison_key".equals(prop.interaction) && combat.cleared()) flags.add("hall_clear_and_key");
        return true;
    }

    public static final class Room {
        public final String id, name, objective, background;
        public final Region walkable;
        public final float spawnX, spawnY;
        public final Prop[] props;
        public final Exit[] exits;
        DungeonEncounter.Rat[] enemies = new DungeonEncounter.Rat[0];
        String[] spawnIds = new String[0];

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
    }

    public static final class Prop {
        public final String id, asset, cell, interaction;
        public final float x, y;
        final Region footbox;
        final boolean afterClear;

        public Prop(String id, String asset, String cell, String interaction, float x, float y, Region footbox,
                    boolean afterClear) {
            this.id = id;
            this.asset = asset;
            this.cell = cell;
            this.interaction = interaction;
            this.x = x;
            this.y = y;
            this.footbox = footbox;
            this.afterClear = afterClear;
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
