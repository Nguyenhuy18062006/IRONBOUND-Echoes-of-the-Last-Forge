package gearsmith.game.combat;

import java.util.ArrayList;
import java.util.List;

/** Đòn búa và nhóm chuột ở lối vào hầm. Mọi tọa độ đều tính từ chân. */
public final class DungeonEncounter {
    private static final float HURT_IMMUNITY = 0.30f;
    private static final float RAT_SPACING = 15f;

    private final Hammer nativePrimary;
    private final Heavy nativeHeavy;
    private Hammer hammer;
    private Heavy heavy;
    private final Guard guard;
    private final Parry parry;
    private final Lunge lunge;
    private Rat[] rats;
    private int baseMaxHealth, baseDefense, baseAttack;
    private int health, maxHealth, defense, attack;
    private float hurtRemaining, hammerRemaining, hammerCooldown, hammerX, hammerY;
    private float chargeTime, swingDuration, swingContact, swingMultiplier, guardElapsed, guardHitRemaining;
    private float counterRemaining;
    private boolean charging, heavySwing, counterSwing, guarding, guardBroken;
    private boolean hammerHit, ratContact, parryHit, dodgeAvoidedHit;
    private ProjectileWeapon projectileWeapon;
    private ProjectileWeapon nativeProjectile;
    private int nativeAmmo;
    private float secondaryRange, secondarySplash, secondaryCooldown, secondaryEmber;
    private int secondaryTargets;
    private java.util.function.DoublePredicate spendEmber = amount -> false;
    private final List<Projectile> projectiles = new ArrayList<>();
    private int nextProjectileId;
    private ProjectileListener projectileListener;
    private ProjectileOrigin projectileOrigin;
    private final float[] launchPoint = new float[2];
    private Projectile lastRelease, socketImpact;
    private Rat socketTarget;
    private int bonusGuard;
    private float bonusGuardTime;
    private int shield;
    private float shieldTime;
    private float thermalResistance;
    private int ammunition;
    private float reloadRemaining;
    private boolean projectileFired, reloadCommitted, blockCommitted;
    private String enemyImpact, enemyWarning;
    private float slowFraction, slowRemaining;
    private boolean attackCommitted, emergency;

    public DungeonEncounter(Hammer hammer, Heavy heavy, Guard guard, Parry parry, Lunge lunge,
                            int maxHealth, int defense, float[][] spawns) {
        this.nativePrimary = this.hammer = hammer;
        this.nativeHeavy = this.heavy = heavy;
        this.guard = guard;
        this.parry = parry;
        this.lunge = lunge;
        this.baseMaxHealth = maxHealth;
        this.baseDefense = defense;
        this.baseAttack = hammer.attack;
        rats = spawnRats(spawns);
        reset();
    }

    public Rat[] spawnRats(float[][] feet) {
        Rat[] enemies = new Rat[feet.length];
        for (int i = 0; i < feet.length; i++) {
            enemies[i] = new Rat("enemy.rat", feet[i][0], feet[i][1], lunge.health, lunge.defense, lunge.speed,
                new EnemyAttack[] {lunge.attack}, lunge.attackLead);
        }
        return enemies;
    }

