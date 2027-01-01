package gearsmith.game.platformer;

import gearsmith.game.combat.DodgeAction;

/** Mô phỏng di chuyển ở 120 Hz, độc lập với renderer và bàn phím. */
public final class PlatformMotion {
    public enum DashProfile { LINEAR_DECELERATION, FRONT_LOADED }

    public static final DashProfile DEFAULT_DASH_PROFILE = DashProfile.FRONT_LOADED;
    public static final float STEP = 1f / 120f;
    public static final float DASH_SECONDS = 0.20f;
    public static final float RADIUS = 17f;
    public static final float BODY_HEIGHT = 96f;
    private static final float RUN_SPEED = 250f;
    private static final float GRAVITY = 1450f;
    private static final float JUMP_SPEED = 620f;
    private static final float JUMP_RELEASE_SPEED = 245f;
    private static final float CLIMB_SPEED = 130f;
    private static final float DASH_START_SPEED = 1375f;
    private static final float DASH_END_SPEED = 675f;
    private static final int COYOTE_TICKS = 9;
    private static final int BUFFER_TICKS = 12;
    private final PlatformWorld world;
    private final DodgeAction dodge;
    private float x, y, vx, vy, dashTravel, landingSpeed;
    private float previousX, previousY;
    private int facing = 1, dashFacing;
    private int coyote, jumpBuffer;
    private boolean grounded, airDashUsed, airDash, dashBlocked, landed, launched;
    private PlatformWorld.Surface dropped;
    private PlatformWorld.Ladder ladder;
    private DodgeAction.Result dodgeResult = DodgeAction.Result.NONE;
    private DashProfile dashProfile, activeDashProfile;

    public PlatformMotion(PlatformWorld world, DodgeAction dodge, float x, float y) {
        this(world, dodge, x, y, DEFAULT_DASH_PROFILE);
    }

    public PlatformMotion(PlatformWorld world, DodgeAction dodge, float x, float y, DashProfile dashProfile) {
        this.world = world;
        this.dodge = dodge;
        this.dashProfile = activeDashProfile = dashProfile;
        this.x = previousX = x;
        this.y = previousY = y;
        grounded = world.support(x, y, RADIUS) != null;
    }

    public void step(int horizontal, int climb, boolean jumpPressed, boolean jumpHeld,
                     boolean dropPressed, boolean dashPressed, float speedScale) {
        previousX = x;
        previousY = y;
        landed = launched = false;
        landingSpeed = 0;
        if (!dodge.active() && horizontal != 0) facing = horizontal;
        if (jumpPressed) jumpBuffer = BUFFER_TICKS;
        if (grounded) coyote = COYOTE_TICKS;
        dodgeResult = DodgeAction.Result.NONE;
        if (dashPressed) {
            dodgeResult = !grounded && airDashUsed ? DodgeAction.Result.BUSY : dodge.request();
            if (dodgeResult == DodgeAction.Result.STARTED) {
                airDash = !grounded;
                airDashUsed |= airDash;
                dashFacing = facing;
                activeDashProfile = dashProfile;
                dashTravel = 0;
                dashBlocked = false;
                ladder = null;
                vy = 0;
            }
        }
        float elapsed = dodge.elapsed();
        float dashTime = dodge.advance(STEP);
        if (dashTime > 0) {
            float distance = dashDistance(elapsed + dashTime) - dashDistance(elapsed);
            if (!dashBlocked) {
                float target = x + dashFacing * distance;
                x = world.sweepX(x, y, target, RADIUS, BODY_HEIGHT);
                dashBlocked = x != target;
            }
            vx = (x - previousX) / STEP;
            dashTravel += Math.abs(x - previousX);
            grounded = world.support(x, y, RADIUS, dropped) != null;
            if (grounded) airDashUsed = false;
            if (dashBlocked) vx = 0;
            else if (!dodge.active()) vx = dashFacing * RUN_SPEED * speedScale;
        } else {
            move(horizontal, climb, jumpHeld, dropPressed, speedScale);
        }
        if (jumpBuffer > 0) jumpBuffer--;
        if (!grounded && coyote > 0) coyote--;
    }

