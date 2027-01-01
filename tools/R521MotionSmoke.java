import gearsmith.game.combat.DodgeAction;
import gearsmith.game.platformer.PlatformCamera;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.platformer.PlatformWorld.Material;
import gearsmith.game.presentation.SurfaceEffects;

public final class R521MotionSmoke {
    private static final float STEP = PlatformMotion.STEP;
    private static final PlatformWorld.Surface FLOOR = new PlatformWorld.Surface(0, 610, 1440, 110, false);
    private static final PlatformWorld.Surface LEDGE = new PlatformWorld.Surface(85, 510, 110, 28, true);
    private static final PlatformWorld.Surface MID = new PlatformWorld.Surface(240, 410, 410, 28, true);
    private static final PlatformWorld.Surface WALL = new PlatformWorld.Surface(390, 460, 15, 150, false);
    private static final PlatformWorld.Surface CEILING = new PlatformWorld.Surface(220, 450, 120, 32, false);
    private static final PlatformWorld.Ladder LADDER = new PlatformWorld.Ladder(445, 38, 410, 610);

    public static void main(String[] args) {
        PlatformMotion fresh = new PlatformMotion(world(FLOOR), dodge(), 100, 610);
        for (int tick = 0; tick < 6; tick++) fresh.step(1, 0, false, false, false, tick == 0, 1);
        near(fresh.x() - 100, 92.265625, 0.05, "B là dash mặc định ở 50 ms");
        for (PlatformMotion.DashProfile profile : PlatformMotion.DashProfile.values()) dash(profile);
        dashProfileLock();
        jump();
        surfaceContacts();
        ladder();
        replay();
        PlatformWorld.Surface left = new PlatformWorld.Surface(0, 610, 100, 10, false);
        PlatformWorld.Surface middle = new PlatformWorld.Surface(100, 610, 12, 10, true);
        PlatformWorld.Surface right = new PlatformWorld.Surface(112, 610, 150, 10, false);
        PlatformWorld joined = world(right, middle, left);
        check(joined.groundEnemyStep(90, 610, 160, 610) && joined.groundEnemyStep(160, 610, 100, 610),
            "Quái qua các đoạn sàn liền ở cả hai hướng");
        check(!world(left, right).groundEnemyStep(90, 610, 160, 610), "Quái dừng trước khe");
    }

