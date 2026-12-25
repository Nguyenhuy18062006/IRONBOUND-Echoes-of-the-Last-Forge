package gearsmith.game.application;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.progression.LevelProgression;

import java.util.Map;

/** Điều phối một phiên platformer theo bước 120 Hz. */
public final class PlatformSession {
    private final PlatformMotion motion;
    private final DodgeAction dodge;
    private final DungeonEncounter encounter;
    private final PlatformCombat combat;
    private final LevelProgression progression;
    private final Map<String, Integer> enemyXp;
    private final String weaponSchool;
    private final float moveScale, baseEmber;
    private final boolean safeArea;
    private final int[] enemyHealthBefore;
    private int healthBefore, healthAfterCombat;

    public PlatformSession(PlatformMotion motion, DodgeAction dodge, DungeonEncounter encounter, PlatformCombat combat,
                           LevelProgression progression, Map<String, Integer> enemyXp, String weaponSchool,
                           float moveScale, float baseEmber, boolean safeArea) {
        this.motion = motion;
        this.dodge = dodge;
        this.encounter = encounter;
        this.combat = combat;
        this.progression = progression;
        this.enemyXp = enemyXp;
        this.weaponSchool = weaponSchool;
        this.moveScale = moveScale;
        this.baseEmber = baseEmber;
        this.safeArea = safeArea;
        enemyHealthBefore = new int[encounter.rats().length];
    }

    public void move(int horizontal, int climb, boolean jump, boolean jumpHeld, boolean drop, boolean dash,
                     boolean guard, int skillSlot, int testLevel) {
        if (encounter.health() == 0) return;
        if (!safeArea && skillSlot >= 0 && !motion.climbing()) {
            combat.skills().request(skillSlot, Math.max(progression.current().number, testLevel), weaponSchool);
        }
        boolean casting = combat.skills().casting() != null;
        boolean locked = encounter.actionLocked() || casting;
        float moveFactor = guard ? 0.36f : locked ? 0.63f : 1;
        motion.step(casting ? 0 : horizontal, casting ? 0 : climb, jump && !casting, jumpHeld, drop && !casting,
            dash && !locked, moveScale * encounter.movementFactor() * moveFactor);
    }

    public void resolveCombat(boolean primary, boolean secondary, boolean secondaryHeld, boolean guard, boolean reload) {
        healthBefore = healthAfterCombat = encounter.health();
        if (safeArea) return;
        DungeonEncounter.Rat[] enemies = encounter.rats();
        for (int i = 0; i < enemies.length; i++) enemyHealthBefore[i] = enemies[i].hp;
        boolean onLadder = motion.climbing();
        combat.step(motion, dodge, primary && !onLadder, secondary && !onLadder, secondaryHeld, guard && !onLadder, reload);
        healthAfterCombat = encounter.health();
        for (int i = 0; i < enemies.length; i++) {
            DungeonEncounter.Rat enemy = enemies[i];
            if (enemy.hp == 0 && enemyHealthBefore[i] > 0) awardEnemyXp(enemy.assetId, i);
        }
    }

    public int healthBeforeCombat() { return healthBefore; }
    public int healthAfterCombat() { return healthAfterCombat; }
    public boolean enemyTookDamage(int index) { return encounter.rats()[index].hp < enemyHealthBefore[index]; }

    private void awardEnemyXp(String asset, int index) {
        LevelProgression.Level before = progression.current();
        progression.awardOnce(asset + "/" + index, enemyXp.get(asset));
        LevelProgression.Level after = progression.current();
        if (before == after) return;
        encounter.applyLevelBonuses(after.hpBonus, after.attackBonus, after.defenseBonus);
        dodge.applyLevelBonus(after.staminaBonus);
        combat.skills().capacity(baseEmber + after.emberBonus, true);
    }
}
