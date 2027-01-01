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
import gearsmith.game.application.PlatformSession;
import gearsmith.game.scene.PlatformerBindings;
import gearsmith.game.scene.PlatformerBindings.Action;
import java.lang.reflect.Proxy;

public final class ReviewControls532 extends ApplicationAdapter {
    private final GearsmithGame game;
    private final String output;
    private final boolean gates;
    private int frame, key, click, button;
    private int crossings;
    private PlatformSession beforeCrossing;
    private float staminaBefore;
    private float[] skillsBefore;
    private int healthBefore, ammoBefore;
    private DungeonEncounter.Rat[] dungeonEnemies;

    private ReviewControls532(String output, boolean gates) {
        this.output = output;
        this.gates = gates;
        game = GearsmithGame.platformerPreview(!gates);
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        int width = args.length > 1 ? Integer.parseInt(args[1]) : 960;
        config.setWindowedMode(width, width * 9 / 16);
        config.useVsync(false);
        config.setForegroundFPS(0);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewControls532(args[0], args.length > 2 && "gates".equals(args[2])), config);
    }

    @Override public void create() {
        game.create();
        if (gates) {
            ((gearsmith.game.scene.PlatformerView) ReviewBench.get(game, "platformerRoom")).selectHero("hero.rogue");
        }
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
        if (gates) {
            replayGates();
            return;
        }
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

    private void replayGates() {
        require(frame++ < 1800, "Không đến được cổng bằng input");
        Object view = ReviewBench.get(game, "platformerRoom");
        PlatformSession session = (PlatformSession) ReviewBench.get(view, "session");
        if (beforeCrossing != null && beforeCrossing != session) {
            crossings++;
            boolean camp = crossings == 2;
            require((boolean) ReviewBench.get(view, "camp") == camp, "Đúng đích theo manifest");
            require(Math.abs(session.motion().x() - (camp ? 1674 : 125)) < 1
                && Math.abs(session.motion().y() - 610) < 1, "Đúng chân tại điểm đến");
            require(session.encounter() == beforeCrossing.encounter(), "Giữ phiên chiến đấu qua cổng");
            require(session.encounter().health() == healthBefore && session.encounter().ammunition() == ammoBefore,
                "Giữ HP và đạn qua cổng");
            require(Math.abs(session.dodge().stamina() - staminaBefore) < 0.5f, "Giữ thể lực qua cổng");
            float[] current = session.combat().skills().snapshot();
            for (int i = 0; i < current.length; i++) {
                require(Math.abs(current[i] - skillsBefore[i]) < 0.2f, "Giữ Ember và hồi chiêu qua cổng");
            }
            beforeCrossing = null;
            game.render();
            capture("gate-" + crossings);
            if (crossings == 3) {
                require(session.encounter().rats() == dungeonEnemies, "Khôi phục đúng nhóm địch");
                require(dungeonEnemies[0].hp == 0 && dungeonEnemies[1].hp == 19, "Giữ địch chết và bị thương");
                require(session.progression().experience() == 18
                    && java.util.Arrays.equals(session.progression().rewardedSources(), new String[] {dungeonEnemies[0].spawnId}),
                    "Giữ EXP và sổ thưởng");
                System.out.println("PASS Camp -> Dungeon -> Camp -> Dungeon qua F, tọa độ và fixture bảo toàn phiên");
                Gdx.app.exit();
            }
            return;
        }
        if (beforeCrossing == null) {
            float x = session.motion().x();
            if (frame == 1) key = Input.Keys.F;
            else if (crossings == 1 ? x > 88 : x < 1715) key = crossings == 1 ? Input.Keys.A : Input.Keys.D;
            else {
                if (crossings == 1) {
                    dungeonEnemies = session.encounter().rats();
                    dungeonEnemies[0].hp = 0;
                    dungeonEnemies[1].hp = 19;
                    session.progression().awardOnce(dungeonEnemies[0].spawnId, 18);
                    session.encounter().restorePools(session.encounter().health() - 10, 1);
                    session.dodge().restoreStamina(34, 0);
                    session.combat().skills().restore(new float[] {4, 2, 3});
                }
                beforeCrossing = session;
                healthBefore = session.encounter().health();
                ammoBefore = session.encounter().ammunition();
                staminaBefore = session.dodge().stamina();
                skillsBefore = session.combat().skills().snapshot();
                key = Input.Keys.F;
            }
        }
        game.render();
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