    private static void dash(PlatformMotion.DashProfile profile) {
        DodgeAction dodge = dodge();
        PlatformMotion actor = new PlatformMotion(world(FLOOR), dodge, 100, 610);
        actor.setDashProfile(profile);
        boolean frontLoaded = profile == PlatformMotion.DashProfile.FRONT_LOADED;
        actor.step(1, 0, false, false, false, true, 1);
        near(actor.x(), frontLoaded ? 118.316 : 111.337, 0.02, "dash bắt đầu ngay tick đầu");
        float firstSpeed = actor.velocityX();
        float at50 = 0, at100 = 0, at150 = 0;
        int ticks = 1;
        int immune = 0;
        while (dodge.active()) {
            if (dodge.invulnerable()) immune++;
            actor.step(1, 0, false, false, false, true, 1);
            ticks++;
            check(actor.dodgeResult() == DodgeAction.Result.COOLDOWN, "Nhấn lại giữa lượt giữ nguyên chi phí và quãng đường");
            double t = ticks / 120.0;
            double expected = frontLoaded ? 400 * t + 125 * (1 - Math.pow(1 - t / 0.2, 3)) : 1375 * t - 1750 * t * t;
            near(actor.x() - 100, expected, 0.05, "Đường cong tại tick " + ticks);
            if (ticks == 6) at50 = actor.dashTravel();
            if (ticks == 12) at100 = actor.dashTravel();
            if (ticks == 18) at150 = actor.dashTravel();
        }
        near(actor.x() - 100, 205, 0.02, "quãng đường dash");
        near(ticks * STEP, 0.2, 0.0001, "thời lượng dash");
        near(dodge.stamina(), 80, 0.001, "phí dash");
        check(immune == 19, "số tick trong cửa sổ miễn nhiễm 40–200 ms");
        near(at50, frontLoaded ? 92.266 : 64.375, 0.02, "quãng đường ở 50 ms");
        near(at100, frontLoaded ? 149.375 : 120, 0.02, "quãng đường ở 100 ms");
        near(at150, frontLoaded ? 183.047 : 166.875, 0.02, "quãng đường ở 150 ms");
        System.out.printf("Dash %s: %.2f px, %.1f ms, %.1f px/s tick đầu, %d tick miễn nhiễm, %.2f/%.2f/%.2f px%n",
            profile, actor.x() - 100, ticks * STEP * 1000, firstSpeed, immune, at50, at100, at150);

        dodge = dodge();
        actor = new PlatformMotion(world(FLOOR, WALL), dodge, 300, 610);
        actor.setDashProfile(profile);
        for (int i = 0; i < 24; i++) actor.step(1, 0, false, false, false, i == 0, 1);
        near(actor.x(), 390 - PlatformMotion.RADIUS, 0.001, "dash dừng trước tường mỏng");

        dodge = dodge();
        actor = new PlatformMotion(world(FLOOR), dodge, 100, 610);
        actor.setDashProfile(profile);
        actor.step(0, 0, true, true, false, false, 1);
        for (int i = 0; i < 10; i++) actor.step(0, 0, false, true, false, false, 1);
        actor.step(1, 0, false, true, false, true, 1);
        check(actor.airDash(), "dash trên không");
        for (int i = 0; i < 70; i++) {
            actor.step(0, 0, false, false, false, true, 1);
            if (!actor.grounded() && !dodge.active()) {
                check(actor.dodgeResult() == DodgeAction.Result.BUSY, "chặn dash lần hai khi đang bay");
            }
            if (actor.grounded()) break;
        }
        check(actor.grounded(), "tiếp đất sau dash");
        for (int i = 0; i < 72; i++) actor.step(0, 0, false, false, false, false, 1);
        actor.step(0, 0, false, false, false, true, 1);
        check(actor.dodgeResult() == DodgeAction.Result.STARTED, "tiếp đất khôi phục lượt dash");
    }

    private static void dashProfileLock() {
        DodgeAction dodge = dodge();
        PlatformMotion actor = new PlatformMotion(world(FLOOR), dodge, 500, 610);
        actor.step(-1, 0, false, false, false, true, 1);
        actor.setDashProfile(PlatformMotion.DashProfile.LINEAR_DECELERATION);
        for (int i = 1; i < 6; i++) actor.step(1, 0, false, false, false, false, 1);
        near(500 - actor.x(), 92.265625, 0.05, "Đổi lựa chọn không đổi profile hoặc hướng lượt đang chạy");
        check(actor.facing() == -1 && actor.activeDashProfile() == PlatformMotion.DashProfile.FRONT_LOADED, "Profile và hướng lượt đang chạy");
        for (int i = 6; i < 24; i++) actor.step(0, 0, false, false, false, false, 1);
        actor.step(0, 0, false, false, false, true, 1);
        check(actor.dodgeResult() == DodgeAction.Result.COOLDOWN, "Còn hồi chiêu sau lượt dash");
        for (int i = 0; i < 75; i++) actor.step(0, 0, false, false, false, false, 1);
        float origin = actor.x();
        for (int i = 0; i < 6; i++) actor.step(1, 0, false, false, false, i == 0, 1);
        near(actor.x() - origin, 64.375, 0.05, "Lượt tiếp theo mới dùng profile A đã chọn");

        dodge = dodge();
        actor = new PlatformMotion(world(FLOOR), dodge, 300, 610);
        dodge.spend(81);
        actor.step(0, 0, false, false, false, true, 1);
        check(actor.dodgeResult() == DodgeAction.Result.STAMINA && actor.x() == 300 && dodge.stamina() == 19,
            "Thiếu thể lực không lướt và không mất thêm thể lực");

        PlatformMotion onLedge = new PlatformMotion(world(FLOOR, LEDGE), dodge(), 125, 510);
        for (int i = 0; i < 24; i++) onLedge.step(1, 0, false, false, false, i == 0, 1);
        near(onLedge.x(), 330, 0.05, "Dash qua mép bục một chiều");
        check(!onLedge.grounded(), "Rời mép bục cần trở lại rơi sau dash");
        onLedge.step(0, 0, false, false, false, false, 1);
        check(onLedge.y() > 510, "Gia tốc rơi trở lại sau dash");

        PlatformMotion onLadder = new PlatformMotion(world(FLOOR, MID), dodge(), 445, 610);
        for (int i = 0; i < 35; i++) onLadder.step(0, -1, false, false, false, false, 1);
        check(onLadder.climbing(), "Đang giữa thang trước dash");
        onLadder.step(-1, 0, false, false, false, true, 1);
        check(onLadder.airDash() && !onLadder.climbing(), "Dash rời thang theo hướng yêu cầu");
    }

