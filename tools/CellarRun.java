package gearsmith.game;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

final class CellarRun {
    static final float MAP_WIDTH = 1344, MAP_HEIGHT = 800;
    static final float MIN_X = 84, MAX_X = 1260, MIN_Y = 140, MAX_Y = 626;
    static final float GATE_X = 1220, GATE_Y = 396;
    private static final float START_X = 255, START_Y = 375;
    static final int MAX_HP = 100, WAVES = 3;
    static final float ATTACK_RANGE = 89, ATTACK_DEPTH = 41;
    static final float[][] OBSTACLES = {{394, 430, 21}, {596, 321, 24}, {856, 491, 24}, {1000, 287, 20}};

    enum State { MENU, PLAYING, WON, LOST }

    static final class Beetle {
        float x, y, strike, recovery, hurt;
        int hp = 2, facing = -1;

        Beetle(float x, float y) {
            this.x = x;
            this.y = y;
            recovery = 0.25f;
        }
    }

    static final class Loot {
        final float x, y;
        final boolean potion;

        Loot(float x, float y, boolean potion) {
            this.x = x;
            this.y = y;
            this.potion = potion;
        }
    }

    final List<Beetle> beetles = new ArrayList<>();
    final List<Loot> loot = new ArrayList<>();
    State state = State.MENU;
    float x = START_X, y = START_Y;
    float swing, swingCooldown, roll, rollCooldown, hurt, nextWave;
    float rollX, rollY, stride, vx, vy, aimX = 1, aimY;
    int hp = MAX_HP, facing = 1, wave, gold;
    boolean moving, gateOpen, impact;

    void start() {
        x = START_X;
        y = START_Y;
        aimX = 1;
        aimY = vx = vy = 0;
        hp = MAX_HP;
        gold = 0;
        wave = 0;
        facing = 1;
        swing = swingCooldown = roll = rollCooldown = hurt = nextWave = stride = 0;
        moving = gateOpen = impact = false;
        beetles.clear();
        loot.clear();
        state = State.PLAYING;
        spawnWave();
    }

    void update(float dt, float dx, float dy, boolean attack, boolean dodge) {
        if (state != State.PLAYING) return;
        swingCooldown = Math.max(0f, swingCooldown - dt);
        rollCooldown = Math.max(0f, rollCooldown - dt);
        hurt = Math.max(0f, hurt - dt);
        float length = length(dx, dy);
        if (length > 1f) {
            dx /= length;
            dy /= length;
        }
        if (swing <= 0 && roll <= 0 && length > 0) {
            aimX = dx;
            aimY = dy;
            if (dx != 0) facing = dx < 0 ? -1 : 1;
        }
        if (dodge && rollCooldown == 0 && roll <= 0 && swing <= 0) {
            roll = 0.23f;
            rollCooldown = 0.82f;
            rollX = aimX;
            rollY = aimY;
            vx = vy = 0;
        }
        if (attack && swingCooldown == 0 && swing <= 0 && roll <= 0) {
            swing = 0.29f;
            swingCooldown = 0.40f;
            impact = false;
        }
        float oldX = x, oldY = y;
        if (roll > 0) {
            float speed = 250 + 720 * roll;
            movePlayer(rollX * speed * dt, rollY * speed * dt);
            roll = Math.max(0f, roll - dt);
        } else {
            float speed = swing > 0 ? 53 : 211;
            float response = (float) (1 - Math.exp(-dt * (length == 0 ? 30 : 22)));
            vx += (dx * speed - vx) * response;
            vy += (dy * speed - vy) * response;
            movePlayer(vx * dt, vy * dt);
            if (x == oldX && dx != 0) vx = 0;
            if (y == oldY && dy != 0) vy = 0;
        }
        float traveled = length(x - oldX, y - oldY);
        moving = traveled > 24 * dt;
        if (moving && roll <= 0 && swing <= 0) stride += traveled;
        if (swing > 0) {
            swing = Math.max(0f, swing - dt);
            if (!impact && swing <= 0.20f) {
                impact = true;
                strikeBeetles();
            }
        }

        for (Beetle beetle : beetles) updateBeetle(beetle, dt);
        if (hp == 0) {
            state = State.LOST;
            return;
        }

        Iterator<Loot> drops = loot.iterator();
        while (drops.hasNext()) {
            Loot drop = drops.next();
            if (Math.abs(x - drop.x) > 27 || Math.abs(y - drop.y) > 20) continue;
            if (drop.potion) {
                if (hp == MAX_HP) continue;
                hp = Math.min(MAX_HP, hp + 28);
            } else {
                gold += 5;
            }
            drops.remove();
        }

        if (!beetles.isEmpty()) return;
        if (wave == WAVES) {
            gateOpen = true;
            if (x >= GATE_X && Math.abs(y - GATE_Y) < 38) state = State.WON;
        } else {
            nextWave += dt;
            if (nextWave >= 1.6f) spawnWave();
        }
    }

