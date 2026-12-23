package gearsmith.game.combat;

import com.badlogic.gdx.utils.JsonValue;

public final class RuneCast {
    public final String id;
    public final float cooldown, ember, power, range, angle, duration, tickSeconds, slow, bossSlow, jumpRadius, falloff;
    public final int targets, tickDamage, shieldPercent;

    public RuneCast(JsonValue effect) {
        id = effect.getString("id");
        cooldown = effect.getFloat("cooldownSec");
        ember = effect.getFloat("emberCost");
        JsonValue params = effect.require("params");
        power = params.getFloat("attackMultiplier", 0);
        range = params.getFloat("rangePx", params.getFloat("radiusPx", 0));
        angle = params.getFloat("coneAngleDeg", 0);
        duration = params.getFloat("durationSec", 0);
        tickSeconds = params.getFloat("tickSec", 0);
        slow = params.getFloat("slowPct", 0) / 100;
        bossSlow = params.getFloat("bossSlowPct", 0) / 100;
        jumpRadius = params.getFloat("jumpRadiusPx", 0);
        falloff = params.getFloat("damageFalloffPctPerJump", 0) / 100;
        targets = params.getInt("maxTargets", 1);
        tickDamage = params.getInt("damagePerTick", 0);
        shieldPercent = params.getInt("shieldHpPctMax", 0);
    }
}
