package gearsmith.game.combat;

/** Đòn búa và nhóm chuột ở lối vào hầm. Mọi tọa độ đều tính từ chân. */
public final class DungeonEncounter {
    private static final float HURT_IMMUNITY = 0.30f;
    private static final float RAT_SPACING = 15f;

    private final Hammer hammer;
    private final Heavy heavy;
    private final Guard guard;
    private final Parry parry;
    private final Lunge lunge;
    private final Rat[] rats;
    private final int baseMaxHealth, baseDefense;
    private int health, maxHealth, defense, attack;
    private float hurtRemaining, hammerRemaining, hammerCooldown, hammerX, hammerY;
    private float chargeTime, swingDuration, swingContact, swingMultiplier, guardElapsed, guardHitRemaining;
    private float counterRemaining;
    private boolean charging, heavySwing, counterSwing, guarding, guardBroken;
    private boolean hammerHit, ratContact, parryHit;

    public DungeonEncounter(Hammer hammer, Heavy heavy, Guard guard, Parry parry, Lunge lunge,
                            int maxHealth, int defense, float[][] spawns) {
        this.hammer = hammer;
        this.heavy = heavy;
        this.guard = guard;
        this.parry = parry;
        this.lunge = lunge;
        this.baseMaxHealth = maxHealth;
        this.baseDefense = defense;
        rats = new Rat[spawns.length];
        for (int i = 0; i < spawns.length; i++) {
            rats[i] = new Rat(spawns[i][0], spawns[i][1], lunge.health);
        }
        reset();
    }

    public void reset() {
        health = maxHealth = baseMaxHealth;
        defense = baseDefense;
        attack = hammer.attack;
        hurtRemaining = hammerRemaining = hammerCooldown = guardHitRemaining = guardElapsed = chargeTime = 0;
        swingDuration = swingContact = swingMultiplier = 0;
        counterRemaining = 0;
        charging = heavySwing = counterSwing = guarding = guardBroken = false;
        for (Rat rat : rats) {
            rat.x = rat.spawnX;
            rat.y = rat.spawnY;
            rat.hp = lunge.health;
            rat.facing = -1;
            rat.windup = rat.recovery = rat.stagger = rat.hurt = rat.defeat = 0;
        }
    }

    public void applyLevelBonuses(int hpBonus, int attackBonus, int defenseBonus) {
        int cap = baseMaxHealth + hpBonus;
        if (health > 0) health = Math.min(cap, health + Math.max(0, cap - maxHealth));
        maxHealth = cap;
        attack = hammer.attack + attackBonus;
        defense = baseDefense + defenseBonus;
    }

    public void leaveRoom() {
        guarding = guardBroken = false;
        hurtRemaining = guardHitRemaining = guardElapsed = counterRemaining = 0;
        for (Rat rat : rats) rat.windup = 0;
    }

    public void handleInput(float dt, float aimX, float aimY, boolean attackPressed,
                            boolean chargePressed, boolean chargeHeld, boolean guardHeld, DodgeAction dodge) {
        if (!guardHeld) guardBroken = false;
        if (attackPressed && counterRemaining > 0 && !dodge.active() && !actionLocked()) {
            counterRemaining = 0;
            guarding = false;
            hammerX = aimX;
            hammerY = aimY;
            swing(parry.duration, parry.contact, hammer.multiplier, false);
            counterSwing = true;
            return;
        }
        guarding = guardHeld && !guardBroken && !dodge.active() && !actionLocked();
        if (guarding) {
            guardElapsed += dt;
            hammerX = aimX;
            hammerY = aimY;
            return;
        }
        guardElapsed = 0;
        if (dodge.active() || swinging()) return;
        if (charging) {
            if (chargeHeld) {
                chargeTime = Math.min(heavy.maxCharge, chargeTime + dt);
            } else {
                charging = false;
                if (chargeTime >= heavy.minCharge && dodge.spend(heavy.cost)) {
                    float ratio = (chargeTime - heavy.minCharge) / (heavy.maxCharge - heavy.minCharge);
                    swing(heavy.duration, heavy.contact, heavy.minDamage + (heavy.maxDamage - heavy.minDamage) * ratio,
                        true);
                }
            }
            return;
        }
        if (hammerCooldown > 0) return;
        if (chargePressed) {
            if (!chargeHeld) return;
            hammerX = aimX;
            hammerY = aimY;
            charging = true;
            chargeTime = dt;
        } else if (attackPressed) {
            hammerX = aimX;
            hammerY = aimY;
            swing(hammer.duration, hammer.contact, hammer.multiplier, false);
        }
    }

    private void swing(float duration, float contact, float multiplier, boolean charged) {
        hammerRemaining = swingDuration = duration;
        hammerCooldown = hammer.cooldown;
        swingContact = contact;
        swingMultiplier = multiplier;
        heavySwing = charged;
        counterSwing = false;
    }