    private void strikeBeetles() {
        Iterator<Beetle> targets = beetles.iterator();
        while (targets.hasNext()) {
            Beetle beetle = targets.next();
            float dx = beetle.x - x, dy = beetle.y - y;
            float forward = dx * aimX + dy * aimY;
            float across = dx * aimY - dy * aimX;
            if (forward < -12 || forward > ATTACK_RANGE || Math.abs(across) > ATTACK_DEPTH) continue;
            beetle.hp--;
            if (beetle.hp == 0) {
                loot.add(new Loot(beetle.x, beetle.y, false));
                if (beetles.size() == 1) {
                    loot.add(new Loot(clamp(beetle.x + 30, MIN_X, MAX_X), beetle.y, true));
                }
                targets.remove();
            } else {
                beetle.x = moveX(beetle.x, beetle.y, 25 * aimX);
                beetle.y = moveY(beetle.x, beetle.y, 25 * aimY);
                beetle.hurt = 0.22f;
                beetle.strike = 0;
                beetle.recovery = 0.22f;
            }
        }
    }

    private void updateBeetle(Beetle beetle, float dt) {
        float dx = x - beetle.x;
        float dy = y - beetle.y;
        beetle.hurt = Math.max(0f, beetle.hurt - dt);
        if (beetle.hurt > 0) return;
        if (beetle.strike > 0) {
            beetle.strike -= dt;
            if (beetle.strike <= 0) {
                beetle.recovery = 0.8f;
                float forward = dx * beetle.facing;
                if (forward >= -12 && forward < 65 && Math.abs(dy) < 28 && hurt == 0 && roll == 0) {
                    hp = Math.max(0, hp - 18);
                    hurt = 0.64f;
                    vx = beetle.facing * 60;
                }
            }
            return;
        }

        beetle.recovery = Math.max(0f, beetle.recovery - dt);
        if (Math.abs(dx) > 3) beetle.facing = dx < 0 ? -1 : 1;
        if (Math.abs(dx) < 48 && Math.abs(dy) < 23) {
            if (beetle.recovery == 0) beetle.strike = 0.42f;
            return;
        }

        float distance = length(dx, dy);
        if (distance < 1) return;
        float step = (87 + 9 * wave) * dt;
        float moveX = dx / distance * step, moveY = dy / distance * step;
        if (blocked(beetle.x + moveX, beetle.y + moveY)) {
            // Try either tangent to keep moving around the obstacle.
            float tangentX = -moveY, tangentY = moveX;
            if (blocked(beetle.x + tangentX, beetle.y + tangentY)) {
                tangentX = -tangentX;
                tangentY = -tangentY;
            }
            moveX = tangentX;
            moveY = tangentY;
        }
        beetle.x = moveX(beetle.x, beetle.y, moveX);
        beetle.y = moveY(beetle.x, beetle.y, moveY);
    }

    private void spawnWave() {
        wave++;
        nextWave = 0;
        float side = x < 670 ? 1f : -1f;
        for (int i = 0; i <= wave; i++) {
            float spawnX = clamp(x + side * (310 + i * 95), MIN_X + 12, MAX_X - 12);
            float spawnY = MIN_Y + 62 + i * 105;
            if (blocked(spawnX, spawnY)) spawnY += 48;
            beetles.add(new Beetle(spawnX, spawnY));
        }
    }

    private void movePlayer(float dx, float dy) {
        x = moveX(x, y, dx);
        y = moveY(x, y, dy);
    }

    private static float moveX(float x, float y, float dx) {
        float next = clamp(x + dx, MIN_X, MAX_X);
        return blocked(next, y) ? x : next;
    }

    private static float moveY(float x, float y, float dy) {
        float next = clamp(y + dy, MIN_Y, MAX_Y);
        return blocked(x, next) ? y : next;
    }

    private static boolean blocked(float x, float y) {
        for (float[] obstacle : OBSTACLES) {
            float dx = x - obstacle[0];
            float dy = (y - obstacle[1]) * 1.75f;
            if (dx * dx + dy * dy < (obstacle[2] + 8) * (obstacle[2] + 8)) return true;
        }
        return false;
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static float length(float x, float y) {
        return (float) Math.sqrt(x * x + y * y);
    }
}
