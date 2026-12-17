package gearsmith.game.scene;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Trạng thái khám phá với tọa độ chân theo quy ước gốc trên trái của manifest. */
public final class Exploration {
    private static final float SPEED = 110f;
    private static final float DODGE_SPEED = 248f;
    private static final float DODGE_SECONDS = 0.23f;
    private static final float DODGE_COOLDOWN = 0.82f;
    private static final float TALK_RANGE = 28f;

    private final Map<String, Room> rooms;
    private final Set<String> flags = new HashSet<>();
    private final String starterFlag;
    public Room room;
    public float x, y;
    public int facing;
    public boolean moving;
    public float dodgeRemaining;
    private float dodgeCooldown, aimX, aimY;

    public Exploration(Map<String, Room> rooms, String starterFlag) {
        this.rooms = rooms;
        this.starterFlag = starterFlag;
        reset();
    }

    public void reset() {
        flags.clear();
        facing = 1;
        aimX = 1;
        aimY = 0;
        Room camp = rooms.get("camp");
        enter(camp, camp.spawnX, camp.spawnY);
    }

    private void enter(Room destination, float spawnX, float spawnY) {
        room = destination;
        x = spawnX;
        y = spawnY;
        moving = false;
        dodgeRemaining = dodgeCooldown = 0;
    }

    public void step(float dt, float dx, float dy, boolean dodge) {
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (dodgeRemaining == 0 && length > 0) {
            aimX = dx / length;
            aimY = dy / length;
            if (dx != 0) facing = dx < 0 ? -1 : 1;
        }
        dodgeCooldown = Math.max(0, dodgeCooldown - dt);
        if (dodge && dodgeCooldown == 0) {
            dodgeRemaining = DODGE_SECONDS;
            dodgeCooldown = DODGE_COOLDOWN;
        }
        float oldX = x, oldY = y;
        if (dodgeRemaining > 0) {
            float time = Math.min(dt, dodgeRemaining);
            move(aimX * DODGE_SPEED * time, aimY * DODGE_SPEED * time);
            dodgeRemaining = Math.max(0, dodgeRemaining - time);
        } else if (length > 0) {
            move(aimX * SPEED * dt, aimY * SPEED * dt);
        }
        moving = x != oldX || y != oldY;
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
        if (dodgeRemaining > 0) return;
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
