import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import gearsmith.game.GearsmithGame;
import gearsmith.game.scene.Exploration;
import gearsmith.game.ui.GameSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;

public final class R5UiSmoke extends ApplicationAdapter {
    private final GearsmithGame game = new GearsmithGame();
    private final String screenshots;
    private int phase;
    private int key = -1;
    private float pauseX, pauseY;
    private long start;

    private R5UiSmoke(String screenshots) {
        this.screenshots = screenshots;
    }

    public static void main(String[] args) {
        int width = args.length == 0 ? 960 : Integer.parseInt(args[0]);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(120);
        config.setPreferencesConfig("build/r5-check/prefs/" + UUID.randomUUID() + "/", Files.FileType.Local);
        new Lwjgl3Application(new R5UiSmoke(args.length > 1 ? args[1] : null), config);
    }

    @Override
    public void create() {
        game.create();
        Input input = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> {
                if (method.getName().equals("isKeyJustPressed")) return (int) args[0] == key;
                if (method.getName().equals("isKeyPressed")) return (int) args[0] == Input.Keys.D && phase == 13;
                return method.invoke(input, args);
            });
        start = System.nanoTime();
    }

    @Override
    public void resize(int width, int height) {
        game.resize(width, height);
    }

    @Override
    public void render() {
        require(System.nanoTime() - start < 15_000_000_000L, "timeout at " + phase);
        game.render();
        key = -1;
        switch (phase++) {
            case 0: capture("menu"); key = Input.Keys.F2; break;
            case 1: screen("MENU"); key = Input.Keys.DOWN; break;
            case 2: key = Input.Keys.ENTER; break;
            case 3: screen("MENU"); key = Input.Keys.DOWN; break;
            case 4: key = Input.Keys.ENTER; break;
            case 5: screen("SETTINGS"); key = Input.Keys.LEFT; break;
            case 6:
                require(new GameSettings().percent(GameSettings.Volume.MASTER) == 90, "master volume persists");
                capture("settings");
                key = Input.Keys.DOWN;
                break;
            case 7: key = Input.Keys.LEFT; break;
            case 8:
                GameSettings fresh = new GameSettings();
                require(fresh.percent(GameSettings.Volume.MUSIC) == 90, "music volume persists");
                require(Math.abs(fresh.gain(GameSettings.Volume.MUSIC) - 0.81f) < 0.0001f, "master and music gains combine");
                require(fresh.percent(GameSettings.Volume.AMBIENCE) == 100, "ambience is independent of music");
                key = Input.Keys.ESCAPE;
                break;
            case 9: screen("MENU"); key = Input.Keys.ENTER; break;
            case 10: screen("CAMPAIGN"); capture("camp"); key = Input.Keys.ESCAPE; break;
            case 11:
                screen("PAUSE");
                capture("pause");
                pauseX = scene().x;
                pauseY = scene().y;
                break;
            case 12: break;
            case 13:
                require(scene().x == pauseX && scene().y == pauseY, "movement is suspended while paused");
                key = Input.Keys.ESCAPE;
                break;
            case 14: screen("CAMPAIGN"); key = Input.Keys.ESCAPE; break;
            case 15: screen("PAUSE"); key = Input.Keys.UP; break;
            case 16: key = Input.Keys.ENTER; break;
            case 17: screen("CONFIRM_EXIT"); key = Input.Keys.ESCAPE; break;
            case 18:
                screen("PAUSE");
                System.out.println("PASS: R5 menu, independent persisted volume, pause/resume and exit confirmation");
                Gdx.app.exit();
                break;
            default: break;
        }
    }

    @Override
    public void dispose() {
        game.dispose();
    }

    private void capture(String name) {
        if (screenshots == null) return;
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try {
            PixmapIO.writePNG(Gdx.files.local(screenshots + "/" + name + ".png"), pixels, 4, true);
        } finally {
            pixels.dispose();
        }
    }

    private Exploration scene() {
        return (Exploration) field(field(game, "exploration"), "exploration");
    }

    private void screen(String expected) {
        require(expected.equals(field(game, "screen").toString()), "expected " + expected + " in phase " + (phase - 1));
    }

    private static Object field(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
