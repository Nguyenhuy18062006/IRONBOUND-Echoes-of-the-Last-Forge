package gearsmith.game.combat;

import com.badlogic.gdx.utils.JsonValue;

public final class ClassSkill {
    public enum Action { AREA, BREAKER, RIPOSTE, GUARD, PIERCE, SLIDE, MINE, MIST }

    public final String id, name, school;
    public final Action action;
    public final int unlockLevel, ammunition, targets, defense, mines, thermalResistance;
    public final float multiplier, radius, range, stamina, ember, cooldown, duration, penetration, distance;

    public ClassSkill(JsonValue value) {
        id = value.getString("id");
        name = value.getString("nameVi");
        school = value.getString("requiresWeaponSchool", null);
        action = action(value.getString("action"));
        unlockLevel = value.getInt("unlockLevel");
        JsonValue params = value.require("params");
        ammunition = params.getInt("ammoCost", 0);
        targets = params.getInt("maxTargets", 1);
        defense = params.getInt("defenseAdd", 0);
        mines = params.getInt("maxActiveTraps", 0);
        thermalResistance = params.getInt("thermalResistAddPct", 0);
        multiplier = params.getFloat("attackMultiplier", 1);
        radius = params.getFloat("radiusPx", 0);
        range = params.getFloat("rangePx", 0);
        stamina = params.getFloat("staminaCost", 0);
        ember = params.getFloat("emberCost", 0);
        cooldown = params.getFloat("cooldownSec");
        duration = params.getFloat("durationSec", params.getFloat("expiresSec", 0));
        penetration = params.getFloat("armorPenetrationPct", params.getFloat("defenseReductionPct", 0)) / 100;
        distance = params.getFloat("distancePx", 0);
    }

    private static Action action(String id) {
        switch (id) {
            case "aoe_damage": return Action.AREA;
            case "armor_debuff": return Action.BREAKER;
            case "counter_attack": return Action.RIPOSTE;
            case "temporary_guard_buff": return Action.GUARD;
            case "piercing_shot": return Action.PIERCE;
            case "reposition_shot": return Action.SLIDE;
            case "deploy_trap": return Action.MINE;
            case "support_zone": return Action.MIST;
            default: throw new IllegalArgumentException("Kỹ năng chưa có hành vi: " + id);
        }
    }
}