    public void step(float dt, float x, float y, DodgeAction dodge, Walkable walkable) {
        hammerHit = ratContact = parryHit = false;
        if (health == 0) return;
        hurtRemaining = Math.max(0, hurtRemaining - dt);
        guardHitRemaining = Math.max(0, guardHitRemaining - dt);
        counterRemaining = Math.max(0, counterRemaining - dt);
        hammerCooldown = Math.max(0, hammerCooldown - dt);
        float before = hammerElapsed();
        hammerRemaining = Math.max(0, hammerRemaining - dt);
        if (before < swingContact && hammerElapsed() >= swingContact) strike(x, y, walkable);

        boolean attackQueued = false;
        for (Rat rat : rats) attackQueued |= rat.hp > 0 && rat.windup > 0;
        for (Rat rat : rats) {
            if (rat.hp == 0) {
                rat.defeat += dt;
                continue;
            }
            rat.hurt = Math.max(0, rat.hurt - dt);
            if (rat.stagger > 0) {
                rat.stagger = Math.max(0, rat.stagger - dt);
                continue;
            }
            if (rat.windup > 0) {
                rat.windup -= dt;
                if (rat.windup <= 0) {
                    ratContact = true;
                    rat.recovery = lunge.recovery;
                    float dx = x - rat.x, dy = y - rat.y;
                    float along = dx * rat.aimX + dy * rat.aimY;
                    float across = dx * rat.aimY - dy * rat.aimX;
                    if (along >= 0 && along <= lunge.length && Math.abs(across) <= lunge.halfWidth
                        && hurtRemaining == 0 && !dodge.invulnerable() && clearLine(rat.x, rat.y, x, y, walkable)) {
                        receiveHit(rat, dx, dy, dodge);
                    }
                }
                continue;
            }
            rat.recovery = Math.max(0, rat.recovery - dt);
            if (rat.recovery > 0 || health == 0) continue;
            float dx = x - rat.x, dy = y - rat.y;
            float distance = length(dx, dy);
            if (!attackQueued && distance <= lunge.length && clearLine(rat.x, rat.y, x, y, walkable)) {
                rat.aimX = distance == 0 ? rat.facing : dx / distance;
                rat.aimY = distance == 0 ? 0 : dy / distance;
                rat.facing = rat.aimX < 0 ? -1 : 1;
                rat.windup = lunge.windup;
                attackQueued = true;
            } else if (distance > lunge.length * 0.65f) {
                if (dx != 0) rat.facing = dx < 0 ? -1 : 1;
                float step = Math.min(distance, lunge.speed * dt);
                moveRat(rat, dx / distance * step, dy / distance * step, walkable);
            }
        }
    }

    private void receiveHit(Rat rat, float dx, float dy, DodgeAction dodge) {
        int amount = damage(lunge.damage, 1, defense);
        if (guarding && (!guard.frontOnly || -dx * hammerX - dy * hammerY >= 0)) {
            if (guardElapsed < parry.window && dodge.spend(parry.cost)) {
                rat.recovery = 0;
                rat.stagger = parry.stagger;
                counterRemaining = parry.stagger;
                guardElapsed = parry.window;
                parryHit = true;
                return;
            }
            if (dodge.spend(guard.cost)) {
                guardHitRemaining = guard.hitDuration;
                amount = Math.max(1, Math.round(amount * (1 - guard.mitigation)));
            } else if (guard.breakWhenEmpty) {
                guardBroken = true;
                guarding = false;
            }
        }
        health = Math.max(0, health - amount);
        hurtRemaining = HURT_IMMUNITY;
    }

    private void strike(float x, float y, Walkable walkable) {
        int targets = 0;
        for (Rat rat : rats) {
            if (rat.hp == 0) continue;
            float dx = rat.x - x, dy = rat.y - y;
            if (dx * hammerX + dy * hammerY < 0 || length(dx, dy) > hammer.range
                || !clearLine(x, y, rat.x, rat.y, walkable)) continue;
            float critical = Math.random() < hammer.critChance ? hammer.critMultiplier : 1;
            rat.hp = Math.max(0, rat.hp - damage(attack, swingMultiplier * critical, lunge.defense));
            hammerHit = true;
            rat.hurt = HURT_IMMUNITY;
            if (rat.hp == 0) rat.windup = 0;
            if (++targets == hammer.maxTargets) break;
        }
    }

    private void moveRat(Rat rat, float dx, float dy, Walkable walkable) {
        if (openForRat(rat, rat.x + dx, rat.y + dy, walkable)) {
            rat.x += dx;
            rat.y += dy;
        } else if (dx != 0 && openForRat(rat, rat.x + dx, rat.y, walkable)) {
            rat.x += dx;
        } else if (dy != 0 && openForRat(rat, rat.x, rat.y + dy, walkable)) {
            rat.y += dy;
        } else if (openForRat(rat, rat.x - dy, rat.y + dx, walkable)) {
            rat.x -= dy;
            rat.y += dx;
        } else if (openForRat(rat, rat.x + dy, rat.y - dx, walkable)) {
            rat.x += dy;
            rat.y -= dx;
        }
    }

