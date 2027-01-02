package gearsmith.game.platformer;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;

/** Bẫy có nhịp báo chiêu và gây sát thương theo thời gian mô phỏng của phòng. */
public final class PlatformHazard {
    public final float x, y, halfWidth, height;
    public final String disabledBy;
    private final float period, warning, active;
    private final int damage;
    private final boolean thermal;
    private float elapsed;
    private boolean hit;

    public PlatformHazard(String propId, float x, float y, float halfWidth, float height, float period,
                          float warning, float active, int damage, boolean thermal) {
        this(propId, x, y, halfWidth, height, period, warning, active, damage, thermal, null);
    }

    public PlatformHazard(String propId, float x, float y, float halfWidth, float height, float period,
                          float warning, float active, int damage, boolean thermal, String disabledBy) {
        if (halfWidth <= 0 || height <= 0 || warning <= 0 || active <= 0 || period <= warning + active || damage <= 0) {
            throw new IllegalArgumentException("Thông số bẫy không hợp lệ: " + propId);
        }
        this.x = x;
        this.y = y;
        this.halfWidth = halfWidth;
        this.height = height;
        this.period = period;
        this.warning = warning;
        this.active = active;
        this.damage = damage;
        this.thermal = thermal;
        this.disabledBy = disabledBy;
    }

    public void step(PlatformMotion motion, DungeonEncounter encounter, DodgeAction dodge) {
        elapsed += PlatformMotion.STEP;
        if (elapsed >= period) {
            elapsed -= period;
            hit = false;
        }
        if (!hit && active() && Math.abs(motion.x() - x) < halfWidth + PlatformMotion.RADIUS
            && motion.y() > y - height && motion.y() - PlatformMotion.BODY_HEIGHT < y) {
            hit = encounter.receiveHazard(damage, thermal, dodge);
        }
    }

    public boolean active() { return elapsed >= period - active; }
    public boolean warning() { return !active() && elapsed >= period - active - warning; }

    public void reset() { elapsed = 0; hit = false; }
}
