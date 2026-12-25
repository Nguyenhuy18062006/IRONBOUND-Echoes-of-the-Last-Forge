package gearsmith.game.platformer;

/** Camera theo tâm thân nhân vật, có vùng chết và nhìn trước theo vận tốc. */
public final class PlatformCamera {
    private final float viewWidth, viewHeight;
    private float x, y, previousX, previousY, lookAhead;

    public PlatformCamera(float viewWidth, float viewHeight) {
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
    }

    public void reset(PlatformWorld world, float footX, float footY) {
        lookAhead = 0;
        x = previousX = bound(footX, viewWidth, world.width);
        y = previousY = bound(footY - 112, viewHeight, world.height);
    }

    public void step(PlatformWorld world, float footX, float footY, float velocityX) {
        previousX = x;
        previousY = y;
        lookAhead += (Math.max(-108, Math.min(108, velocityX * 0.36f)) - lookAhead) * 0.085f;
        x = bound(x + outside(footX + lookAhead - x, 66) * 0.095f, viewWidth, world.width);
        y = bound(y + outside(footY - 112 - y, 52) * 0.10f, viewHeight, world.height);
    }

    private static float outside(float offset, float deadzone) {
        return offset > 0 ? Math.max(0, offset - deadzone) : Math.min(0, offset + deadzone);
    }

    private static float bound(float value, float viewport, float extent) {
        if (extent <= viewport) return extent / 2;
        return Math.max(viewport / 2, Math.min(extent - viewport / 2, value));
    }

    public float renderX(float fraction) { return previousX + (x - previousX) * fraction; }
    public float renderY(float fraction) { return previousY + (y - previousY) * fraction; }
}
