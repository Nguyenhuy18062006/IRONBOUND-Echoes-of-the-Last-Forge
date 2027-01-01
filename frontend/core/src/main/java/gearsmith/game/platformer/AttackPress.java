package gearsmith.game.platformer;

/** Phân loại một lần bấm thành tap hoặc giữ, không phát hai lệnh từ cùng lần bấm. */
public final class AttackPress {
    public static final float HOLD_SECONDS = 0.16f;
    private float elapsed;
    private boolean active, charging, blocked, tap, chargeStart;

    public void update(float dt, boolean pressed, boolean held) {
        tap = chargeStart = false;
        if (blocked) {
            if (!held) blocked = false;
            return;
        }
        if (pressed && !active) {
            active = true;
            elapsed = 0;
        }
        if (!active) return;
        if (!held) {
            tap = !charging;
            active = charging = false;
        } else if (!charging && !pressed) {
            elapsed += dt;
            if (elapsed >= HOLD_SECONDS) charging = chargeStart = true;
        }
    }

    public void cancel(boolean held) {
        active = charging = tap = chargeStart = false;
        blocked = held;
    }

    public boolean tap() { return tap; }
    public boolean chargeStart() { return chargeStart; }
    public boolean chargeHeld() { return charging; }
}
