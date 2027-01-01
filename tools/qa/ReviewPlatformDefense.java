import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.scene.PlatformerView;

import java.lang.reflect.Proxy;

/** Kiểm phòng thủ bằng input chuột với chuột địch 36 HP trong phòng thử. */
public final class ReviewPlatformDefense extends ApplicationAdapter {
    private final GearsmithGame game = GearsmithGame.platformerPreview();
    private final int hero, family;
    private final String output;
    private final boolean images, left;
    private int tick, key = -1, parryTick = -1, ammo;
    private boolean guard, click, leftHeld, blocked, counterHit, hurt, defeated;

    private ReviewPlatformDefense(int hero, int family, String output, boolean images, boolean left) {
        this.hero = hero;
        this.family = family;
        this.output = output;
        this.images = images;
        this.left = left;
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(960, 540);
        config.setForegroundFPS(0);
        config.useVsync(false);
        config.setPreferencesConfig(args[2] + "/prefs/", Files.FileType.Local);
        java.util.List<String> options = java.util.Arrays.asList(args).subList(3, args.length);
        new Lwjgl3Application(new ReviewPlatformDefense(Integer.parseInt(args[0]), Integer.parseInt(args[1]),
            args[2], options.contains("--images"), options.contains("--left")));
    }

    @Override public void create() {
        game.create();
        Input input = Gdx.input;
        Graphics graphics = Gdx.graphics;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed", "isKeyPressed" -> key == (int) args[0];
                case "isButtonJustPressed" -> (int) args[0] == Input.Buttons.LEFT && click;
                case "isButtonPressed" -> (int) args[0] == Input.Buttons.LEFT && leftHeld
                    || (int) args[0] == Input.Buttons.RIGHT && guard;
                default -> method.invoke(input, args);
            });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
            (proxy, method, args) -> method.getName().equals("getDeltaTime") ? PlatformMotion.STEP
                : method.invoke(graphics, args));
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        require(tick < 4500, "Hết thời gian replay");
        key = -1;
        guard = click = leftHeld = false;
        if (tick < hero) key = Input.Keys.F5;
        if (tick == 5) key = Input.Keys.F3;
        if (tick >= 8 && tick < 8 + family) key = Input.Keys.F6;
        PlatformerView view = view();
        DungeonEncounter combat = (DungeonEncounter) ReviewBench.get(view, "encounter");
        if (tick < 18) {
            game.render();
            tick++;
            return;
        }
        if (defeated && view.canRespawn()) {
            key = Input.Keys.F;
            game.render();
            DungeonEncounter revived = (DungeonEncounter) ReviewBench.get(view(), "encounter");
            require((boolean) ReviewBench.get(view(), "camp") && revived.health() == revived.maxHealth()
                && revived.ammunition() == ammo, "Hồi sinh ở Trại và giữ đạn qua cổng");
            capture("respawn");
            System.out.printf("PASS hero=%d family=%d facing=%s block parry counter hurt death respawn tick=%d%n",
                hero, family, left ? "left" : "right", tick);
            Gdx.app.exit();
            return;
        }
        DungeonEncounter.Rat rat = combat.rats()[0];
        if (tick == 18) {
            require((int) ReviewBench.get(view, "hero") == hero && (int) ReviewBench.get(view, "family") == family
                && "enemy.rat".equals(rat.assetId) && rat.hp == 36, "Bố trí đúng lớp, họ và HP địch");
            PlatformMotion motion = (PlatformMotion) ReviewBench.get(view, "motion");
            // Cô lập cự ly đỡ và phản đòn. Địch vẫn dùng AI và sát thương gốc.
            ReviewBench.setFloat(motion, "x", 710);
            ReviewBench.setFloat(motion, "previousX", 710);
            rat.x = left ? 690 : 730;
            if (left) key = Input.Keys.A;
            ammo = combat.ammunition();
        }
        if (!blocked) guard = true;
        else if (parryTick < 0) guard = rat.windup > 0 && rat.windup < 0.075f;
        else if (tick == parryTick + 12) click = leftHeld = true;

        int hp = combat.health(), enemyHp = rat.hp;
        game.render();
        if (!blocked && combat.blockCommitted()) {
            require(!combat.parryHit() && combat.health() < hp, "Giữ đỡ giảm sát thương và không kích hoạt parry");
            blocked = true;
            capture("block");
            System.out.printf("BLOCK tick=%d HP=%d->%d%n", tick, hp, combat.health());
        }
        if (parryTick < 0 && combat.parryHit()) {
            require(combat.health() == hp && combat.counterReady(), "Parry giữ HP và mở phản đòn");
            require((float) ReviewBench.get(view, "parryPoseRemaining") > 0.15f, "Parry kích hoạt pose ngay cùng tick");
            require((int) ReviewBench.get(view, "parryFacing") == (left ? -1 : 1), "Pose parry giữ đúng hướng đỡ");
            JsonValue binding = (JsonValue) ReviewBench.get(view, "drawnHeroBinding");
            if (family != 0) {
                require(binding != null && binding.getString("clip").endsWith("_guard_parry_sequence")
                    && (int) ReviewBench.get(view, "drawnHeroFrame") % 4 >= 2, "Đúng frame parry của họ vũ khí chung");
            }
            parryTick = tick;
            capture("parry");
            System.out.printf("PARRY tick=%d HP=%d%n", tick, hp);
        }
        if (tick == parryTick + 11) {
            if (family != 0) require((int) ReviewBench.get(view, "drawnHeroFrame") % 4 == 3, "Parry chạy tiếp tới frame thứ hai");
            capture("parry-recovery");
        }
        if (!counterHit && combat.counterSwing() && rat.hp < enemyHp) {
            require(combat.ammunition() == ammo, "Phản đòn giữ đạn");
            counterHit = true;
            capture("counter");
            System.out.printf("COUNTER tick=%d enemyHP=%d->%d%n", tick, enemyHp, rat.hp);
        }
        if (counterHit && !hurt && combat.health() < hp && combat.health() > 0) {
            require(combat.hurt(), "Sát thương kích hoạt pose hurt");
            hurt = true;
            capture("hurt");
        }
        if (!defeated && combat.health() == 0) {
            require(counterHit && hurt, "Đã quan sát phản đòn và hurt trước khi ngã");
            defeated = true;
            capture("defeat");
        }
        tick++;
    }

    private PlatformerView view() { return (PlatformerView) ReviewBench.get(game, "platformerRoom"); }

    private void capture(String name) {
        if (!images) return;
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.local(output + "/" + name + ".png"), image, -1, true); }
        finally { image.dispose(); }
    }

    @Override public void dispose() { game.dispose(); }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
