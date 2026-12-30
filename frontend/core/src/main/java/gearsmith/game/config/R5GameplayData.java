package gearsmith.game.config;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.progression.LevelProgression;
import java.util.HashMap;
import java.util.Map;

/** Chuy?n th?ng s? R5 canonical th?nh d? li?u nh?p c?a m? ph?ng. */
public final class R5GameplayData {
    private R5GameplayData() {}

    public static String spawnId(String scene, JsonValue spawn) {
        JsonValue foot = spawn.require("foot");
        return spawn.getString("id", scene + "/" + spawn.getString("asset") + "/" + foot.getInt(0) + "," + foot.getInt(1));
    }

    public static Map<String, Integer> readRewards(JsonValue rewards) {
        Map<String, Integer> result = new HashMap<String, Integer>();
        for (JsonValue entry : rewards) result.put(entry.name, entry.asInt());
        return result;
    }

    public static DungeonEncounter.Rat readEnemy(JsonValue profile, float x, float y, DungeonEncounter encounter) {
        JsonValue attacks = profile.require("attacks");
        EnemyAttack[] result = new EnemyAttack[attacks.size];
        int index = 0;
        String asset = profile.getString("enemyAssetId");
        for (JsonValue attack : attacks) {
            JsonValue zone = attack.require("hitZone");
            EnemyAttack.Shape shape;
            switch (zone.getString("shape")) {
                case "lane": shape = EnemyAttack.Shape.LANE; break;
                case "cone": shape = EnemyAttack.Shape.CONE; break;
                case "circle": shape = EnemyAttack.Shape.CIRCLE; break;
                case "ring": shape = EnemyAttack.Shape.RING; break;
                default: throw new IllegalArgumentException("Không nhận diện được vùng đòn " + attack.getString("id"));
            }
            float range = zone.getFloat("radiusPx", zone.getFloat("lengthPx", zone.getFloat("outerRadiusPx", 0)));
            String attackId = attack.getString("id");
            JsonValue status = attack.get("status");
            result[index++] = new EnemyAttack(attackId, shape, attack.getInt("rawDamage"),
                attack.getFloat("telegraphMs") / 1000, "enemy.rat".equals(asset) ? encounter.attackRecovery() : attack.getFloat("recoveryMs") / 1000,
                range, zone.getFloat("widthPx", 0), zone.getFloat("angleDeg", 0), zone.getFloat("innerRadiusPx", 0),
                "telegraphed_target".equals(zone.getString("origin")), "blockable".equals(attack.getString("guardRule")),
                status == null ? 0 : status.getFloat("percent") / 100, status == null ? 0 : status.getFloat("durationSec"),
                "final.double".equals(attackId) ? 0.55f : 0, "thermal".equals(attack.getString("damageType")));
        }
        DungeonEncounter.Rat enemy = new DungeonEncounter.Rat(asset, x, y, profile.getInt("maxHp"), profile.getInt("defense"),
            profile.getFloat("moveSpeedPxPerSec"), result, encounter.attackLead());
        JsonValue phases = profile.get("phases");
        if (phases != null) {
            float[] minimumHp = new float[phases.size];
            EnemyAttack[][] actionsByPhase = new EnemyAttack[phases.size][];
            index = 0;
            for (JsonValue phase : phases) {
                minimumHp[index] = phase.getFloat("hpPctMinExclusive");
                String[] ids = phase.require("attackIds").asStringArray();
                EnemyAttack[] actions = new EnemyAttack[ids.length];
                for (int i = 0; i < ids.length; i++) {
                    for (EnemyAttack attack : result) if (ids[i].equals(attack.id)) actions[i] = attack;
                }
                actionsByPhase[index++] = actions;
            }
            enemy.configurePhases(minimumHp, actionsByPhase);
        }
        return enemy;
    }

    public static LevelProgression readProgression(JsonValue levels) {
        LevelProgression.Level[] table = new LevelProgression.Level[levels.size];
        int index = 0;
        for (JsonValue level : levels) {
            JsonValue bonus = level.get("bonusStats");
            table[index++] = new LevelProgression.Level(level.getInt("level"), level.getInt("totalXpRequired"),
                bonus.getInt("maxHp"), bonus.getInt("maxStamina"), bonus.getInt("attack"), bonus.getInt("defense"), bonus.getInt("maxEmber", 0));
        }
        return new LevelProgression(table);
    }

