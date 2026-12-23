package gearsmith.game.combat;

public final class EnemyAttack {
    public enum Shape { LANE, CONE, CIRCLE, RING }

    public final String id;
    public final Shape shape;
    public final int damage;
    public final float windup, recovery, range, width, spread, innerRadius;
    public final boolean targetCentered, blockable;
    public final float slowFraction, slowSeconds, repeatWindup;
    public final boolean thermal;
    private final float coneCos;

    public EnemyAttack(String id, Shape shape, int damage, float windup, float recovery, float range, float width,
                       float spread, float innerRadius, boolean targetCentered, boolean blockable) {
        this(id, shape, damage, windup, recovery, range, width, spread, innerRadius, targetCentered, blockable, 0, 0, 0, false);
    }

    public EnemyAttack(String id, Shape shape, int damage, float windup, float recovery, float range, float width,
                       float spread, float innerRadius, boolean targetCentered, boolean blockable,
                       float slowFraction, float slowSeconds, float repeatWindup, boolean thermal) {
        this.id = id;
        this.shape = shape;
        this.damage = damage;
        this.windup = windup;
        this.recovery = recovery;
        this.range = range;
        this.width = width;
        this.spread = spread;
        this.innerRadius = innerRadius;
        this.targetCentered = targetCentered;
        this.blockable = blockable;
        this.slowFraction = slowFraction;
        this.slowSeconds = slowSeconds;
        this.repeatWindup = repeatWindup;
        this.thermal = thermal;
        coneCos = (float) Math.cos(Math.toRadians(spread / 2));
    }

    public float triggerDistance() {
        return targetCentered ? 2 * range : range;
    }

    public boolean hits(float dx, float dy, float directionX, float directionY) {
        float along = dx * directionX + dy * directionY;
        if (shape == Shape.LANE) {
            float across = dx * directionY - dy * directionX;
            return along >= 0 && along <= range && Math.abs(across) <= width / 2;
        }
        float distanceSq = dx * dx + dy * dy;
        if (distanceSq > range * range) return false;
        if (shape == Shape.RING) return distanceSq >= innerRadius * innerRadius;
        return shape != Shape.CONE || along >= Math.sqrt(distanceSq) * coneCos;
    }
}
