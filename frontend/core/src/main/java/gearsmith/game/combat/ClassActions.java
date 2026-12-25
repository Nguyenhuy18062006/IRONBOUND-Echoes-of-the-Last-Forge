package gearsmith.game.combat;

import java.util.ArrayList;
import java.util.Arrays;

/** Thời điểm thi triển, chi phí và hiệu ứng của tám kỹ năng canonical. */
public final class ClassActions {
    public static final float RELEASE_TIME = 0.18f;
    public static final float CAST_TIME = 0.39f;

    public interface Motion {
        float x();
        float y();
        float aimX();
        float aimY();
        void slide(float distance);
    }

    private final DungeonEncounter combat;
    private final DodgeAction dodge;
    private final Motion motion;
    private final DungeonEncounter.Walkable walkable;
    private final ArrayList<Mine> mines = new ArrayList<>();
    private final float[] cooldowns = new float[2];
    private ClassSkill[] skills = new ClassSkill[0];
    private ClassSkill casting, committed;
    private int castingSlot;
    private float castTime, mistTime, mistX, mistY, mistRadius;
    private int mistResistance;
    private float ember, maximum;

    public ClassActions(DungeonEncounter combat, DodgeAction dodge, Motion motion, DungeonEncounter.Walkable walkable) {
        this.combat = combat;
        this.dodge = dodge;
        this.motion = motion;
        this.walkable = walkable;
        combat.configureEmber(this::spendEmber);
    }

    public void configure(ClassSkill[] definitions, float maximum) {
        skills = definitions;
        ember = this.maximum = maximum;
        Arrays.fill(cooldowns, 0);
    }

    public void clearRoom() {
        casting = committed = null;
        castTime = mistTime = 0;
        mines.clear();
    }

    public void capacity(float cap, boolean grantIncrease) {
        if (grantIncrease) ember += Math.max(0, cap - maximum);
        maximum = cap;
        ember = Math.min(ember, cap);
    }

    public boolean spendEmber(double amount) {
        if (ember < amount) return false;
        ember -= (float) amount;
        return true;
    }

    public void restoreEmber(float amount) { ember = Math.min(maximum, ember + amount); }
    public void refill() { ember = maximum; }
    public float ember() { return ember; }
    public float maximum() { return maximum; }
    public ClassSkill[] definitions() { return skills; }
    public ClassSkill casting() { return casting; }
    public ClassSkill committed() { return committed; }
    public float progress() { return Math.min(1, castTime / CAST_TIME); }
    public float cooldown(int index) { return cooldowns[index]; }
    public float[] snapshot() { return new float[] {ember, cooldowns[0], cooldowns[1]}; }

    public void restore(float[] pools) {
        if (pools.length == 0) return;
        ember = Math.min(maximum, pools[0]);
        cooldowns[0] = pools[1];
        cooldowns[1] = pools[2];
    }

    public void request(int slot, int level, String school) {
        if (combat.cleared() || casting != null || dodge.active() || slot < 0 || slot >= skills.length) return;
        ClassSkill skill = skills[slot];
        if (level < skill.unlockLevel || cooldowns[slot] > 0 || (skill.school != null && !skill.school.equals(school))
            || !combat.canUse(skill) || ember < skill.ember || dodge.stamina() < skill.stamina) return;
        if (skill.action == ClassSkill.Action.MINE && mines.size() >= skill.mines) return;
        casting = skill;
        castingSlot = slot;
        castTime = 0;
    }

    public void beginTick(float dt) {
        committed = null;
        if (combat.health() == 0) return;
        for (int i = 0; i < cooldowns.length; i++) cooldowns[i] = Math.max(0, cooldowns[i] - dt);
        mistTime = Math.max(0, mistTime - dt);
    }

    public void finishTick(float dt, int previousHealth) {
        if (combat.health() < previousHealth && castTime < RELEASE_TIME) casting = null;
        if (combat.health() == 0) return;
        advanceCast(dt);
        for (int i = mines.size() - 1; i >= 0; i--) {
            Mine mine = mines.get(i);
            mine.remaining -= dt;
            if (mine.remaining <= 0 || combat.skillStrike(mine.skill, mine.x, mine.y, 0, 0, walkable)) mines.remove(i);
        }
    }

    private void advanceCast(float dt) {
        if (casting == null) return;
        float before = castTime;
        castTime += dt;
        if (before < RELEASE_TIME && castTime >= RELEASE_TIME) {
            ClassSkill skill = casting;
            if (!combat.canUse(skill) || !dodge.spend(skill.stamina)) { casting = null; return; }
            ember -= skill.ember;
            combat.spendSkillAmmo(skill);
            cooldowns[castingSlot] = skill.cooldown;
            committed = skill;
            switch (skill.action) {
                case GUARD: combat.skillGuard(skill.defense, skill.duration); break;
                case SLIDE:
                    motion.slide(skill.distance);
                    combat.skillShot(skill, motion.x(), motion.y(), motion.aimX(), motion.aimY());
                    break;
                case PIERCE: combat.skillShot(skill, motion.x(), motion.y(), motion.aimX(), motion.aimY()); break;
                case MINE: mines.add(new Mine(skill, motion.x(), motion.y())); break;
                case MIST:
                    mistTime = skill.duration;
                    mistRadius = skill.radius;
                    mistResistance = skill.thermalResistance;
                    mistX = motion.x();
                    mistY = motion.y();
                    break;
                default: combat.skillStrike(skill, motion.x(), motion.y(), motion.aimX(), motion.aimY(), walkable); break;
            }
        }
        if (castTime >= CAST_TIME) casting = null;
    }

    public int currentThermalResistance() {
        float dx = motion.x() - mistX, dy = motion.y() - mistY;
        return mistTime > 0 && dx * dx + dy * dy <= mistRadius * mistRadius ? mistResistance : 0;
    }

    public Iterable<Mine> mines() { return mines; }
    public float mistTime() { return mistTime; }
    public float mistRadius() { return mistRadius; }
    public float mistX() { return mistX; }
    public float mistY() { return mistY; }

    public static final class Mine {
        public final float x, y;
        private final ClassSkill skill;
        private float remaining;

        private Mine(ClassSkill skill, float x, float y) {
            this.skill = skill;
            this.x = x;
            this.y = y;
            remaining = skill.duration;
        }
    }
}