    public static DungeonEncounter readCombat(JsonValue data, float[][] feet, JsonValue hero, String nativeSchool) {
        JsonValue actions = data.require("actions"), profiles = data.require("combat"), sprites = data.require("assets");
        JsonValue stats = hero == null ? profiles.get("smith") : hero.require("stats");
        JsonValue primary = hero == null ? actions.get("smithPrimary") : hero.require("primaryAttack");
        JsonValue contacts = actions.get("contactFrames");
        JsonValue attack = sprites.require("hero.attack").require("animations").require("attack");
        DungeonEncounter.Hammer hammer = new DungeonEncounter.Hammer(stats.getInt("attack"),
            primary.getInt("maxTargets", primary.getInt("maxTargetsPerProjectile", 1)),
            primary.getFloat("rangePx"), primary.getFloat("cooldownMs") / 1000f,
            duration(attack), contacts.getInt("hero.attack") / attack.getFloat("fps"),
            primary.getFloat("attackMultiplier", primary.getFloat("attackMultiplierPerProjectile", 1)), stats.getFloat("critChancePct") / 100f,
            stats.getFloat("critDamageMultiplier"));
        JsonValue stances = sprites.require("hero.guard_parry_heavy").require("animations");
        JsonValue charge = actions.get("heavy");
        JsonValue release = stances.get("heavy_release");
        JsonValue multipliers = charge.get("damageMultiplierRange");
        DungeonEncounter.Heavy heavy = new DungeonEncounter.Heavy(charge.getFloat("minChargeMs") / 1000f,
            charge.getFloat("maxChargeMs") / 1000f, charge.getFloat("staminaCost"),
            multipliers.getFloat(0), multipliers.getFloat(1), duration(release),
            charge.getInt("contactFrameIndex") / release.getFloat("fps"));
        JsonValue blocking = actions.get("guard");
        DungeonEncounter.Guard guard = new DungeonEncounter.Guard(blocking.getFloat("staminaCostPerBlockedHit"),
            blocking.getFloat("damageMitigationRatio"), duration(stances.get("guard_hit")),
            blocking.getBoolean("frontOnly"), blocking.getBoolean("breakWhenNoStamina"));
        JsonValue parryRule = actions.get("parry");
        JsonValue counter = stances.get(parryRule.getString("animation"));
        DungeonEncounter.Parry parry = new DungeonEncounter.Parry(parryRule.getFloat("windowMsFromGuardInput") / 1000f,
            parryRule.getFloat("staminaCost"), parryRule.getFloat("successStaggerMs") / 1000f, duration(counter),
            parryRule.getInt("contactFrameIndex") / counter.getFloat("fps"));
        JsonValue rat = profiles.get("rat");
        JsonValue lunge = rat.get("attacks").get(0);
        JsonValue hitZone = lunge.get("hitZone");
        JsonValue ratAttack = sprites.require("enemy.rat").require("animations").require("attack");
        float lead = contacts.getInt("enemy.rat") / ratAttack.getFloat("fps");
        DungeonEncounter.Lunge enemy = new DungeonEncounter.Lunge(rat.getInt("maxHp"), rat.getInt("defense"),
            lunge.getInt("rawDamage"), rat.getFloat("moveSpeedPxPerSec"), lunge.getFloat("telegraphMs") / 1000f,
            duration(ratAttack) - lead + lunge.getFloat("recoveryMs") / 1000f,
            hitZone.getFloat("lengthPx"), hitZone.getFloat("widthPx"), lead);
        DungeonEncounter encounter = new DungeonEncounter(hammer, heavy, guard, parry, enemy, stats.getInt("maxHp"),
            stats.getInt("defense"), feet);
        if ("firearm".equals(nativeSchool) || "alchemy".equals(nativeSchool)) {
            JsonValue resource = hero.require("resource");
            float range = primary.getFloat("rangePx");
            // Vận tốc trình diễn của đạn và bình dựa trên tầm bắn và nhịp đòn; không lấy từ kích thước sprite.
            float travel = primary.getFloat("cooldownMs") / ("firearm".equals(nativeSchool) ? 4000 : 1500);
            encounter.useProjectileWeapon(new DungeonEncounter.ProjectileWeapon(primary.getInt("projectiles", 1),
                primary.getInt("ammoCost", 0), resource.getInt("capacity", 0), range / travel,
                primary.getFloat("splashRadiusPx", 0), actions.require("smithPrimary").getFloat("rangePx"),
                resource.getFloat("reloadMs", 0) / 1000f));
        }
        return encounter;
    }

    private static float duration(JsonValue clip) {
        return clip.get("frames").size / clip.getFloat("fps");
    }

    public static void configureSharedWeapon(DungeonEncounter encounter, JsonValue profile, JsonValue stats) {
        JsonValue primary = profile.require("primary"), secondary = profile.require("secondary");
        float range = primary.getFloat("rangePx"), cooldown = primary.getFloat("cooldownMs") / 1000;
        DungeonEncounter.Hammer swing = new DungeonEncounter.Hammer(stats.getInt("attack"), primary.getInt("maxTargets"), range,
            cooldown, 0.38f, 0.19f, primary.getFloat("attackMultiplier"), stats.getFloat("critChancePct") / 100,
            stats.getFloat("critDamageMultiplier"), primary.getFloat("staminaCost"));
        float charge = secondary.getFloat("chargeMs") / 1000;
        float multiplier = secondary.getFloat("attackMultiplier");
        DungeonEncounter.Heavy heavy = new DungeonEncounter.Heavy(charge, charge, secondary.getFloat("staminaCost", 0),
            multiplier, multiplier, 0.42f, 0.14f);
        encounter.sharedWeapon(swing, heavy, secondary.getFloat("rangePx"), secondary.getFloat("radiusPx", 0),
            secondary.getFloat("cooldownMs") / 1000, secondary.getFloat("emberCost", 0), secondary.getInt("maxTargets"), range / (cooldown / 2));
    }
}