    private boolean openForRat(Rat rat, float x, float y, Walkable walkable) {
        if (!walkable.contains(x, y)) return false;
        for (Rat other : rats) {
            if (other != rat && other.hp > 0 && length(x - other.x, y - other.y) < RAT_SPACING
                && length(x - other.x, y - other.y) < length(rat.x - other.x, rat.y - other.y)) return false;
        }
        return true;
    }

    private static boolean clearLine(float x, float y, float targetX, float targetY, Walkable walkable) {
        float dx = targetX - x, dy = targetY - y;
        int samples = (int) Math.ceil(length(dx, dy) / 4f);
        for (int i = 1; i < samples; i++) {
            if (!walkable.contains(x + dx * i / samples, y + dy * i / samples)) return false;
        }
        return true;
    }

    private static int damage(int attack, float multiplier, int defense) {
        return Math.max(1, Math.round(attack * multiplier * 100 / (100 + defense)));
    }

    private static float length(float dx, float dy) {
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    public boolean swinging() { return hammerRemaining > 0; }
    public boolean actionLocked() { return swinging() || charging; }
    public boolean charging() { return charging; }
    public float chargeTime() { return chargeTime; }
    public boolean heavySwing() { return swinging() && heavySwing; }
    public boolean counterSwing() { return swinging() && counterSwing; }
    public boolean counterReady() { return counterRemaining > 0; }
    public float hammerElapsed() { return swingDuration - hammerRemaining; }
    public boolean guarding() { return guarding; }
    public float guardElapsed() { return guardElapsed; }
    public float guardHitElapsed() { return guard.hitDuration - guardHitRemaining; }
    public boolean guardHit() { return guardHitRemaining > 0; }
    public boolean hammerHit() { return hammerHit; }
    public boolean ratContact() { return ratContact; }
    public boolean parryHit() { return parryHit; }
    public int health() { return health; }
    public int maxHealth() { return maxHealth; }
    public float hurtElapsed() { return HURT_IMMUNITY - hurtRemaining; }
    public boolean hurt() { return hurtRemaining > 0; }
    public Rat[] rats() { return rats; }
    public float laneLength() { return lunge.length; }
    public float laneWidth() { return lunge.halfWidth * 2; }
    public float attackLead() { return lunge.attackLead; }
    public float attackRecovery() { return lunge.recovery; }

    public boolean cleared() {
        for (Rat rat : rats) if (rat.hp > 0) return false;
        return true;
    }

    public interface Walkable {
        boolean contains(float x, float y);
    }

    public static final class Rat {
        final float spawnX, spawnY;
        public float x, y, aimX, aimY, windup, recovery, stagger, hurt, defeat;
        public int facing, hp;

        Rat(float x, float y, int hp) {
            spawnX = this.x = x;
            spawnY = this.y = y;
            this.hp = hp;
        }
    }

    public static final class Hammer {
        final int attack, maxTargets;
        final float range, cooldown, duration, contact, multiplier, critChance, critMultiplier;

        public Hammer(int attack, int maxTargets, float range, float cooldown, float duration, float contact,
                      float multiplier, float critChance, float critMultiplier) {
            this.attack = attack;
            this.maxTargets = maxTargets;
            this.range = range;
            this.cooldown = cooldown;
            this.duration = duration;
            this.contact = contact;
            this.multiplier = multiplier;
            this.critChance = critChance;
            this.critMultiplier = critMultiplier;
        }
    }

    public static final class Lunge {
        final int health, defense, damage;
        final float speed, windup, recovery, length, halfWidth, attackLead;

        public Lunge(int health, int defense, int damage, float speed, float windup, float recovery,
                     float length, float width, float attackLead) {
            this.health = health;
            this.defense = defense;
            this.damage = damage;
            this.speed = speed;
            this.windup = windup;
            this.recovery = recovery;
            this.length = length;
        this.attackLead = attackLead;
            halfWidth = width / 2;
        }
    }

    public static final class Heavy {
        final float minCharge, maxCharge, cost, minDamage, maxDamage, duration, contact;

        public Heavy(float minCharge, float maxCharge, float cost, float minDamage, float maxDamage,
                     float duration, float contact) {
            this.minCharge = minCharge;
            this.maxCharge = maxCharge;
            this.cost = cost;
            this.minDamage = minDamage;
            this.maxDamage = maxDamage;
            this.duration = duration;
            this.contact = contact;
        }
    }

    public static final class Guard {
        final float cost, mitigation, hitDuration;
        final boolean frontOnly, breakWhenEmpty;

        public Guard(float cost, float mitigation, float hitDuration, boolean frontOnly, boolean breakWhenEmpty) {
            this.cost = cost;
            this.mitigation = mitigation;
            this.hitDuration = hitDuration;
            this.frontOnly = frontOnly;
            this.breakWhenEmpty = breakWhenEmpty;
        }
    }

    public static final class Parry {
        final float window, cost, stagger, duration, contact;

        public Parry(float window, float cost, float stagger, float duration, float contact) {
            this.window = window;
            this.cost = cost;
            this.stagger = stagger;
            this.duration = duration;
            this.contact = contact;
        }
    }
}