    private static void jump() {
        PlatformMotion actor = new PlatformMotion(world(FLOOR), dodge(), 100, 610);
        float high = 610;
        for (int i = 0; i < 110; i++) {
            actor.step(0, 0, i == 0, true, false, false, 1);
            high = Math.min(high, actor.y());
        }
        near(610 - high, 132.55, 0.04, "độ cao khi giữ nhảy");
        actor = new PlatformMotion(world(FLOOR), dodge(), 100, 610);
        float low = 610;
        for (int i = 0; i < 110; i++) {
            actor.step(0, 0, i == 0, i < 3, false, false, 1);
            low = Math.min(low, actor.y());
        }
        check(610 - low < 50, "nhả sớm tạo nhảy thấp");
        System.out.printf("Bước nhảy: giữ %.2f px, nhả sớm %.2f px%n", 610 - high, 610 - low);

        actor = new PlatformMotion(world(FLOOR, LEDGE), dodge(), 130, 610);
        for (int i = 0; i < 100; i++) actor.step(0, 0, i == 0, true, false, false, 1);
        near(actor.y(), 510, 0.001, "nhảy xuyên từ dưới và đáp trên bục một chiều");
        actor.step(0, 0, false, false, true, false, 1);
        for (int i = 0; i < 50; i++) actor.step(0, 0, false, false, false, false, 1);
        near(actor.y(), 610, 0.001, "rơi chủ động xuyên đúng bục");

        actor = new PlatformMotion(world(FLOOR, CEILING), dodge(), 265, 610);
        for (int i = 0; i < 20; i++) {
            actor.step(0, 0, i == 0, true, false, false, 1);
            check(actor.y() >= CEILING.bottom + PlatformMotion.BODY_HEIGHT, "không xuyên trần");
        }
        actor = new PlatformMotion(world(FLOOR, LEDGE), dodge(), 190, 510);
        while (actor.grounded()) actor.step(1, 0, false, false, false, false, 1);
        for (int i = 0; i < 6; i++) actor.step(1, 0, false, false, false, false, 1);
        actor.step(1, 0, true, true, false, false, 1);
        check(actor.launched(), "coyote sau khi rời mép");

        actor = new PlatformMotion(world(FLOOR), dodge(), 130, 510);
        while (actor.y() < 590) actor.step(0, 0, false, false, false, false, 1);
        actor.step(0, 0, true, true, false, false, 1);
        for (int i = 0; i < 10 && !actor.launched(); i++) actor.step(0, 0, false, true, false, false, 1);
        check(actor.launched(), "nhảy đệm trước khi chạm sàn");
    }

    private static void surfaceContacts() {
        SurfaceEffects effects = new SurfaceEffects();
        effects.step(Material.STONE, 100, 110, 1);
        effects.step(Material.METAL, 100, 110, -1);
        check(effects.activeParticles() == 0, "Bước thường trên đá và kim loại không có hạt");
        for (Material material : new Material[] {Material.DIRT, Material.SAND, Material.WATER}) {
            effects.clear();
            effects.step(material, 100, 110, 1);
            check(effects.activeParticles() == 2, "Một đợt hạt ngắn cho tiếp xúc " + material);
            effects.advance(0.20f);
            check(effects.activeParticles() == 0, "Hạt hết thời lượng nếu không có tiếp xúc mới");
        }
        effects.land(Material.STONE, 100, 110, 1, 280);
        check(effects.activeParticles() == 0, "Chạm sàn nhẹ trên đá");
        effects.land(Material.STONE, 100, 110, 1, 710);
        check(effects.activeParticles() > 0, "Tiếp đất mạnh có đáp ứng, không dùng khói");
        PlatformMotion motion = new PlatformMotion(world(FLOOR), dodge(), 100, 610);
        float speed = 0;
        for (int i = 0; i < 140; i++) {
            motion.step(0, 0, i == 0, true, false, false, 1);
            if (motion.landed()) speed = motion.landingSpeed();
        }
        check(speed > 600 && motion.landingSpeed() == 0, "Vận tốc trước khi chạm và reset sau tick tiếp đất");
        System.out.printf("PASS surface steps and landing at %.1f px/s%n", speed);
    }

