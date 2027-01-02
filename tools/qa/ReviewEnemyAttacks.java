import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.config.R5GameplayData;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.progression.LevelProgression;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Kiểm đòn chính/phụ và các phase từ manifest trong một phòng mô phỏng cô lập. */
public final class ReviewEnemyAttacks {
    private static final JsonReader JSON = new JsonReader();
    private static final JsonValue BASE = JSON.parse(new FileHandle("frontend/assets/data/progression/rules.json"));
    private static final JsonValue DATA = JSON.parse(new FileHandle("frontend/assets/data/campaign.json"));
    private static final JsonValue CAMPAIGN = DATA.require("campaign");
    private static final float FLOOR = 610;

    public static void main(String[] args) {
        int failed = 0;
        for (JsonValue profile : CAMPAIGN.require("enemies")) {
            if (args.length != 0 && !args[0].equals(profile.name)) continue;
            if (!replay(profile)) failed++;
        }
        if (failed > 0) throw new AssertionError("Chưa đạt nghiệm thu cho " + failed + " loại địch");
    }

    private static boolean replay(JsonValue profile) {
        JsonValue hero = DATA.require("heroes").get(0);
        JsonValue stats = hero.require("stats");
        JsonValue levels = BASE.require("progression").require("levels");
        int preset = presetLevel(profile.name);
        LevelProgression progression = R5GameplayData.readProgression(levels);
        progression.award(levels.get(preset - 1).getInt("totalXpRequired"));
        LevelProgression.Level level = progression.current();
        PlatformWorld world = new PlatformWorld(1536, 720,
            new PlatformWorld.Surface[] {new PlatformWorld.Surface(0, FLOOR, 1536, 110, false)},
            new PlatformWorld.Ladder[0]);
        DungeonEncounter battle = R5GameplayData.readCombat(BASE, new float[][] {{800, FLOOR}}, hero, "hammer");
        DungeonEncounter.Rat enemy = R5GameplayData.readEnemy(profile, 800, FLOOR, battle);
        battle.activateEnemies(new DungeonEncounter.Rat[] {enemy});
        R5GameplayData.configureSharedWeapon(battle, CAMPAIGN.require("sharedProfiles").require("shared.bow"), stats);
        battle.applyLevelBonuses(level.hpBonus, level.attackBonus, level.defenseBonus);
        DodgeAction dodge = new DodgeAction(stats.getFloat("maxStamina"), 20, 0.45f, 20, 0.2f, 0.6f, 0.04f, 0.16f);
        dodge.applyLevelBonus(level.staminaBonus);
        PlatformMotion motion = new PlatformMotion(world, dodge, 710, FLOOR);
        JsonValue abilities = hero.require("abilities");
        PlatformCombat input = new PlatformCombat(world, motion, battle, dodge,
            new ClassSkill[] {new ClassSkill(abilities.get(0)), new ClassSkill(abilities.get(1))},
            stats.getFloat("maxEmber") + level.emberBonus);

        JsonValue phases = profile.get("phases");
        boolean closeGuard = "enemy.clockwork_guard".equals(profile.name);
        Set<String> seen = new LinkedHashSet<>();
        Set<String> needed = attackIds(profile, phases, 0);
        int phase = 0, repeats = 0;
        System.out.printf(Locale.ROOT, "START %s level=%d player=%d target=%d%n",
            profile.name, preset, battle.health(), enemy.hp);
        for (int tick = 0; tick < 21600 && battle.health() > 0 && enemy.hp > 0; tick++) {
            boolean phaseCovered = seen.containsAll(needed);
            float delta = enemy.x - motion.x(), distance = Math.abs(delta);
            int toward = delta >= 0 ? 1 : -1;
            boolean inside = enemy.attack != null
                && enemy.attack.hits(motion.x() - enemy.zoneX, motion.y() - enemy.zoneY, enemy.aimX, enemy.aimY);
            boolean threaten = inside && enemy.windup > 0 && enemy.windup < 0.18f;
            boolean guard = threaten && enemy.attack.blockable;
            boolean dash = threaten && !enemy.attack.blockable && enemy.windup < 0.12f;
            float near = phaseCovered ? 83 : closeGuard ? 12 : 34;
            float far = phaseCovered ? 138 : closeGuard ? 26 : 46;
            boolean nearEdge = motion.x() < 120 || motion.x() > world.width - 120;
            int move = distance > far ? toward : distance < near && !nearEdge ? -toward : 0;
            if (dash) move = nearEdge || distance < 70 ? toward : -toward;
            if (guard || phaseCovered && motion.facing() != toward && distance <= 145) move = toward;
            boolean shoot = phaseCovered && !threaten && (!inside || enemy.windup == 0 || enemy.windup > 0.48f)
                && motion.facing() == toward && distance <= 145 && move != -toward && !battle.actionLocked();
            motion.step(move, 0, false, false, false, dash && !battle.actionLocked(), 1.05f * (guard ? 0.36f : 1));
            boolean transforming = enemy.phaseTransition > 0;
            input.step(motion, dodge, shoot, false, false, guard, false);
            if (!transforming && enemy.phaseTransition > 0) {
                phase++;
                needed = attackIds(profile, phases, phase);
                seen.clear();
                System.out.printf(Locale.ROOT, "PHASE tick=%d phase=%d hp=%d%n", tick, phase + 1, enemy.hp);
            }
            if (enemy.attackActive && (seen.add(enemy.attack.id) || enemy.strikeNumber() == 2)) {
                if (enemy.strikeNumber() == 2) repeats++;
                System.out.printf(Locale.ROOT, "ACTIVE tick=%d phase=%d attack=%s strike=%d origin=%.1f,%.1f target=%d player=%d%n",
                    tick, phase + 1, enemy.attack.id, enemy.strikeNumber(), enemy.impactX(), enemy.impactY(), enemy.hp, battle.health());
            }
        }
        boolean pass = enemy.hp == 0 && battle.health() > 0 && seen.containsAll(needed)
            && (phases == null || phase == phases.size - 1 && repeats > 0);
        System.out.printf(Locale.ROOT, "%s %s phase=%d target=%d player=%d expected=%s seen=%s secondStrikes=%d%n",
            pass ? "PASS" : "FAIL", profile.name, phase + 1, enemy.hp, battle.health(), needed, seen, repeats);
        return pass;
    }

    private static Set<String> attackIds(JsonValue profile, JsonValue phases, int phase) {
        Set<String> ids = new LinkedHashSet<>();
        if (phases == null) {
            for (JsonValue attack : profile.require("attacks")) ids.add(attack.getString("id"));
        } else {
            for (JsonValue id : phases.get(phase).require("attackIds")) ids.add(id.asString());
        }
        return ids;
    }

    private static int presetLevel(String enemy) {
        switch (enemy) {
            case "enemy.jailer": return 7;
            case "enemy.grove_sentinel": return 10;
            case "enemy.furnace_overseer": return 14;
            case "enemy.final_forge_guardian": return 18;
            default: return 7;
        }
    }
}