    public void reset() {
        health = maxHealth = baseMaxHealth;
        defense = baseDefense;
        attack = baseAttack;
        hurtRemaining = hammerRemaining = hammerCooldown = guardHitRemaining = guardElapsed = chargeTime = 0;
        swingDuration = swingContact = swingMultiplier = 0;
        counterRemaining = 0;
        ammunition = projectileWeapon == null ? 0 : projectileWeapon.capacity;
        reloadRemaining = 0;
        slowRemaining = slowFraction = 0;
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

    public void transferTo(Rat[] enemies) {
        // Keep the player's timed effects and each room's AI state across an ordinary door.
        guarding = charging = heavySwing = counterSwing = false;
        hammerRemaining = swingDuration = swingContact = chargeTime = guardElapsed = 0;
        projectiles.clear();
        rats = enemies;
    }

    public void restorePools(int hp, int ammo) {
        health = Math.max(0, Math.min(hp, maxHealth));
        ammunition = Math.max(0, Math.min(ammo, magazineCapacity()));
        nativeAmmo = nativeProjectile == null ? 0 : Math.max(0, Math.min(ammo, nativeProjectile.capacity));
    }

    public void applyLevelBonuses(int hpBonus, int attackBonus, int defenseBonus) {
        int cap = baseMaxHealth + hpBonus;
        if (health > 0) health = Math.min(cap, health + Math.max(0, cap - maxHealth));
        maxHealth = cap;
        attack = baseAttack + attackBonus;
        defense = baseDefense + defenseBonus;
    }

    public void applyGear(int hp, int power, int armor, int hpBonus, int attackBonus, int defenseBonus, boolean emergency) {
        baseMaxHealth = hp;
        baseAttack = power;
        baseDefense = armor;
        maxHealth = baseMaxHealth + hpBonus;
        attack = baseAttack + attackBonus;
        defense = baseDefense + defenseBonus;
        health = Math.min(health, maxHealth);
        this.emergency = emergency;
    }

    public void leaveRoom() {
        guarding = guardBroken = false;
        hurtRemaining = guardHitRemaining = guardElapsed = counterRemaining = 0;
        hammerRemaining = swingDuration = swingContact = chargeTime = 0;
        charging = heavySwing = counterSwing = false;
        bonusGuard = 0;
        bonusGuardTime = 0;
        shield = 0;
        shieldTime = 0;
        for (Rat rat : rats) rat.windup = 0;
        projectiles.clear();
        reloadRemaining = 0;
        slowRemaining = slowFraction = 0;
    }

    public void useProjectileWeapon(ProjectileWeapon weapon) {
        projectileWeapon = weapon;
        nativeProjectile = weapon;
        ammunition = weapon.capacity;
        nativeAmmo = ammunition;
    }

    public void configureEmber(java.util.function.DoublePredicate spend) { spendEmber = spend; }

    public void thermalResistance(float percent) { thermalResistance = Math.max(0, Math.min(60, percent)) / 100; }

    public void nativeWeapon() {
        if (hammer == nativePrimary) return;
        hammer = nativePrimary;
        heavy = nativeHeavy;
        projectileWeapon = nativeProjectile;
        ammunition = nativeAmmo;
        secondaryRange = secondarySplash = secondaryCooldown = secondaryEmber = 0;
        secondaryTargets = 0;
        projectiles.clear();
    }

    public void sharedWeapon(Hammer primary, Heavy charge, float range, float splash, float cooldown,
                             float ember, int targets, float speed) {
        if (hammer == nativePrimary) nativeAmmo = ammunition;
        hammer = primary;
        heavy = charge;
        projectileWeapon = new ProjectileWeapon(1, 0, 0, speed, 0, nativePrimary.range, 0);
        ammunition = 0;
        secondaryRange = range;
        secondarySplash = splash;
        secondaryCooldown = cooldown;
        secondaryEmber = ember;
        secondaryTargets = targets;
        projectiles.clear();
    }

    public int savedAmmo() { return hammer == nativePrimary ? ammunition : nativeAmmo; }

    public boolean practicing() { return rats.length == 1 && rats[0].attacks.length == 0; }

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
                if (chargeTime >= heavy.minCharge && canFire() && dodge.stamina() >= heavy.cost
                    && (secondaryEmber == 0 || practicing() || spendEmber.test(secondaryEmber)) && dodge.spend(heavy.cost)) {
                    float ratio = heavy.maxCharge == heavy.minCharge ? 1 : (chargeTime - heavy.minCharge) / (heavy.maxCharge - heavy.minCharge);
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
        } else if (attackPressed && canFire() && dodge.spend(emergency ? 0 : hammer.staminaCost)) {
            hammerX = aimX;
            hammerY = aimY;
            swing(hammer.duration, hammer.contact, hammer.multiplier, false);
        }
    }

    private boolean canFire() {
        return emergency || projectileWeapon == null || ammunition >= projectileWeapon.ammoCost || practicing();
    }

    public boolean canUse(ClassSkill skill) {
        return health > 0 && !actionLocked() && !reloading() && ammunition >= skill.ammunition
            && (skill.school == null || !emergency)
            && (projectileWeapon != null || skill.action != ClassSkill.Action.PIERCE && skill.action != ClassSkill.Action.SLIDE)
            && (skill.action != ClassSkill.Action.RIPOSTE || counterReady());
    }

    public void spendSkillAmmo(ClassSkill skill) { ammunition -= skill.ammunition; }

    public void skillGuard(int defense, float seconds) {
        bonusGuard = defense;
        bonusGuardTime = seconds;
    }

    public void skillShot(ClassSkill skill, float x, float y, float dx, float dy) {
        if (projectileWeapon == null) return;
        float range = skill.range > 0 ? skill.range : hammer.range;
        launch(new Projectile(++nextProjectileId, skill.id, x, y, dx, dy, false, projectileWeapon.speed, range, attack,
            skill.multiplier, new float[rats.length], skill.penetration, 0, 1));
    }

