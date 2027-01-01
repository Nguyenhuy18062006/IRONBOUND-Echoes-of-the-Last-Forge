import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import java.io.*;
import java.lang.reflect.Proxy;

public final class ReviewCharge extends ApplicationAdapter {
    final GearsmithGame game = GearsmithGame.platformerPreview();
    final int hero, family;
    final String output;
    int frame, pressed = -1, held = -1;
    boolean started, released;
    Process recorder;
    OutputStream video;
    final byte[] pixels = new byte[960 * 540 * 4];

    ReviewCharge(int hero, int family, String output) {
        this.hero = hero;
        this.family = family;
        this.output = output;
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(960, 540);
        config.setForegroundFPS(60);
        config.useVsync(false);
        config.setPreferencesConfig(System.getProperty("ironbound.qa.work", "build/handoff/r531-review-work") + "/prefs/charge/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewCharge(Integer.parseInt(args[0]), Integer.parseInt(args[1]), args[2]), config);
    }

    @Override public void create() {
        game.create();
        Input input = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(), new Class[]{Input.class}, (p, m, a) -> {
            if (m.getName().equals("isKeyPressed")) return (int)a[0] == held;
            if (m.getName().equals("isKeyJustPressed")) return (int)a[0] == R531ReviewCapture.replayKey(pressed);
            if (m.getName().equals("isButtonJustPressed")) return (int)a[0] == Input.Buttons.LEFT && pressed == Input.Keys.R;
            if (m.getName().equals("isButtonPressed")) return (int)a[0] == Input.Buttons.LEFT && held == Input.Keys.R;
            return m.invoke(input, a);
        });
        Graphics graphics = Gdx.graphics;
        Gdx.graphics = (Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class[]{Graphics.class},
            (p, m, a) -> m.getName().equals("getDeltaTime") ? 1f/60f : m.invoke(graphics, a));
        try {
            recorder = new ProcessBuilder(System.getProperty("ironbound.qa.python", "python"), "-X", "utf8", "tools/record_r521.py", "960", "540", output + "/playback.mp4")
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
            video = new BufferedOutputStream(recorder.getOutputStream());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        pressed = held = -1;
        if (frame < hero) pressed = Input.Keys.F5;
        if (frame == 5) pressed = Input.Keys.F3;
        if (frame >= 8 && frame < 8 + family) pressed = Input.Keys.F6;
        Object view = ReviewBench.get(game, "platformerRoom");
        PlatformMotion motion = (PlatformMotion)ReviewBench.get(view, "motion");
        DungeonEncounter encounter = (DungeonEncounter)ReviewBench.get(view, "encounter");
        if (frame == 22) {
            if ((int)ReviewBench.get(view, "hero") != hero || (int)ReviewBench.get(view, "family") != family)
                throw new IllegalStateException("fixture identity");
            ReviewBench.setFloat(motion, "x", 420);
            ReviewBench.setFloat(motion, "previousX", 420);
            encounter.rats()[0].x = 790;
            encounter.rats()[0].y = motion.y();
        }
        if (frame == 26) held = Input.Keys.D;
        if (frame == 38) pressed = Input.Keys.R;
        if (frame >= 38 && frame < 94) held = Input.Keys.R;
        if (frame == 94) {
            encounter.rats()[0].x = 468;
            encounter.rats()[0].y = motion.y();
            System.out.println("TARGET_POSITION_FIXTURE " + (frame - 30));
        }
        game.render();
        if (frame >= 30) {
            if (!started && encounter.charging()) {
                started = true;
                System.out.println("CHARGE_START " + (frame - 30));
            }
            if (!released && encounter.heavySwing()) {
                released = true;
                System.out.println("HEAVY_RELEASE " + (frame - 30));
            }
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, 960, 540);
            try {
                image.getPixels().get(pixels);
                video.write(pixels);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            } finally { image.dispose(); }
        }
        if (++frame == 169) {
            System.out.println(started && released ? "PASS charged" : "NOT_TESTED charged release");
            Gdx.app.exit();
        }
    }

    @Override public void dispose() {
        try {
            video.close();
            if (recorder.waitFor() != 0) throw new IllegalStateException("capture encoder");
        } catch (Exception e) { throw new IllegalStateException(e); }
        finally { game.dispose(); }
    }
}
