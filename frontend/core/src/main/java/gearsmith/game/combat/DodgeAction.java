package gearsmith.game.combat;

/** Stamina và thời gian né dùng chung giữa mô phỏng và hiển thị. */
public final class DodgeAction {
    public enum Result { NONE, STARTED, COOLDOWN, STAMINA, BUSY }
    private float baseMaxStamina;
    private final float regenPerSecond, regenDelay, cost;
    private final float duration, cooldown, immunityStart, immunityEnd;
    private float maxStamina, stamina, regenRemaining, cooldownRemaining, remaining;

    public DodgeAction(float maxStamina, float regenPerSecond, float regenDelay, float cost,
                       float duration, float cooldown, float immunityStart, float immunityDuration) {
        this.baseMaxStamina = maxStamina;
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
        stamina = maxStamina = baseMaxStamina;
        regenRemaining = cooldownRemaining = remaining = 0;
    }

    public void applyLevelBonus(int bonus) {
        float cap = baseMaxStamina + bonus;
        stamina = Math.min(cap, stamina + Math.max(0, cap - maxStamina));
        maxStamina = cap;
    }

    public void applyGearCap(float base, int levelBonus) {
        baseMaxStamina = base;
        maxStamina = base + levelBonus;
        stamina = Math.min(stamina, maxStamina);
    }

    public boolean tryStart() {
        return request() == Result.STARTED;
    }

    public Result request() {
        if (active() || cooldownRemaining > 0) return Result.COOLDOWN;
        if (!spend(cost)) return Result.STAMINA;
        remaining = duration;
        cooldownRemaining = cooldown;
        return Result.STARTED;
    }

    public boolean spend(float amount) {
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

    public void endActiveDodge() {
        remaining = 0;
    }

    public float elapsed() {
        return duration - remaining;
    }

    public float duration() { return duration; }

    public float staminaFraction() {
        return stamina / maxStamina;
    }

    public float stamina() { return stamina; }

    public float maxStamina() { return maxStamina; }
    public float cooldownRemaining() { return cooldownRemaining; }

    public void restoreCooldown(float seconds) {
        cooldownRemaining = Math.max(0, Math.min(seconds, cooldown));
    }

    public void restoreStamina(float value, int levelBonus) {
        reset();
        applyLevelBonus(levelBonus);
        stamina = Math.max(0, Math.min(value, maxStamina));
    }

    public boolean invulnerable() {
        return active() && elapsed() >= immunityStart && elapsed() < immunityEnd;
    }
}