    private void move(int horizontal, int climb, boolean jumpHeld, boolean dropPressed, float speedScale) {
        if (dropped != null && y > dropped.top + 0.01f) dropped = null;
        if (dropPressed && grounded) {
            PlatformWorld.Surface support = world.support(x, y, RADIUS);
            if (support != null && support.oneWay) {
                dropped = support;
                coyote = jumpBuffer = 0;
                grounded = false;
            }
        }
        if (jumpBuffer > 0 && (coyote > 0 || ladder != null)) {
            jumpBuffer = coyote = 0;
            vy = -JUMP_SPEED;
            grounded = false;
            ladder = null;
            launched = true;
        }
        if (!launched && !dropPressed && climb != 0 && ladder == null) {
            PlatformWorld.Ladder candidate = reachableLadder(climb);
            if (candidate != null) {
                ladder = candidate;
                x = ladder.x;
                vx = vy = 0;
            }
        }
        if (ladder != null && (climb != 0 || horizontal == 0)) {
            advanceLadder(climb);
            return;
        }
        ladder = null;
        float desired = horizontal * RUN_SPEED * speedScale;
        float acceleration = horizontal == 0 ? (grounded ? 2300 : 500) : (grounded ? 1950 : 1450);
        vx += Math.max(-acceleration * STEP, Math.min(acceleration * STEP, desired - vx));
        float targetX = x + vx * STEP;
        x = world.sweepX(x, y, targetX, RADIUS, BODY_HEIGHT);
        if (x != targetX) vx = 0;
        if (grounded && world.support(x, y, RADIUS, dropped) != null) return;
        if (!jumpHeld && !launched && vy < -JUMP_RELEASE_SPEED) vy = -JUMP_RELEASE_SPEED;
        float targetY = y + vy * STEP + GRAVITY * STEP * STEP / 2;
        y = world.sweepY(x, y, targetY, RADIUS, BODY_HEIGHT, dropped);
        float fallSpeed = vy + GRAVITY * STEP;
        vy = y == targetY ? fallSpeed : 0;
        boolean hasSupport = targetY >= previousY && world.support(x, y, RADIUS, dropped) != null;
        landed = hasSupport && !grounded;
        if (landed) landingSpeed = Math.max(0, fallSpeed);
        grounded = hasSupport;
        if (grounded) {
            airDashUsed = false;
            vy = 0;
        }
    }

    private void advanceLadder(int direction) {
        float target = Math.max(ladder.top, Math.min(ladder.bottom, y + direction * CLIMB_SPEED * STEP));
        PlatformWorld.Surface ignore = world.support(x, ladder.top, RADIUS);
        y = world.sweepY(x, y, target, RADIUS, BODY_HEIGHT, ignore != null && ignore.oneWay ? ignore : null);
        grounded = y == ladder.top || y == ladder.bottom;
        if (grounded) {
            ladder = null;
            airDashUsed = false;
        } else coyote = 0;
    }

    private float dashDistance(float elapsed) {
        if (activeDashProfile == DashProfile.FRONT_LOADED) {
            float remaining = 1 - elapsed / DASH_SECONDS;
            // ∫ (400 + 1.875 × (1 - t/T)²) dt = 205 px trên 200 ms.
            return 400 * elapsed + 125 * (1 - remaining * remaining * remaining);
        }
        return elapsed * (DASH_START_SPEED + (DASH_END_SPEED - DASH_START_SPEED) * elapsed / (2 * DASH_SECONDS));
    }

    public void setDashProfile(DashProfile profile) { dashProfile = profile; }
    public DashProfile dashProfile() { return dashProfile; }
    public DashProfile activeDashProfile() { return activeDashProfile; }

    public void slide(float distance) {
        x = world.sweepX(x, y, x + facing * distance, RADIUS, BODY_HEIGHT);
        grounded = world.support(x, y, RADIUS, dropped) != null;
    }

    public float x() { return x; }
    public float y() { return y; }
    public float velocityX() { return vx; }
    public float velocityY() { return vy; }
    public float dashTravel() { return dashTravel; }
    public float renderX(float fraction) { return previousX + (x - previousX) * fraction; }
    public float renderY(float fraction) { return previousY + (y - previousY) * fraction; }
    public int facing() { return facing; }
    public boolean grounded() { return grounded; }
    public boolean climbing() { return ladder != null; }
    public boolean canClimb() {
        return climbing() || reachableLadder(-1) != null || reachableLadder(1) != null;
    }

    private PlatformWorld.Ladder reachableLadder(int direction) {
        PlatformWorld.Ladder candidate = world.ladderAt(x, y, direction);
        return candidate != null && world.sweepX(x, y, candidate.x, RADIUS, BODY_HEIGHT) == candidate.x ? candidate : null;
    }

    public boolean airDash() { return dodge.active() && airDash; }
    public boolean landed() { return landed; }
    public float landingSpeed() { return landingSpeed; }
    public boolean launched() { return launched; }
    public boolean droppingThroughPlatform() { return dropped != null; }
    public DodgeAction.Result dodgeResult() { return dodgeResult; }
}