    private static void ladder() {
        PlatformMotion actor = new PlatformMotion(world(FLOOR, MID), dodge(), 480, 610);
        check(!actor.canClimb(), "gợi ý thang chỉ hiện khi đến gần thang");
        actor.step(0, -1, false, false, false, false, 1);
        near(actor.y(), 610, 0.001, "W ở ngoài thang");
        actor = new PlatformMotion(world(FLOOR, MID), dodge(), 440, 610);
        check(actor.canClimb(), "gợi ý thang ở chân thang");
        for (int i = 0; i < 188; i++) actor.step(0, -1, false, false, false, false, 1);
        check(actor.grounded(), "đứng ở đỉnh thang");
        check(actor.canClimb(), "gợi ý đi xuống ở đỉnh thang");
        near(actor.x(), 445, 0.001, "bám trục thang");
        near(actor.y(), 410, 0.001, "lên thang");
        for (int i = 0; i < 188; i++) actor.step(0, 1, false, false, false, false, 1);
        near(actor.y(), 610, 0.001, "xuống thang");
    }

    private static void replay() {
        for (PlatformMotion.DashProfile profile : PlatformMotion.DashProfile.values()) {
            float[] expected = trace(60, profile);
            for (int hz : new int[] {30, 120, 144}) {
                float[] observed = trace(hz, profile);
                for (int i = 0; i < observed.length; i++) near(observed[i], expected[i], 0.001, "replay " + hz + " Hz");
            }
        }
        System.out.println("Replay A/B 30/60/120/144 Hz: vị trí, camera và thể lực trùng nhau trên 480 tick.");
    }

    private static float[] trace(int hz, PlatformMotion.DashProfile profile) {
        PlatformWorld world = world(FLOOR, MID, LEDGE, WALL);
        DodgeAction dodge = dodge();
        PlatformMotion actor = new PlatformMotion(world, dodge, 81, 610);
        actor.setDashProfile(profile);
        PlatformCamera camera = new PlatformCamera(960, 540);
        camera.reset(world, actor.x(), actor.y());
        double accumulator = 0;
        int tick = 0;
        float[] result = new float[480 * 5];
        while (tick < 480) {
            accumulator += 1.0 / hz;
            while (accumulator >= 1.0 / 120 && tick < 480) {
                actor.step(tick < 265 ? 1 : -1, 0, tick == 14 || tick == 140, tick < 63 || tick >= 140,
                    tick == 115, tick == 160 || tick == 280, 1.05f);
                camera.step(world, actor.x(), actor.y(), actor.velocityX());
                result[5 * tick] = actor.x();
                result[5 * tick + 1] = actor.y();
                result[5 * tick + 2] = camera.renderX(1);
                result[5 * tick + 3] = camera.renderY(1);
                result[5 * tick + 4] = dodge.stamina();
                check(camera.renderX(1) >= 480 && camera.renderX(1) <= 960, "camera giữ biên ngang");
                check(camera.renderY(1) >= 270 && camera.renderY(1) <= 450, "camera giữ biên dọc");
                tick++;
                accumulator -= 1.0 / 120;
            }
        }
        return result;
    }

    private static DodgeAction dodge() { return new DodgeAction(100, 20, 0.45f, 20, 0.2f, 0.6f, 0.04f, 0.16f); }
    private static PlatformWorld world(PlatformWorld.Surface... surfaces) {
        return new PlatformWorld(1440, 720, surfaces, new PlatformWorld.Ladder[] {LADDER});
    }

    private static void near(double value, double expected, double tolerance, String message) {
        check(Math.abs(value - expected) <= tolerance, message + " (" + value + ", cần " + expected + ")");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
