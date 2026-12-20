package gearsmith.game.combat;

import java.util.ArrayList;
import java.util.List;

/** Đòn búa và nhóm chuột ở lối vào hầm. Mọi tọa độ đều tính từ chân. */
public final class DungeonEncounter {
    private static final float HURT_IMMUNITY = 0.30f;
    private static final float RAT_SPACING = 15f;

    private final Hammer hammer;
    private final Heavy heavy;
    private final Guard guard;
    private final Parry parry;
    private final Lunge lunge;
    private Rat[] rats;
    private final int baseMaxHealth, baseDefense;
    private int health, maxHealth, defense, attack;
    private float hurtRemaining, hammerRemaining, hammerCooldown, hammerX, hammerY;
    private float chargeTime, swingDuration, swingContact, swingMultiplier, guardElapsed, guardHitRemaining;
    private float counterRemaining;
    private boolean charging, heavySwing, counterSwing, guarding, guardBroken;
    private boolean hammerHit, ratContact, parryHit;
    private ProjectileWeapon projectileWeapon;
    private final List<Projectile> projectiles = new ArrayList<>();
    private int ammunition;
    private float reloadRemaining;
    private boolean projectileFired, reloadCommitted;
    private String enemyImpact, enemyWarning;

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
            rats[i] = new Rat("enemy.rat", spawns[i][0], spawns[i][1], lunge.health, lunge.defense, lunge.speed,
                new EnemyAttack[] {lunge.attack}, lunge.attackLead);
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
        ammunition = projectileWeapon == null ? 0 : projectileWeapon.capacity;
        reloadRemaining = 0;
        projectiles.clear();
        charging = heavySwing = counterSwing = guarding = guardBroken = false;
        resetEnemies();
    }

    public void resetEnemies() {
        for (Rat rat : rats) rat.reset();
    }

    public void activateEnemies(Rat[] enemies) {
        leaveRoom();
        rats = enemies;
    }

    public void restorePools(int hp, int ammo) {
        health = Math.max(0, Math.min(hp, maxHealth));
        ammunition = Math.max(0, Math.min(ammo, magazineCapacity()));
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
        projectiles.clear();
        reloadRemaining = 0;
    }

    public void useProjectileWeapon(ProjectileWeapon weapon) {
        projectileWeapon = weapon;
        ammunition = weapon.capacity;
    }

    public void tryReload(DodgeAction dodge) {
        if (projectileWeapon != null && projectileWeapon.capacity > ammunition && !dodge.active()
            && !actionLocked() && !guarding && health > 0) reloadRemaining = projectileWeapon.reloadSeconds;
    }

    public void handleInput(float dt, float aimX, float aimY, boolean attackPressed,
                            boolean chargePressed, boolean chargeHeld, boolean guardHeld, DodgeAction dodge) {
        if (reloadRemaining > 0) {
            if (dodge.active() || guardHeld) reloadRemaining = 0;
            else return;
        }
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
                if (chargeTime >= heavy.minCharge && canFire() && dodge.spend(heavy.cost)) {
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
        } else if (attackPressed && canFire()) {
            hammerX = aimX;
            hammerY = aimY;
            swing(hammer.duration, hammer.contact, hammer.multiplier, false);
        }
    }

    private boolean canFire() {
        return projectileWeapon == null || ammunition >= projectileWeapon.ammoCost;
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
        projectileFired = reloadCommitted = false;
        enemyImpact = enemyWarning = null;
        if (health == 0) return;
        if (reloadRemaining > 0) {
            reloadRemaining = Math.max(0, reloadRemaining - dt);
            if (reloadRemaining == 0) {
                ammunition = projectileWeapon.capacity;
                reloadCommitted = true;
            }
        }
        hurtRemaining = Math.max(0, hurtRemaining - dt);
        guardHitRemaining = Math.max(0, guardHitRemaining - dt);
        counterRemaining = Math.max(0, counterRemaining - dt);
        hammerCooldown = Math.max(0, hammerCooldown - dt);
        float before = hammerElapsed();
        hammerRemaining = Math.max(0, hammerRemaining - dt);
        if (before < swingContact && hammerElapsed() >= swingContact) {
            if (projectileWeapon != null && !counterSwing) fire(x, y);
            else strike(x, y, walkable);
        }
        stepProjectiles(dt, walkable);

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
                    enemyImpact = rat.attack.id;
                    rat.recovery = rat.attack.recovery;
                    float dx = x - rat.x, dy = y - rat.y;
                    if (rat.attack.hits(x - rat.zoneX, y - rat.zoneY, rat.aimX, rat.aimY)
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
            EnemyAttack next = rat.nextAttack(distance);
            if (!attackQueued && next != null && clearLine(rat.x, rat.y, x, y, walkable)) {
                rat.aimX = distance == 0 ? rat.facing : dx / distance;
                rat.aimY = distance == 0 ? 0 : dy / distance;
                rat.facing = rat.aimX < 0 ? -1 : 1;
                rat.attack = next;
                enemyWarning = next.id;
                rat.zoneX = next.targetCentered ? x : rat.x;
                rat.zoneY = next.targetCentered ? y : rat.y;
                rat.windup = next.windup;
                rat.attackCursor++;
                attackQueued = true;
            } else if (distance > rat.attacks[0].triggerDistance() * 0.65f) {
                if (dx != 0) rat.facing = dx < 0 ? -1 : 1;
                float step = Math.min(distance, rat.speed * dt);
                moveRat(rat, dx / distance * step, dy / distance * step, walkable);
            }
        }
    }

    private void receiveHit(Rat rat, float dx, float dy, DodgeAction dodge) {
        int amount = damage(rat.attack.damage, 1, defense);
        if (rat.attack.blockable && guarding && (!guard.frontOnly || -dx * hammerX - dy * hammerY >= 0)) {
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
        reloadRemaining = 0;
        hurtRemaining = HURT_IMMUNITY;
    }

    private void strike(float x, float y, Walkable walkable) {
        int targets = 0;
        for (Rat rat : rats) {
            if (rat.hp == 0) continue;
            float dx = rat.x - x, dy = rat.y - y;
            float range = projectileWeapon == null ? hammer.range : projectileWeapon.counterRange;
            if (dx * hammerX + dy * hammerY < 0 || length(dx, dy) > range
                || !clearLine(x, y, rat.x, rat.y, walkable)) continue;
            float critical = Math.random() < hammer.critChance ? hammer.critMultiplier : 1;
            hit(rat, swingMultiplier * critical);
            if (++targets == hammer.maxTargets) break;
        }
    }

    private void fire(float x, float y) {
        ProjectileWeapon weapon = projectileWeapon;
        ammunition -= weapon.ammoCost;
        projectileFired = true;
        float[] criticalByTarget = new float[rats.length];
        float multiplier = heavySwing ? swingMultiplier * hammer.multiplier : swingMultiplier;
        for (int shot = 0; shot < weapon.count; shot++) {
            projectiles.add(new Projectile(x, y, hammerX, hammerY, hammer.range, multiplier, criticalByTarget));
        }
    }

    private void stepProjectiles(float dt, Walkable walkable) {
        for (int index = projectiles.size() - 1; index >= 0; index--) {
            Projectile p = projectiles.get(index);
            float distance = Math.min(p.remaining, projectileWeapon.speed * dt);
            float nextX = p.x + p.dx * distance, nextY = p.y + p.dy * distance;
            if (!walkable.contains(nextX, nextY) || !clearLine(p.x, p.y, nextX, nextY, walkable)) {
                projectiles.remove(index);
                continue;
            }
            int first = -1;
            float contact = distance;
            for (int target = 0; target < rats.length; target++) {
                Rat rat = rats[target];
                float dx = rat.x - p.x, dy = rat.y - p.y;
                float along = dx * p.dx + dy * p.dy;
                float towardSegment = Math.max(0, Math.min(along, distance));
                if (rat.hp > 0 && length(dx - p.dx * towardSegment, dy - p.dy * towardSegment) <= RAT_SPACING / 2
                    && towardSegment <= contact) {
                    first = target;
                    contact = towardSegment;
                }
            }
            p.x += p.dx * contact;
            p.y += p.dy * contact;
            p.remaining -= distance;
            if (first != -1 || p.remaining <= 0) {
                if (projectileWeapon.splash > 0) splash(p, walkable);
                else if (first != -1) projectileHit(p, first);
                projectiles.remove(index);
            }
        }
    }

    private void splash(Projectile p, Walkable walkable) {
        int targets = 0;
        for (int i = 0; i < rats.length; i++) {
            Rat rat = rats[i];
            if (rat.hp > 0 && length(p.x - rat.x, p.y - rat.y) <= projectileWeapon.splash
                && clearLine(p.x, p.y, rat.x, rat.y, walkable)) {
                projectileHit(p, i);
                if (++targets == hammer.maxTargets) return;
            }
        }
    }

    private void projectileHit(Projectile projectile, int target) {
        if (projectile.criticals[target] == 0) {
            projectile.criticals[target] = Math.random() < hammer.critChance ? hammer.critMultiplier : 1;
        }
        hit(rats[target], projectile.multiplier * projectile.criticals[target]);
    }

    private void hit(Rat rat, float multiplier) {
        rat.hp = Math.max(0, rat.hp - damage(attack, multiplier, rat.defense));
        hammerHit = true;
        rat.hurt = HURT_IMMUNITY;
        if (rat.hp == 0) rat.windup = 0;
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
    public boolean projectileFired() { return projectileFired; }
    public boolean reloadCommitted() { return reloadCommitted; }
    public boolean reloading() { return reloadRemaining > 0; }
    public float reloadProgress() { return 1 - reloadRemaining / projectileWeapon.reloadSeconds; }
    public int ammunition() { return ammunition; }
    public int magazineCapacity() { return projectileWeapon == null ? 0 : projectileWeapon.capacity; }
    public List<Projectile> projectiles() { return projectiles; }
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
    public String enemyImpact() { return enemyImpact; }
    public String enemyWarning() { return enemyWarning; }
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

    public int defeatedCount() {
        int count = 0;
        for (Rat rat : rats) if (rat.hp == 0) count++;
        return count;
    }

    public interface Walkable {
        boolean contains(float x, float y);
    }

    public static final class Rat {
        final float spawnX, spawnY;
        public final String assetId;
        public final int maxHealth;
        public final float attackLead;
        final int defense;
        final float speed;
        final EnemyAttack[] attacks;
        int attackCursor;
        public EnemyAttack attack;
        public float x, y, aimX, aimY, zoneX, zoneY, windup, recovery, stagger, hurt, defeat;
        public int facing, hp;

        public Rat(String assetId, float x, float y, int hp, int defense, float speed, EnemyAttack[] attacks, float attackLead) {
            this.assetId = assetId;
            spawnX = x;
            spawnY = y;
            maxHealth = hp;
            this.defense = defense;
            this.speed = speed;
            this.attacks = attacks;
            this.attackLead = attackLead;
            reset();
        }

        private EnemyAttack nextAttack(float distance) {
            for (int checked = 0; checked < attacks.length; checked++) {
                EnemyAttack candidate = attacks[(attackCursor + checked) % attacks.length];
                if (distance <= candidate.triggerDistance()) return candidate;
            }
            return null;
        }

        public void reset() {
            x = spawnX;
            y = spawnY;
            hp = maxHealth;
            facing = -1;
            windup = recovery = stagger = hurt = defeat = 0;
            attackCursor = 0;
            attack = null;
        }
    }

    public static final class ProjectileWeapon {
        final int count, ammoCost, capacity;
        final float speed, splash, counterRange, reloadSeconds;

        public ProjectileWeapon(int count, int ammoCost, int capacity, float speed, float splash,
                                float counterRange, float reloadSeconds) {
            this.count = count;
            this.ammoCost = ammoCost;
            this.capacity = capacity;
            this.speed = speed;
            this.splash = splash;
            this.counterRange = counterRange;
            this.reloadSeconds = reloadSeconds;
        }
    }

    public static final class Projectile {
        public float x, y;
        public final float dx, dy;
        private final float multiplier;
        private final float[] criticals;
        private float remaining;

        Projectile(float x, float y, float dx, float dy, float range, float multiplier, float[] criticals) {
            this.x = x;
            this.y = y;
            this.dx = dx;
            this.dy = dy;
            this.remaining = range;
            this.multiplier = multiplier;
            this.criticals = criticals;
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
        final EnemyAttack attack;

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
            attack = new EnemyAttack("rat.lunge", EnemyAttack.Shape.LANE, damage, windup, recovery, length, width,
                0, 0, false, true);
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