    public boolean skillStrike(ClassSkill skill, float x, float y, float aimX, float aimY, Walkable walkable) {
        int targets = 0;
        boolean area = skill.action == ClassSkill.Action.AREA || skill.action == ClassSkill.Action.MINE;
        float range = area ? skill.radius : hammer.range;
        int limit = skill.action == ClassSkill.Action.MINE ? rats.length : skill.targets;
        for (Rat enemy : rats) {
            float dx = enemy.x - x, dy = enemy.y - y;
            if (enemy.hp <= 0 || length(dx, dy) > range || (!area && dx * aimX + dy * aimY < 0)
                || !clearLine(x, y, enemy.x, enemy.y, walkable)) continue;
            hit(enemy, attack, skill.multiplier);
            if (skill.action == ClassSkill.Action.BREAKER) {
                enemy.armorLoss = skill.penetration;
                enemy.armorLossTime = skill.duration;
            }
            if (++targets == limit) break;
        }
        if (skill.action == ClassSkill.Action.RIPOSTE) counterRemaining = 0;
        return targets > 0;
    }

    private void swing(float duration, float contact, float multiplier, boolean charged) {
        hammerRemaining = swingDuration = duration;
        hammerCooldown = charged && secondaryCooldown > 0 ? secondaryCooldown : hammer.cooldown;
        swingContact = contact;
        swingMultiplier = multiplier;
        heavySwing = charged;
        counterSwing = false;
    }

    public boolean castRune(RuneCast rune, float x, float y, float dx, float dy, Walkable walkable) {
        if (rune.shieldPercent > 0) {
            shield = Math.round(maxHealth * rune.shieldPercent / 100f);
            shieldTime = rune.duration;
            return true;
        }
        if (rune.jumpRadius > 0) return castChain(rune, x, y, walkable);
        int count = 0;
        float alignment = (float) Math.cos(Math.toRadians(rune.angle / 2));
        for (Rat enemy : rats) {
            float vx = enemy.x - x, vy = enemy.y - y, distance = length(vx, vy);
            if (enemy.hp <= 0 || distance > rune.range || (rune.angle > 0 && vx * dx + vy * dy < distance * alignment)
                || !clearLine(x, y, enemy.x, enemy.y, walkable)) continue;
            hit(enemy, attack, rune.power);
            if (rune.tickDamage > 0) {
                enemy.burnDamage = rune.tickDamage;
                enemy.burnInterval = enemy.burnTick = rune.tickSeconds;
                enemy.burnTime = rune.duration;
            }
            if (rune.slow > 0) {
                enemy.runeSlow = enemy.boss() ? rune.bossSlow : rune.slow;
                enemy.runeSlowTime = rune.duration;
            }
            if (++count == rune.targets) break;
        }
        return count > 0;
    }

    private boolean castChain(RuneCast rune, float x, float y, Walkable walkable) {
        boolean[] struck = new boolean[rats.length];
        int count = 0;
        float ratio = rune.power;
        for (int jump = 0; jump < rune.targets; jump++) {
            int nearest = -1;
            float limit = jump == 0 ? rune.range : rune.jumpRadius;
            for (int i = 0; i < rats.length; i++) {
                Rat enemy = rats[i];
                float distance = length(enemy.x - x, enemy.y - y);
                if (!struck[i] && enemy.hp > 0 && distance <= limit && clearLine(x, y, enemy.x, enemy.y, walkable)) {
                    nearest = i;
                    limit = distance;
                }
            }
            if (nearest < 0) break;
            Rat enemy = rats[nearest];
            struck[nearest] = true;
            hit(enemy, attack, ratio);
            ratio *= 1 - rune.falloff;
            x = enemy.x;
            y = enemy.y;
            count++;
        }
        return count > 0;
    }

    public void step(float dt, float x, float y, DodgeAction dodge, Walkable walkable) {
        step(dt, x, y, dodge, walkable, false);
    }

