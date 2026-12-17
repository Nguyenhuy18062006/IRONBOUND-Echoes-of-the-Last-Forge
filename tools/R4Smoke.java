import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.ScreenUtils;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.scene.Exploration;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Arrays;

public final class R4Smoke extends ApplicationAdapter {
    private final GearsmithGame game = new GearsmithGame();
    private int pressed = -1;
    private int held = -1;
    private int phase = 0;
    private byte[] menu;
    private byte[] camp;
    private byte[] dungeon;
    private long start;
    private String screenshot;

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(640, 360);
        config.setForegroundFPS(120);
        config.setIdleFPS(120);
        config.setPreferencesConfig("build/r4-check/", com.badlogic.gdx.Files.FileType.Local);
        R4Smoke smoke = new R4Smoke();
        if (args.length > 0) smoke.screenshot = args[0];
        new Lwjgl3Application(smoke, config);
    }

    @Override
    public void create() {
        game.create();
        Input realInput = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, arguments) -> {
                if (method.getName().equals("isKeyJustPressed")) return (int) arguments[0] == pressed;
                if (method.getName().equals("isKeyPressed")) return (int) arguments[0] == held;
                return method.invoke(realInput, arguments);
            });
        start = System.nanoTime();
    }

    @Override
    public void render() {
        require(System.nanoTime() - start < 15_000_000_000L, "timed out at " + phase);
        if (phase == 0) {
            game.render();
            menu = pixels();
            pressed = Input.Keys.ENTER;
            phase++;
            return;
        }
        game.render();
        pressed = -1;
        Exploration scene = (Exploration) field(field(game, "exploration"), "exploration");
        switch (phase) {
            case 1:
                require(scene.room.id.equals("camp") && scene.x == 44 && !scene.questStarted(), "camp spawn");
                camp = pixels();
                require(!Arrays.equals(menu, camp) && colorCount(camp) > 20, "camp rendered");
                held = Input.Keys.D;
                phase++;
                break;
            case 2:
                if (scene.x < 129) break;
                held = Input.Keys.W;
                phase++;
                break;
            case 3:
                if (scene.nearbyBlacksmith() == null) break;
                require(!Arrays.equals(camp, pixels()), "moving actor rendered");
                held = -1;
                pressed = Input.Keys.E;
                phase++;
                break;
            case 4:
                require(scene.questStarted(), "E started quest");
                if (screenshot != null) {
                    Pixmap frame = Pixmap.createFromFrameBuffer(0, 0, 640, 360);
                    try {
                        PixmapIO.writePNG(new FileHandle(screenshot), frame, 6, true);
                    } finally {
                        frame.dispose();
                    }
                }
                scene.x = 574;
                scene.y = 242;
                pressed = Input.Keys.E;
                phase++;
                break;
            case 5:
                require(scene.room.id.equals("dungeon_entry") && scene.x == 36 && scene.y == 302, "entered dungeon");
                require(!Arrays.equals(camp, pixels()), "dungeon rendered");
                dungeon = pixels();
                scene.x = 352;
                scene.y = 295;
                held = Input.Keys.D;
                phase = 8;
                break;
            case 8:
                if (scene.x < 353) break;
                held = -1;
                pressed = Input.Keys.F;
                phase = 9;
                break;
            case 9:
                if (scene.combat.rats()[0].hp == 36) break;
                require(scene.combat.swinging() && !Arrays.equals(dungeon, pixels()), "keyboard hammer hit and rendered");
                phase = 10;
                break;
            case 10:
                if (scene.combat.swinging()) break;
                scene.x = 30;
                pressed = Input.Keys.E;
                phase = 6;
                break;
            case 6:
                require(scene.room.id.equals("camp") && scene.x == 574 && scene.y == 285, "returned to camp");
                scene.reset();
                scene.x = 574;
                scene.y = 242;
                pressed = Input.Keys.E;
                phase++;
                break;
            case 7:
                require(scene.room.id.equals("camp") && !scene.questStarted(), "quest gate stays locked after reset");
                checkMovement(scene);
                checkDodgeAction();
                System.out.println("PASS: LWJGL3 render, keyboard hammer, movement, stamina, collisions, quest gate and reset");
                Gdx.app.exit();
                break;
        }
    }

    private static void checkMovement(Exploration scene) {
        scene.x = 78;
        scene.y = 278;
        for (int i = 0; i < 120; i++) scene.step(1 / 120f, 0, -1, false);
        require(scene.y > 261 && scene.y < 262, "forge footbox");
        scene.x = 44;
        scene.y = 320;
        for (int i = 0; i < 120; i++) scene.step(1 / 120f, -1, 0, false);
        require(scene.x == 16, "walkable clamp");
        scene.step(1 / 120f, 1, 0, true);
        require(scene.dodge.active() && scene.x > 17, "dodge");
        near(scene.dodge.staminaFraction(), 0.8f, "real scene charges stamina once");
        scene.reset();
        for (int i = 0; i < 60; i++) scene.step(1 / 120f, 1, -1, false);
        float distance = (float) Math.hypot(scene.x - 44, scene.y - 314);
        require(Math.abs(distance - 55) < 0.01f, "diagonal input is normalized");
    }

    private static void checkDodgeAction() {
        DodgeAction action = new DodgeAction(100, 20, 0.45f, 20, 4 / 12f, 0.82f, 0.04f, 0.16f);
        require(action.tryStart(), "dodge starts");
        require(!action.tryStart(), "dodge cannot restart while active");
        near(action.staminaFraction(), 0.8f, "stamina cost");
        require(!action.invulnerable(), "startup is vulnerable");
        action.advance(0.041f);
        require(action.invulnerable(), "immunity starts at 40 ms");
        action.advance(0.158f);
        require(action.invulnerable(), "immunity still active just before 200 ms");
        action.advance(0.002f);
        require(!action.invulnerable(), "recovery is vulnerable");
        action.advance(0.249f);
        near(action.staminaFraction(), 0.8f, "regen delay");
        require(!action.tryStart(), "cooldown blocks next dodge after animation");
        action.advance(0.55f);
        near(action.staminaFraction(), 0.91f, "regen rate");
        require(action.tryStart(), "dodge available after cooldown");

        DodgeAction low = new DodgeAction(25, 20, 0.45f, 20, 4 / 12f, 0.82f, 0.04f, 0.16f);
        require(low.tryStart(), "enough stamina");
        low.advance(0.83f);
        require(!low.tryStart(), "cooldown elapsed but stamina insufficient");
        low.advance(5);
        near(low.staminaFraction(), 1, "stamina capped");
        low.reset();
        require(!low.active() && low.tryStart(), "new game resets dodge state");
    }

    private static void near(float actual, float expected, String message) {
        require(Math.abs(actual - expected) < 0.0001f, message + " got " + actual);
    }

    private static byte[] pixels() {
        return ScreenUtils.getFrameBufferPixels(0, 0, 640, 360, false);
    }

    private static int colorCount(byte[] data) {
        java.util.Set<Integer> colors = new java.util.HashSet<>();
        for (int i = 0; i < data.length; i += 128) {
            colors.add((data[i] & 255) << 16 | (data[i + 1] & 255) << 8 | (data[i + 2] & 255));
        }
        return colors.size();
    }

    private static Object field(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }
    @Override public void dispose() { game.dispose(); }
}
