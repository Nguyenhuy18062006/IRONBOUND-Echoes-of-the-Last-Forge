import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.scene.PlatformerBindings;
import gearsmith.game.scene.PlatformerBindings.Action;
import java.lang.reflect.Proxy;

public final class ReviewControls532 extends ApplicationAdapter {
    private final GearsmithGame game = GearsmithGame.platformerPreview(true);
    private final String output;
    private int frame, key, click, button;

    private ReviewControls532(String output) { this.output = output; }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        int width = args.length > 1 ? Integer.parseInt(args[1]) : 960;
        config.setWindowedMode(width, width * 9 / 16);
        config.useVsync(false);
        config.setForegroundFPS(0);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewControls532(args[0]), config);
    }

    @Override public void create() {
        game.create();
        Input input = Gdx.input;
        Graphics graphics = Gdx.graphics;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class}, (p, m, args) -> {
            String name = m.getName();
            if (name.equals("isKeyJustPressed") || name.equals("isKeyPressed")) return (int) args[0] == key;
            if (name.equals("isButtonJustPressed")) return (int) args[0] == click;
            if (name.equals("isButtonPressed")) return (int) args[0] == button;
            return m.invoke(input, args);
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
            (p, m, args) -> m.getName().equals("getDeltaTime") ? 1f / 60 : m.invoke(graphics, args));
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        key = click = button = -1;
        if (frame == 2) key = Input.Keys.F8;
        if (frame == 4 || frame == 6 || frame == 204 || frame == 208 || frame == 209) key = Input.Keys.DOWN;
        if (frame == 8 || frame == 205 || frame == 210 || frame == 211 || frame == 217 || frame == 218) key = Input.Keys.ENTER;
        if (frame == 20 || frame == 70 || frame == 202) click = Input.Buttons.LEFT;
        if (frame >= 20 && frame < 23 || frame >= 70 && frame < 119 || frame == 202) button = Input.Buttons.LEFT;
        if (frame == 181) click = Input.Buttons.RIGHT;
        if (frame >= 181 && frame < 194) button = Input.Buttons.RIGHT;
        if (frame == 200 || frame == 215) key = Input.Keys.ESCAPE;
        if (frame == 212) key = Input.Keys.D;
        if (frame == 214 || frame == 219) key = Input.Keys.G;
        if (frame == 221) key = Input.Keys.F10;
        game.render();
        Object view = ReviewBench.get(game, "platformerRoom");
        DungeonEncounter combat = (DungeonEncounter) ReviewBench.get(view, "encounter");
        PlatformerBindings controls = (PlatformerBindings) ReviewBench.get(game, "controls");
        if (frame == 3) capture("developer");
        if (frame == 16) require(!(boolean) ReviewBench.get(view, "camp"), "Menu F8 vào đúng Hầm");
        if (frame == 22 || frame == 77) require(!combat.swinging(), "Giữ chuột không đánh thường");
        if (frame == 23) require(combat.swinging() && !combat.heavySwing(), "Tap nhả ngay một đòn thường");
        if (frame == 100) require(combat.charging() && !combat.swinging(), "Giữ vào thế tích lực");
        if (frame == 119) require(combat.heavySwing(), "Nhả giữ tạo đúng đòn tích lực");
        if (frame == 182) require(combat.guarding(), "Chuột phải đỡ");
        if (frame == 203) {
            require("PAUSE".equals(ReviewBench.get(game, "screen").toString()) && !combat.swinging(), "Pause cô lập input");
            capture("pause");
        }
        if (frame == 206) capture("settings");
        if (frame == 212) require(controls.label(Action.LEFT).equals("A"), "Chặn trùng phím D");
        if (frame == 214) require(controls.label(Action.LEFT).equals("G"), "Draft nhận phím G");
        if (frame == 216) require(controls.label(Action.LEFT).equals("A"), "Hủy trả phím về A");
        if (frame == 222) {
            require(new PlatformerBindings().label(Action.LEFT).equals("G"), "Áp dụng và đọc lại phím đã lưu");
            capture("settings-return");
            System.out.println("PASS mouse tap/hold/guard, collision key, cancel, persistent apply, pause and Developer Mode");
            Gdx.app.exit();
        }
        frame++;
    }

    private void capture(String name) {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.local(output + "/" + name + ".png"), pixels, -1, true); }
        finally { pixels.dispose(); }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void dispose() { game.dispose(); }
}