    public void step(float dt, float x, float y, DodgeAction dodge, Walkable walkable, boolean aimAtGroundTargets) {
        hammerHit = ratContact = parryHit = dodgeAvoidedHit = false;
        projectileFired = reloadCommitted = blockCommitted = false;
        lastRelease = socketImpact = null;
        socketTarget = null;
        attackCommitted = false;
        enemyImpact = enemyWarning = null;
        if (health == 0) return;
        slowRemaining = Math.max(0, slowRemaining - dt);
        bonusGuardTime = Math.max(0, bonusGuardTime - dt);
        shieldTime = Math.max(0, shieldTime - dt);
        if (reloadRemaining > 0) {
            reloadRemaining = Math.max(0, reloadRemaining - dt);
            if (reloadRemaining == 0) {
                ammunition = projectileWeapon.capacity;
                nativeAmmo = ammunition;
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
            attackCommitted = true;
            if (projectileWeapon != null && !counterSwing && !emergency) fire(x, y, walkable, aimAtGroundTargets);
            else strike(x, y, walkable);
        }
        stepProjectiles(dt, walkable);

        boolean attackQueued = false;
        for (Rat rat : rats) attackQueued |= rat.hp > 0 && rat.windup > 0;
        for (Rat rat : rats) {
            rat.attackActive = false;
            rat.parryImmunity = Math.max(0, rat.parryImmunity - dt);
            rat.armorLossTime = Math.max(0, rat.armorLossTime - dt);
            rat.runeSlowTime = Math.max(0, rat.runeSlowTime - dt);
            if (rat.hp > 0 && rat.burnTime > 0) {
                rat.burnTick -= Math.min(dt, rat.burnTime);
                rat.burnTime = Math.max(0, rat.burnTime - dt);
                if (rat.burnTick <= 0.0001f) {
                    rat.burnTick += rat.burnInterval;
                    rat.hp = Math.max(0, rat.hp - rat.burnDamage);
                    if (rat.hp == 0) { rat.windup = 0; hammerHit = true; }
                }
            }
            if (rat.hp == 0) {
                rat.defeat += dt;
                continue;
            }
            rat.hurt = Math.max(0, rat.hurt - dt);
            if (rat.attacks.length == 0) continue;
            if (rat.stagger > 0) {
                rat.stagger = Math.max(0, rat.stagger - dt);
                continue;
            }
            if (rat.windup > 0) {
                rat.windup -= dt;
                // Sai số cộng dồn của float không được kéo dài báo chiêu sang tick tiếp theo.
                if (rat.windup <= 0.000001f) {
                    rat.windup = 0;
                    rat.attackActive = true;
                    rat.impactX = rat.zoneX;
                    rat.impactY = rat.zoneY;
                    rat.strikeNumber = rat.repeating ? 2 : 1;
                    ratContact = true;
                    enemyImpact = rat.attack.id;
                    rat.recovery = rat.attack.recovery;
                    float dx = x - rat.x, dy = y - rat.y;
                    if (rat.attack.hits(x - rat.zoneX, y - rat.zoneY, rat.aimX, rat.aimY)
                        && hurtRemaining == 0 && clearLine(rat.x, rat.y, x, y, walkable)) {
                        if (dodge.invulnerable()) dodgeAvoidedHit = true;
                        else receiveHit(rat, dx, dy, dodge);
                    }
                    if (rat.attack.repeatWindup > 0 && !rat.repeating) {
                        rat.repeating = true;
                        rat.zoneX = x;
                        rat.zoneY = y;
                        rat.windup = rat.attack.repeatWindup;
                        rat.warningDuration = rat.windup;
                        enemyWarning = rat.attack.id;
                    } else rat.repeating = false;
                }
                continue;
            }
            rat.recovery = Math.max(0, rat.recovery - dt);
            if (rat.recovery > 0 || health == 0) continue;
            if (rat.updatePhase(dt)) continue;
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
                rat.warningDuration = rat.windup;
                rat.attackCursor++;
                attackQueued = true;
            } else if (walkable.patrol(rat.x, rat.y, x, y)) {
                float target = rat.x + rat.patrolFacing * rat.speed * 0.36f * dt;
                if (Math.abs(target - rat.spawnX) > 76 || !openForRat(rat, target, rat.y, walkable)) {
                    rat.patrolFacing = -rat.patrolFacing;
                } else {
                    rat.x = target;
                    rat.facing = rat.patrolFacing;
                }
            } else if (distance > rat.attacks[0].triggerDistance() * 0.65f) {
                if (dx != 0) rat.facing = dx < 0 ? -1 : 1;
                float step = Math.min(distance, rat.speed * (rat.runeSlowTime > 0 ? 1 - rat.runeSlow : 1) * dt);
                moveRat(rat, dx / distance * step, dy / distance * step, walkable);
            }
        }
    }

    private void receiveHit(Rat rat, float dx, float dy, DodgeAction dodge) {
        int amount = damage(rat.attack.damage, 1, defense + (bonusGuardTime > 0 ? bonusGuard : 0));
        if (rat.attack.thermal) amount = Math.max(1, Math.round(amount * (1 - thermalResistance)));
        if (rat.attack.blockable && guarding && (!guard.frontOnly || -dx * hammerX - dy * hammerY >= 0)) {
            if (guardElapsed < parry.window && dodge.spend(parry.cost)) {
                if (rat.parryImmunity == 0) {
                    rat.recovery = 0;
                    rat.stagger = rat.boss() ? Math.min(parry.stagger, 0.35f) : parry.stagger;
                    if (rat.boss()) rat.parryImmunity = rat.stagger + 2;
                }
                counterRemaining = parry.stagger;
                guardElapsed = parry.window;
                parryHit = true;
                return;
            }
            if (dodge.spend(guard.cost)) {
                blockCommitted = true;
                guardHitRemaining = guard.hitDuration;
                amount = Math.max(1, Math.round(amount * (1 - guard.mitigation)));
            } else if (guard.breakWhenEmpty) {
                guardBroken = true;
                guarding = false;
            }
        }
        damagePlayer(amount);
        if (rat.attack.slowSeconds > 0) {
            slowFraction = rat.attack.slowFraction;
            slowRemaining = rat.attack.slowSeconds;
        }
    }

