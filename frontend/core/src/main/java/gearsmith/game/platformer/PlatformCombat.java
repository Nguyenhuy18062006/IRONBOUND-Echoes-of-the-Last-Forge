package gearsmith.game.platformer;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.RuneCast;

/** Bộ đệm đầu vào cho chuỗi ba đòn ở nhịp mô phỏng cố định. */
public final class PlatformCombat {
    private static final float BUFFER = 0.125f;
    private static final float LINK_GRACE = 0.20f;
    private final DungeonEncounter encounter;
    private final DungeonEncounter.Walkable space;
    private final ClassActions skills;
    private float buffered, linkRemaining;
    private int combo, thermalResistance;
    private boolean linkedInput, airborne, descending;

    public PlatformCombat(PlatformWorld world, PlatformMotion motion, DungeonEncounter encounter, DodgeAction dodge,
                          ClassSkill[] definitions, float ember) {
        this.encounter = encounter;
        space = new DungeonEncounter.Walkable() {
            @Override public boolean contains(float x, float y) { return world.openPoint(x, y); }

            @Override public boolean clearLine(float x, float y, float targetX, float targetY) {
                return world.clearLine(x, y, targetX, targetY);
            }

            @Override public float projectileFraction(float x, float y, float targetX, float targetY) {
                return world.projectileFraction(x, y, targetX, targetY);
            }

            @Override public boolean enemyStep(float fromX, float fromY, float toX, float toY) {
                return world.groundEnemyStep(fromX, fromY, toX, toY);
            }

            @Override public boolean sharesFloor(float fromX, float fromY, float toX, float toY) {
                return world.sharesFloor(fromX, fromY, toX, toY);
            }

            @Override public boolean patrol(float enemyX, float enemyY, float playerX, float playerY) {
                return Math.abs(playerY - enemyY) > 72;
            }
        };
        skills = new ClassActions(encounter, dodge, new ClassActions.Motion() {
            @Override public float x() { return motion.x(); }
            @Override public float y() { return motion.y(); }
            @Override public float aimX() { return motion.facing(); }
            @Override public float aimY() { return 0; }
            @Override public void slide(float distance) { motion.slide(distance); }
        }, space);
        skills.configure(definitions, ember);
    }

    public void step(PlatformMotion motion, DodgeAction dodge, boolean primary, boolean secondary,
                     boolean secondaryHeld, boolean guard, boolean reload) {
        float dt = PlatformMotion.STEP;
        skills.beginTick(dt);
        if (encounter.health() == 0) return;
        if (skills.casting() != null) {
            primary = secondary = secondaryHeld = guard = reload = false;
            buffered = linkRemaining = 0;
        }
        if (secondary || guard) {
            linkRemaining = buffered = 0;
        } else if (dodge.active()) {
            linkRemaining = 0;
            linkedInput = false;
            if (dodge.duration() - dodge.elapsed() > BUFFER) buffered = 0;
            else if (primary && encounter.primaryCooldownRemaining() <= BUFFER && !encounter.charging()) buffered = BUFFER;
        } else if (primary && encounter.primaryCooldownRemaining() <= BUFFER && !encounter.charging()) {
            buffered = BUFFER;
            linkedInput = combo > 0 && combo < 3 && linkRemaining > 0;
        }
        if (reload) encounter.tryReload(dodge);
        boolean wasSwinging = encounter.swinging();
        encounter.handleInput(dt, motion.facing(), 0, buffered > 0 || primary && encounter.counterReady(),
            secondary, secondaryHeld, guard, dodge);
        if (!wasSwinging && encounter.swinging()) {
            airborne = !motion.grounded();
            descending = motion.velocityY() > 100;
            if (encounter.heavySwing() || encounter.counterSwing()) {
                combo = 0;
                linkRemaining = 0;
            } else {
                combo = linkedInput ? combo + 1 : 1;
                linkRemaining = Math.max(encounter.swingDuration(), encounter.primaryCooldownRemaining()) + LINK_GRACE;
            }
            buffered = 0;
        }
        linkRemaining = Math.max(0, linkRemaining - dt);
        buffered = Math.max(0, buffered - dt);
        int previousHealth = encounter.health();
        encounter.thermalResistance(thermalResistance + skills.currentThermalResistance());
        encounter.step(dt, motion.x(), motion.y(), dodge, space, motion.grounded() && !airborne);
        skills.finishTick(dt, previousHealth);
        if (encounter.hurt() && !encounter.guarding()) {
            linkRemaining = buffered = 0;
            if (!encounter.swinging()) combo = 0;
        }
    }

    public boolean castRune(RuneCast rune, PlatformMotion motion, DodgeAction dodge) {
        if (encounter.health() == 0 || encounter.actionLocked() || encounter.reloading() || skills.casting() != null
            || dodge.active() || motion.climbing() || skills.ember() < rune.ember) return false;
        if (!encounter.castRune(rune, motion.x(), motion.y(), motion.facing(), 0, space)) return false;
        skills.spendEmber(rune.ember);
        clearInput();
        return true;
    }

    public void thermalResistance(int value) { thermalResistance = value; }

    public int combo() { return combo; }
    public void clearInput() {
        buffered = linkRemaining = 0;
        linkedInput = false;
        encounter.cancelCharge();
    }
    public ClassActions skills() { return skills; }
    public boolean airborne() { return airborne; }
    public boolean descending() { return descending; }
}
