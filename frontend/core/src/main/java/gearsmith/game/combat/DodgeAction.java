package gearsmith.game.combat;

/** Stamina và thời gian né dùng chung giữa mô phỏng và hiển thị. */
public final class DodgeAction {
    private final float maxStamina, regenPerSecond, regenDelay, cost;
    private final float duration, cooldown, immunityStart, immunityEnd;
    private float stamina, regenRemaining, cooldownRemaining, remaining;

    public DodgeAction(float maxStamina, float regenPerSecond, float regenDelay, float cost,
                       float duration, float cooldown, float immunityStart, float immunityDuration) {
        this.maxStamina = maxStamina;
        this.regenPerSecond = regenPerSecond;
        this.regenDelay = regenDelay;
        this.cost = cost;
        this.duration = duration;
        this.cooldown = cooldown;
        this.immunityStart = immunityStart;
        immunityEnd = immunityStart + immunityDuration;
        reset();
    }

    public void reset() {
        stamina = maxStamina;
        regenRemaining = cooldownRemaining = remaining = 0;
    }

    public boolean tryStart() {
        if (active() || cooldownRemaining > 0 || !spend(cost)) return false;
        remaining = duration;
        cooldownRemaining = cooldown;
        return true;
    }

    boolean spend(float amount) {
        if (stamina < amount) return false;
        stamina -= amount;
        if (amount > 0) regenRemaining = regenDelay;
        return true;
    }

    public float advance(float dt) {
        float regenTime = Math.max(0, dt - regenRemaining);
        regenRemaining = Math.max(0, regenRemaining - dt);
        stamina = Math.min(maxStamina, stamina + regenTime * regenPerSecond);
        cooldownRemaining = Math.max(0, cooldownRemaining - dt);
        float activeTime = Math.min(dt, remaining);
        remaining -= activeTime;
        return activeTime;
    }

    public boolean active() {
        return remaining > 0;
    }

    public float elapsed() {
        return duration - remaining;
    }

    public float staminaFraction() {
        return stamina / maxStamina;
    }

    public boolean invulnerable() {
        return active() && elapsed() >= immunityStart && elapsed() < immunityEnd;
    }
}