    public boolean receiveHazard(int power, boolean thermal, DodgeAction dodge) {
        if (health == 0 || hurtRemaining > 0 || dodge.invulnerable()) return false;
        int amount = damage(power, 1, defense);
        if (thermal) amount = Math.max(1, Math.round(amount * (1 - thermalResistance)));
        damagePlayer(amount);
        return true;
    }

    private void damagePlayer(int amount) {
        if (shieldTime > 0 && shield > 0) {
            int absorbed = Math.min(shield, amount);
            shield -= absorbed;
            amount -= absorbed;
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
            float range = emergency ? 22 : projectileWeapon == null ? hammer.range : projectileWeapon.counterRange;
            if (dx * hammerX + dy * hammerY < 0 || length(dx, dy) > range
                || !clearLine(x, y, rat.x, rat.y, walkable)) continue;
            float critical = Math.random() < hammer.critChance ? hammer.critMultiplier : 1;
            if (emergency) hit(rat, 8, 1);
            else hit(rat, attack, swingMultiplier * critical);
            if (++targets == (emergency ? 1 : hammer.maxTargets)) break;
        }
    }

    private void fire(float x, float y, Walkable walkable, boolean aimAtGroundTargets) {
        ProjectileWeapon weapon = projectileWeapon;
        if (!practicing()) {
            ammunition -= weapon.ammoCost;
            if (hammer == nativePrimary) nativeAmmo = ammunition;
        }
        int facing = hammerX < 0 ? -1 : 1;
        float actorX = x, actorY = y;
        boolean socketShot = projectileOrigin != null && projectileOrigin.resolve(x, y, facing, launchPoint);
        if (socketShot) {
            if ((launchPoint[0] - x) * facing < 0 || walkable.projectileFraction(x, y, launchPoint[0], launchPoint[1]) < 1
                || !walkable.contains(launchPoint[0], launchPoint[1])) return;
            x = launchPoint[0];
            y = launchPoint[1];
        }
        projectileFired = true;
        float[] criticalByTarget = new float[rats.length];
        float multiplier = heavySwing && secondaryRange == 0 ? swingMultiplier * hammer.multiplier : swingMultiplier;
        boolean sharedCharge = heavySwing && secondaryRange > 0;
        float range = sharedCharge ? secondaryRange : hammer.range;
        float splash = sharedCharge ? secondarySplash : weapon.splash;
        int targets = sharedCharge ? secondaryTargets : hammer.maxTargets;
        float dx = hammerX, dy = hammerY;
        if (socketShot && aimAtGroundTargets) {
            Rat target = groundShotTarget(actorX, actorY, x, y, facing, range, walkable);
            if (target != null && y < target.y - target.bodyHeight) {
                dx = target.x - x;
                dy = target.projectileAimY() - y;
                float distance = length(dx, dy);
                dx /= distance;
                dy /= distance;
                if (dx * facing < 0) range = Math.min(range, (actorX - x) / dx);
            }
        }
        for (int shot = 0; shot < weapon.count; shot++) {
            launch(new Projectile(++nextProjectileId, heavySwing ? "charged" : "primary", x, y, dx, dy, socketShot,
                weapon.speed, range,
                attack, multiplier, criticalByTarget, 0, splash, targets));
        }
    }

    private Rat groundShotTarget(float actorX, float actorY, float x, float y, int facing, float range, Walkable walkable) {
        Rat nearest = null;
        float nearestGap = Float.POSITIVE_INFINITY;
        for (Rat rat : rats) {
            float gap = (rat.x - actorX) * facing;
            boolean lowerThanSocket = y < rat.y - rat.bodyHeight;
            if (rat.hp <= 0 || rat.bodyHeight <= 0 || gap <= 0 || gap >= nearestGap
                || !lowerThanSocket && (rat.x - x) * facing < -RAT_SPACING / 2
                || !walkable.sharesFloor(actorX, actorY, rat.x, rat.y)) continue;
            float targetY = lowerThanSocket ? rat.projectileAimY() : y;
            if (length(rat.x - x, targetY - y) > range || walkable.projectileFraction(x, y, rat.x, targetY) < 1) continue;
            nearest = rat;
            nearestGap = gap;
        }
        return nearest;
    }

