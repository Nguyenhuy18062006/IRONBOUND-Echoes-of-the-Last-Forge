import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.presentation.ForgeLighting;
import gearsmith.game.presentation.IdleBreathing;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

/** Ghi renderer thật. Fixture chỉ cố định điều kiện của vòng idle, không thay thế clip hoặc pose. */
public final class ReviewIdle532 extends ApplicationAdapter {
    private static final String[] HEROES = {"smith", "runebound", "rogue", "gadgeteer"};
    private static final String[] FAMILIES = {"native", "bow", "magic"};
    private static final ForgeLighting.Mode[] SHADERS = {ForgeLighting.Mode.LITE, ForgeLighting.Mode.LIT, ForgeLighting.Mode.OFF};
    private static final int[][] PERIODS = {{2300,1480,1210},{2080,1260,1090},{1920,1240,980},{2180,1400,1120}};
    private final GearsmithGame game = GearsmithGame.platformerPreview();
    private final int hero, family;
    private final String output;
    private final Set<Integer> frames = new HashSet<>();
    private final byte[] pixels = new byte[960 * 540 * 4];
    private Process encoder;
    private OutputStream video;
    private int setup, scenario, frame, wraps, sample, pressed = -1, held = -1;
    private float previousPhase, x0, y0;

    private ReviewIdle532(int hero, int family, String output) {
        this.hero = hero;
        this.family = family;
        this.output = output;
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(960, 540);
        config.setForegroundFPS(0);
        config.useVsync(false);
        config.setPreferencesConfig(System.getProperty("ironbound.qa.work", "build/qa/r532") + "/idle-prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewIdle532(Integer.parseInt(args[0]), Integer.parseInt(args[1]), args[2]), config);
    }

    @Override public void create() {
        game.create();
        Input input = Gdx.input;
        Graphics graphics = Gdx.graphics;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (p, method, args) -> {
            if (method.getName().equals("isKeyJustPressed")) return (int) args[0] == pressed;
            if (method.getName().equals("isKeyPressed")) return (int) args[0] == held;
            return method.invoke(input, args);
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (p, method, args) -> method.getName().equals("getDeltaTime") ? 1f / 60 : method.invoke(graphics, args));
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        pressed = held = -1;
        if (setup <= hero + family) {
            pressed = setup == 0 ? Input.Keys.F3 : setup <= hero ? Input.Keys.F5 : Input.Keys.F6;
            setup++;
            game.render();
            return;
        }
        Object view = ReviewBench.get(game, "platformerRoom");
        PlatformMotion motion = (PlatformMotion) ReviewBench.get(view, "motion");
        DodgeAction dodge = (DodgeAction) ReviewBench.get(view, "dodge");
        DungeonEncounter encounter = (DungeonEncounter) ReviewBench.get(view, "encounter");
        ForgeLighting lighting = (ForgeLighting) ReviewBench.get(view, "lighting");
        IdleBreathing breathing = (IdleBreathing) ReviewBench.get(view, "idleBreathing");
        int shaderIndex = scenario / 6;
        int direction = scenario % 6 < 3 ? 1 : -1;
        int modeIndex = scenario % 3;
        IdleBreathing.Mode target = IdleBreathing.Mode.values()[modeIndex];
        if (frame == 0) {
            if (lighting.mode() != SHADERS[shaderIndex]) pressed = Input.Keys.F2;
            for (DungeonEncounter.Rat rat : encounter.rats()) {
                rat.x = 1120;
                rat.y = motion.y();
                rat.stagger = 30;
            }
            if (target == IdleBreathing.Mode.COMBAT) encounter.rats()[0].x = motion.x() + 160;
            dodge.restoreStamina(target == IdleBreathing.Mode.EXHAUSTED ? 8 : dodge.maxStamina(), 0);
            ReviewBench.setFloat(dodge, "regenRemaining", 30);
            System.out.printf("IDLE_CASE %s %s %d %s %s %d %d%n", HEROES[hero], FAMILIES[family], scenario,
                target, SHADERS[shaderIndex], direction, sample);
        }
        if (frame == 1 && motion.facing() != direction) held = direction > 0 ? Input.Keys.D : Input.Keys.A;
        game.render();
        if (frame == 8) {
            x0 = motion.x(); y0 = motion.y();
            previousPhase = breathing.phase();
        }
        if (frame >= 8) {
            JsonValue binding = (JsonValue) ReviewBench.get(view, "drawnHeroBinding");
            require(motion.grounded() && motion.x() == x0 && motion.y() == y0 && motion.facing() == direction, "Chân trượt hoặc sai hướng");
            require(breathing.mode() == target && lighting.mode() == SHADERS[shaderIndex], "Sai idle mode hoặc shader");
            require(binding.getString("asset").equals("r532.hero." + HEROES[hero] + "." + FAMILIES[family])
                && binding.getString("clip").equals(target.action), "Rơi về idle fallback");
            frames.add((int) ReviewBench.get(view, "drawnHeroFrame"));
            if (breathing.phase() < previousPhase) wraps++;
            previousPhase = breathing.phase();
        }
        if (shaderIndex == 0 && (frame & 1) == 0) capture();
        if (++frame >= 10 + (int) Math.ceil(PERIODS[hero][modeIndex] * 0.18)) {
            require(wraps >= 3 && frames.size() == (modeIndex == 0 ? 16 : 12), "Thiếu vòng hoặc frame");
            System.out.printf("IDLE_PASS %d %s %s %d %d %d %d%n", scenario, target, lighting.mode(), direction, wraps, frames.size(), sample);
            frames.clear();
            wraps = frame = 0;
            if (++scenario == 18) Gdx.app.exit();
        }
    }

    private void capture() {
        try {
            if (video == null) {
                encoder = new ProcessBuilder(System.getProperty("ironbound.qa.python", "python"), "-X", "utf8",
                    "tools/record_r521.py", "960", "540", output + "/idle.mp4", "30")
                    .redirectError(ProcessBuilder.Redirect.INHERIT).start();
                video = new BufferedOutputStream(encoder.getOutputStream());
            }
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, 960, 540);
            try {
                image.getPixels().get(pixels);
                video.write(pixels);
                sample++;
            } finally { image.dispose(); }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    @Override public void dispose() {
        try {
            if (video != null) {
                video.close();
                require(encoder.waitFor() == 0, "Lỗi mã hóa video");
            }
        } catch (IOException | InterruptedException e) { throw new IllegalStateException(e); }
        finally { game.dispose(); }
    }
}
