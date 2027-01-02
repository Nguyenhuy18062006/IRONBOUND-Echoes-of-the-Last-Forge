package gearsmith.game.platformer;

/** Hình học va chạm theo tọa độ chân, với Y tăng xuống dưới. */
public final class PlatformWorld {
    public enum Material { STONE, METAL, DIRT, SAND, WATER }

    public static final class Surface {
        public final float left, top, right, bottom;
        public final boolean oneWay;
        public final Material material;

        public Surface(float x, float y, float width, float height, boolean oneWay) {
            this(x, y, width, height, oneWay, Material.STONE);
        }

        public Surface(float x, float y, float width, float height, boolean oneWay, Material material) {
            this.left = x;
            this.top = y;
            this.right = x + width;
            this.bottom = y + height;
            this.oneWay = oneWay;
            this.material = material;
        }
    }

    public static final class Ladder {
        public final float x, halfWidth, top, bottom;

        public Ladder(float x, float width, float top, float bottom) {
            this.x = x;
            this.halfWidth = width / 2;
            this.top = top;
            this.bottom = bottom;
        }
    }

    public final float width, height;
    private final Surface[] surfaces;
    private final Ladder[] ladders;

    public PlatformWorld(float width, float height, Surface[] surfaces, Ladder[] ladders) {
        this.width = width;
        this.height = height;
        this.surfaces = new Surface[surfaces.length];
        this.ladders = new Ladder[ladders.length];
        System.arraycopy(surfaces, 0, this.surfaces, 0, surfaces.length);
        System.arraycopy(ladders, 0, this.ladders, 0, ladders.length);
    }

    float sweepX(float x, float y, float targetX, float radius, float bodyHeight) {
        float result = Math.max(radius, Math.min(width - radius, targetX));
        for (Surface surface : surfaces) {
            if (surface.oneWay || y <= surface.top || y - bodyHeight >= surface.bottom) continue;
            if (x + radius <= surface.left && result + radius > surface.left) result = surface.left - radius;
            if (x - radius >= surface.right && result - radius < surface.right) result = surface.right + radius;
        }
        return result;
    }

    float sweepY(float x, float y, float targetY, float radius, float bodyHeight, Surface ignored) {
        float result = Math.max(bodyHeight, targetY);
        for (Surface surface : surfaces) {
            if (surface == ignored || x + radius <= surface.left || x - radius >= surface.right) continue;
            if (y <= surface.top && result >= surface.top) result = surface.top;
            if (!surface.oneWay && y - bodyHeight >= surface.bottom && result - bodyHeight < surface.bottom) {
                result = surface.bottom + bodyHeight;
            }
        }
        return result;
    }

    public Surface support(float x, float y, float radius) {
        return support(x, y, radius, null);
    }

    public float floorBelow(float x, float y) {
        float floor = height;
        for (Surface surface : surfaces) {
            if (x > surface.left && x < surface.right && surface.top >= y) floor = Math.min(floor, surface.top);
        }
        return floor;
    }

    public boolean openPoint(float x, float y) {
        if (x < 0 || x > width || y < 0 || y > height) return false;
        for (Surface surface : surfaces) {
            if (!surface.oneWay && x > surface.left && x < surface.right
                && y > surface.top && y < surface.bottom) return false;
        }
        return true;
    }

    public boolean groundEnemyStep(float fromX, float fromY, float toX, float toY) {
        return sweepX(fromX, fromY, toX, 7, 20) == toX && sharesFloor(fromX, fromY, toX, toY);
    }

    boolean sharesFloor(float fromX, float fromY, float toX, float toY) {
        if (Math.abs(fromY - toY) >= 0.0001f) return false;
        float left = Math.min(fromX, toX), right = Math.max(fromX, toX);
        float covered = left;
        do {
            float previous = covered;
            for (Surface floor : surfaces) {
                if (Math.abs(floor.top - fromY) < 0.01f && floor.left <= covered && floor.right >= covered) {
                    covered = floor.right;
                    if (covered >= right) return true;
                }
            }
            if (covered == previous) return false;
        } while (covered < right);
        return true;
    }

    public boolean clearLine(float fromX, float fromY, float toX, float toY) {
        return firstSolidFraction(fromX, fromY, toX, toY) == 1;
    }

    public float projectileFraction(float fromX, float fromY, float toX, float toY) {
        if (!openPoint(fromX, fromY)) return 0;
        float dx = toX - fromX, dy = toY - fromY;
        float fraction = firstSolidFraction(fromX, fromY, toX, toY);
        if (toX < 0) fraction = Math.min(fraction, -fromX / dx);
        else if (toX > width) fraction = Math.min(fraction, (width - fromX) / dx);
        if (toY < 0) fraction = Math.min(fraction, -fromY / dy);
        else if (toY > height) fraction = Math.min(fraction, (height - fromY) / dy);
        if (dy > 0) {
            for (Surface surface : surfaces) {
                if (!surface.oneWay || fromY > surface.top || toY <= surface.top) continue;
                float hit = (surface.top - fromY) / dy;
                float x = fromX + hit * dx;
                if (x > surface.left && x < surface.right) fraction = Math.min(fraction, hit);
            }
        }
        return fraction;
    }

    private float firstSolidFraction(float fromX, float fromY, float toX, float toY) {
        float dx = toX - fromX, dy = toY - fromY;
        float fraction = 1;
        for (Surface surface : surfaces) {
            if (surface.oneWay) continue;
            float enter = 0, leave = fraction;
            if (dx == 0) {
                if (fromX <= surface.left || fromX >= surface.right) continue;
            } else {
                float a = (surface.left - fromX) / dx, b = (surface.right - fromX) / dx;
                enter = Math.max(enter, Math.min(a, b));
                leave = Math.min(leave, Math.max(a, b));
            }
            if (dy == 0) {
                if (fromY <= surface.top || fromY >= surface.bottom) continue;
            } else {
                float a = (surface.top - fromY) / dy, b = (surface.bottom - fromY) / dy;
                enter = Math.max(enter, Math.min(a, b));
                leave = Math.min(leave, Math.max(a, b));
            }
            if (enter < leave) fraction = enter;
        }
        return fraction;
    }

    Surface support(float x, float y, float radius, Surface ignored) {
        for (Surface surface : surfaces) {
            if (surface != ignored && Math.abs(y - surface.top) < 0.01f
                && x + radius > surface.left && x - radius < surface.right) return surface;
        }
        return null;
    }

    Ladder ladderAt(float x, float y, int direction) {
        for (Ladder ladder : ladders) {
            if (Math.abs(x - ladder.x) > ladder.halfWidth || y < ladder.top || y > ladder.bottom) continue;
            if ((direction < 0 && y > ladder.top) || (direction > 0 && y < ladder.bottom)) return ladder;
        }
        return null;
    }
}