    private void launch(Projectile projectile) {
        projectiles.add(projectile);
        lastRelease = projectile;
        if (projectileListener != null) projectileListener.released(projectile);
    }

    private void stepProjectiles(float dt, Walkable walkable) {
        for (int index = projectiles.size() - 1; index >= 0; index--) {
            Projectile p = projectiles.get(index);
            float distance = Math.min(p.remaining, p.speed * dt);
            float nextX = p.x + p.dx * distance, nextY = p.y + p.dy * distance;
            float wall = walkable.projectileFraction(p.x, p.y, nextX, nextY);
            float travel = wall * distance;
            int first = -1;
            float contact = Float.POSITIVE_INFINITY;
            for (int target = 0; target < rats.length; target++) {
                Rat rat = rats[target];
                if (rat.hp <= 0) continue;
                float hit = p.contact(rat, RAT_SPACING / 2);
                if (hit < contact && (wall < 1 ? hit < travel : hit <= travel)) {
                    first = target;
                    contact = hit;
                }
            }
            if (first < 0) contact = travel;
            p.previousX = p.x;
            p.previousY = p.y;
            p.x += p.dx * contact;
            p.y += p.dy * contact;
            p.remaining -= contact;
            if (first >= 0) {
                projectileHit(p, first);
                if (p.splash > 0 && p.targets > 1) splash(p, walkable, first);
                projectiles.remove(index);
            } else if (wall < 1 || p.remaining <= 0) {
                if (wall == 1 && p.splash > 0) splash(p, walkable, -1);
                projectiles.remove(index);
            }
        }
    }

    private void splash(Projectile p, Walkable walkable, int direct) {
        int targets = direct < 0 ? 0 : 1;
        for (int i = 0; i < rats.length; i++) {
            Rat rat = rats[i];
            if (i != direct && rat.hp > 0 && length(p.x - rat.x, p.y - rat.y) <= p.splash
                && clearLine(p.x, p.y, rat.x, rat.y, walkable)) {
                projectileHit(p, i);
                if (++targets == p.targets) return;
            }
        }
    }

    private void projectileHit(Projectile projectile, int target) {
        if (projectile.criticals[target] == 0) {
            projectile.criticals[target] = Math.random() < hammer.critChance ? hammer.critMultiplier : 1;
        }
        Rat enemy = rats[target];
        int before = enemy.hp;
        hit(enemy, projectile.power, projectile.multiplier * projectile.criticals[target], projectile.penetration);
        if (projectile.socketShot) {
            socketImpact = projectile;
            socketTarget = enemy;
        }
        if (projectileListener != null) projectileListener.hit(projectile, enemy, before, enemy.hp);
    }

    private void hit(Rat rat, int power, float multiplier) {
        hit(rat, power, multiplier, 0);
    }

    private void hit(Rat rat, int power, float multiplier, float penetration) {
        float armor = rat.defense * (1 - (rat.armorLossTime > 0 ? rat.armorLoss : 0)) * (1 - penetration);
        rat.hp = Math.max(0, rat.hp - damage(power, multiplier, Math.round(armor)));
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
        if (!walkable.enemyStep(rat.x, rat.y, x, y)) return false;
        for (Rat other : rats) {
            if (other != rat && other.hp > 0 && length(x - other.x, y - other.y) < RAT_SPACING
                && length(x - other.x, y - other.y) < length(rat.x - other.x, rat.y - other.y)) return false;
        }
        return true;
    }

