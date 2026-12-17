package gearsmith.game.scene;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.progression.LevelProgression;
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
    private final String starterFlag;
    public Room room;
    public float x, y;
    public int facing;
    public boolean moving;
    public final DodgeAction dodge;
    public final DungeonEncounter combat;
    public final LevelProgression progression;
    private final String[] dungeonSpawnIds;
    private final int ratExperience;
    private float aimX, aimY;

    public Exploration(Map<String, Room> rooms, String starterFlag, DodgeAction dodge, DungeonEncounter combat,
                       LevelProgression progression, String[] dungeonSpawnIds, int ratExperience) {
        this.rooms = rooms;
        this.starterFlag = starterFlag;
        this.dodge = dodge;
        this.combat = combat;
        this.progression = progression;
        this.dungeonSpawnIds = dungeonSpawnIds;
        this.ratExperience = ratExperience;
        reset();
    }

    public void reset() {
        flags.clear();
        facing = 1;
        aimX = 1;
        aimY = 0;
        dodge.reset();
        combat.reset();
        progression.reset();
        Room camp = rooms.get("camp");
        enter(camp, camp.spawnX, camp.spawnY);
    }

    private void enter(Room destination, float spawnX, float spawnY) {
        if ("camp".equals(destination.id)) combat.leaveRoom();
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
            move(aimX * SPEED * dt, aimY * SPEED * dt);
        }
        moving = x != oldX || y != oldY;
        if (inDungeon) {
            combat.step(dt, x, y, dodge, this::canOccupy);
            if (combat.hammerHit()) rewardDefeatedRats();
        }
    }

    private void rewardDefeatedRats() {
        LevelProgression.Level previous = progression.current();
        DungeonEncounter.Rat[] rats = combat.rats();
        for (int i = 0; i < rats.length; i++) {
            if (rats[i].hp == 0) progression.awardOnce(dungeonSpawnIds[i], ratExperience);
        }
        LevelProgression.Level current = progression.current();
        if (current != previous) {
            combat.applyLevelBonuses(current.hpBonus, current.attackBonus, current.defenseBonus);
            dodge.applyLevelBonus(current.staminaBonus);
        }
    }

    public boolean inDungeon() { return "dungeon_entry".equals(room.id); }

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
            if (prop.footbox != null && prop.footbox.contains(nextX, nextY)) return true;
        }
        return false;
    }

    public boolean questStarted() {
        return flags.contains(starterFlag);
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

    public void interact() {
        if (combat.health() == 0 || dodge.active() || combat.actionLocked()) return;
        if (nearbyBlacksmith() != null) {
            flags.add(starterFlag);
            return;
        }
        Exit exit = nearbyExit();
        if (exit != null && isOpen(exit)) {
            enter(rooms.get(exit.target), exit.spawnX, exit.spawnY);
        }
    }

    public static final class Room {
        public final String id, name, objective, background;
        public final Region walkable;
        public final float spawnX, spawnY;
        public final Prop[] props;
        public final Exit[] exits;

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
        public final String asset, cell, interaction;
        public final float x, y;
        final Region footbox;

        public Prop(String asset, String cell, String interaction, float x, float y, Region footbox) {
            this.asset = asset;
            this.cell = cell;
            this.interaction = interaction;
            this.x = x;
            this.y = y;
            this.footbox = footbox;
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