    private static boolean clearLine(float x, float y, float targetX, float targetY, Walkable walkable) {
        return walkable.clearLine(x, y, targetX, targetY);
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
    public boolean attackCommitted() { return attackCommitted; }
    public boolean reloadCommitted() { return reloadCommitted; }
    public boolean blockCommitted() { return blockCommitted; }
    public boolean reloading() { return reloadRemaining > 0; }
    public float reloadProgress() { return 1 - reloadRemaining / projectileWeapon.reloadSeconds; }
    public int ammunition() { return ammunition; }
    public int magazineCapacity() { return projectileWeapon == null ? 0 : projectileWeapon.capacity; }
    public List<Projectile> projectiles() { return projectiles; }
    public void observeProjectiles(ProjectileListener listener) { projectileListener = listener; }
    public void useProjectileOrigin(ProjectileOrigin origin) { projectileOrigin = origin; }
    public Projectile lastRelease() { return lastRelease; }
    public Projectile socketImpact(Rat target) { return target == socketTarget ? socketImpact : null; }
    public boolean charging() { return charging; }
    public void cancelCharge() {
        charging = false;
        chargeTime = 0;
    }
    public float chargeTime() { return chargeTime; }
    public boolean heavySwing() { return swinging() && heavySwing; }
    public boolean counterSwing() { return swinging() && counterSwing; }
    public boolean counterReady() { return counterRemaining > 0; }
    public float hammerElapsed() { return swingDuration - hammerRemaining; }
    public float swingDuration() { return swingDuration; }
    public float swingContact() { return swingContact; }
    public float primaryCooldownRemaining() { return hammerCooldown; }
    public void restorePrimaryCooldown(float seconds) { hammerCooldown = Math.max(0, seconds); }
    public int actionFacing() { return hammerX < 0 ? -1 : 1; }
    public boolean guarding() { return guarding; }
    public float guardElapsed() { return guardElapsed; }
    public float guardHitElapsed() { return guard.hitDuration - guardHitRemaining; }
    public boolean guardHit() { return guardHitRemaining > 0; }
    public boolean hammerHit() { return hammerHit; }
    public boolean ratContact() { return ratContact; }
    public String enemyImpact() { return enemyImpact; }
    public String enemyWarning() { return enemyWarning; }
    public float movementFactor() { return slowRemaining > 0 ? 1 - slowFraction : 1; }
    public boolean parryHit() { return parryHit; }
    public boolean dodgeAvoidedHit() { return dodgeAvoidedHit; }
    public int health() { return health; }
    public int maxHealth() { return maxHealth; }
    public float hurtElapsed() { return HURT_IMMUNITY - hurtRemaining; }
    public boolean hurt() { return hurtRemaining > 0; }
    public boolean heal(int amount) {
        if (amount <= 0 || health == 0 || health == maxHealth) return false;
        health = Math.min(maxHealth, health + amount);
        return true;
    }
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

    public interface ProjectileListener {
        void released(Projectile projectile);
        void hit(Projectile projectile, Rat target, int healthBefore, int healthAfter);
    }

    public interface ProjectileOrigin {
        boolean resolve(float actorX, float actorY, int facing, float[] worldPoint);
    }

    public interface Walkable {
        boolean contains(float x, float y);

        default boolean sharesFloor(float x, float y, float targetX, float targetY) { return false; }

        default boolean clearLine(float x, float y, float targetX, float targetY) {
            float dx = targetX - x, dy = targetY - y;
            int samples = (int) Math.ceil(length(dx, dy) / 4f);
            for (int i = 1; i < samples; i++) {
                if (!contains(x + dx * i / samples, y + dy * i / samples)) return false;
            }
            return true;
        }

        default float projectileFraction(float x, float y, float targetX, float targetY) {
            return contains(targetX, targetY) && clearLine(x, y, targetX, targetY) ? 1 : 0;
        }

        default boolean enemyStep(float fromX, float fromY, float toX, float toY) {
            return contains(toX, toY);
        }

        default boolean patrol(float enemyX, float enemyY, float playerX, float playerY) { return false; }
    }

    public static final class Rat {
        final float spawnX, spawnY;
        public final String assetId;
        public String spawnId;
        public final int maxHealth;
        private float bodyHeight;
        public void setBodyHeight(float height) { bodyHeight = height; }
        public float bodyHeight() { return bodyHeight; }
        private float projectileAimY() { return y - bodyHeight * 0.75f; }
        public final float attackLead;
        final int defense;
        private float armorLoss, armorLossTime;
        private float runeSlow, runeSlowTime, burnTime, burnTick, burnInterval;
        private float parryImmunity;
        private int burnDamage;
        final float speed;
        final EnemyAttack[] attacks;
        int attackCursor;
        private float[] minimumPhaseHealth;
        private EnemyAttack[][] phaseAttacks;
        private int phase;
        private boolean repeating;
        private float impactX, impactY;
        private int strikeNumber;
        public boolean attackActive;
        public EnemyAttack attack;
        public float x, y, aimX, aimY, zoneX, zoneY, windup, recovery, stagger, hurt, defeat;
        public float warningDuration, phaseTransition;
        public int facing, hp;
        private int patrolFacing;

        public float impactX() { return impactX; }
        public float impactY() { return impactY; }
        public int strikeNumber() { return strikeNumber; }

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
            EnemyAttack[] pool = phaseAttacks == null ? attacks : phaseAttacks[phase];
            for (int checked = 0; checked < pool.length; checked++) {
                int index = (attackCursor + checked) % pool.length;
                EnemyAttack candidate = pool[index];
                if (distance <= candidate.triggerDistance()) {
                    attackCursor = index;
                    return candidate;
                }
            }
            return null;
        }

        public void configurePhases(float[] minimumHp, EnemyAttack[][] actions) {
            minimumPhaseHealth = minimumHp;
            phaseAttacks = actions;
        }

        boolean updatePhase(float dt) {
            if (minimumPhaseHealth == null) return false;
            int next = phase;
            while (next + 1 < minimumPhaseHealth.length && 100f * hp / maxHealth <= minimumPhaseHealth[next]) next++;
            if (next != phase) {
                phase = next;
                attackCursor = 0;
                phaseTransition = 0.45f;
            }
            phaseTransition = Math.max(0, phaseTransition - dt);
            return phaseTransition > 0;
        }

        public void reset() {
            x = spawnX;
            y = spawnY;
            hp = maxHealth;
            facing = -1;
            patrolFacing = -1;
            aimX = aimY = zoneX = zoneY = impactX = impactY = 0;
            windup = recovery = stagger = hurt = defeat = 0;
            attackCursor = strikeNumber = 0;
            armorLoss = armorLossTime = 0;
            runeSlow = runeSlowTime = burnTime = burnTick = burnInterval = 0;
            burnDamage = 0;
            parryImmunity = 0;
            attack = null;
            repeating = attackActive = false;
            phase = 0;
            phaseTransition = warningDuration = 0;
        }

        public boolean boss() {
            return "enemy.jailer".equals(assetId) || "enemy.grove_sentinel".equals(assetId)
                || "enemy.furnace_overseer".equals(assetId) || "enemy.final_forge_guardian".equals(assetId);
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
        public final int id;
        public final String source;
        public final boolean socketShot;
        public final float originX, originY;
        public float x, y;
        private float previousX, previousY;
        public final float dx, dy;
        private final float speed;
        private final float multiplier;
        private final int power;
        private final float penetration;
        private final float splash;
        private final int targets;
        private final float[] criticals;
        private float remaining;

        Projectile(int id, String source, float x, float y, float dx, float dy, boolean socketShot, float speed, float range, int power,
                   float multiplier, float[] criticals,
                   float penetration, float splash, int targets) {
            this.id = id;
            this.source = source;
            this.x = previousX = originX = x;
            this.y = previousY = originY = y;
            this.socketShot = socketShot;
            this.dx = dx;
            this.dy = dy;
            this.speed = speed;
            this.remaining = range;
            this.multiplier = multiplier;
            this.power = power;
            this.penetration = penetration;
            this.splash = splash;
            this.targets = targets;
            this.criticals = criticals;
        }

        public float renderX(float blend) { return previousX + (x - previousX) * blend; }
        public float renderY(float blend) { return previousY + (y - previousY) * blend; }

        float contact(Rat target, float radius) {
            float offsetX = target.x - x, offsetY = target.y - y;
            if (socketShot && target.bodyHeight > 0) {
                float enter = 0, leave = Float.POSITIVE_INFINITY;
                if (dx == 0) {
                    if (Math.abs(offsetX) > radius) return Float.POSITIVE_INFINITY;
                } else {
                    float front = (offsetX - radius) / dx, back = (offsetX + radius) / dx;
                    enter = Math.max(enter, Math.min(front, back));
                    leave = Math.max(front, back);
                }
                if (dy == 0) return offsetY >= 0 && offsetY <= target.bodyHeight && enter <= leave ? enter : Float.POSITIVE_INFINITY;
                float top = (offsetY - target.bodyHeight) / dy, bottom = offsetY / dy;
                enter = Math.max(enter, Math.min(top, bottom));
                leave = Math.min(leave, Math.max(top, bottom));
                return enter <= leave ? enter : Float.POSITIVE_INFINITY;
            }
            float along = offsetX * dx + offsetY * dy;
            float side = offsetX * dy - offsetY * dx;
            float chordSquared = radius * radius - side * side;
            if (chordSquared < 0) return Float.POSITIVE_INFINITY;
            float halfChord = (float) Math.sqrt(chordSquared);
            return along + halfChord < 0 ? Float.POSITIVE_INFINITY : Math.max(0, along - halfChord);
        }
    }

    public static final class Hammer {
        final int attack, maxTargets;
        final float range, cooldown, duration, contact, multiplier, critChance, critMultiplier;
        final float staminaCost;

        public Hammer(int attack, int maxTargets, float range, float cooldown, float duration, float contact,
                      float multiplier, float critChance, float critMultiplier) {
            this(attack, maxTargets, range, cooldown, duration, contact, multiplier, critChance, critMultiplier, 0);
        }

        public Hammer(int attack, int maxTargets, float range, float cooldown, float duration, float contact,
                      float multiplier, float critChance, float critMultiplier, float staminaCost) {
            this.attack = attack;
            this.maxTargets = maxTargets;
            this.range = range;
            this.cooldown = cooldown;
            this.duration = duration;
            this.contact = contact;
            this.multiplier = multiplier;
            this.critChance = critChance;
            this.critMultiplier = critMultiplier;
            this.staminaCost = staminaCost;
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
