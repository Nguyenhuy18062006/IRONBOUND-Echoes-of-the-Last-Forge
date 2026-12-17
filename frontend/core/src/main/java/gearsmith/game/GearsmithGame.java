package gearsmith.game;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.scene.ExplorationView;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private enum Screen { MENU, SETTINGS, CAMPAIGN, DEVELOPER_ROOM }

    private static final int WIDTH = 960, HEIGHT = 540;
    private static final Color INK = Color.valueOf("100e0de8");
    private static final Color COPPER = Color.valueOf("d7a562");
    private static final Color IVORY = Color.valueOf("f6e8ca");
    private static final Color DISABLED = Color.valueOf("98928a");
    private static final Color SELECTED = Color.valueOf("3d2917");
    private static final String[] MAIN_OPTIONS = {"New Game", "Continue", "Settings", "Exit"};
    private static final int OPTION_X = 72, OPTION_WIDTH = 314, ROW_HEIGHT = 42, ROW_STEP = 53, FIRST_ROW = 272;

    private final boolean developerMode;
    private final RunListener listener;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final Vector2 pointer = new Vector2();
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture backdrop, pixel;
    private ExplorationView exploration;
    private DeveloperRoom developerRoom;
    private Screen screen = Screen.MENU;
    private int selection;
    private boolean audioEnabled = true;

    public GearsmithGame() {
        this(false, null);
    }

    public GearsmithGame(boolean developerMode, RunListener listener) {
        this.developerMode = developerMode;
        this.listener = listener;
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont(Gdx.files.internal("exploration/vietnamese.fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        backdrop = new Texture(Gdx.files.internal("exploration/main-menu.png"));
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel = new Texture(dot);
        dot.dispose();
        Gdx.input.setCatchKey(Input.Keys.SPACE, true);
        Gdx.input.setCatchKey(Input.Keys.UP, true);
        Gdx.input.setCatchKey(Input.Keys.DOWN, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        if (exploration != null) exploration.resize(width, height);
        if (developerRoom != null) developerRoom.resize(width, height);
    }

    @Override
    public void render() {
        if (screen == Screen.MENU || screen == Screen.SETTINGS) updateMenu();
        if (screen == Screen.CAMPAIGN) {
            if (!Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.083f);
                ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
                exploration.render(batch, dt,
                    axis(Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT),
                    axis(Input.Keys.W, Input.Keys.UP, Input.Keys.S, Input.Keys.DOWN));
                return;
            }
            exploration.stop();
            openMenu();
        } else if (screen == Screen.DEVELOPER_ROOM) {
            if (!Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                developerRoom.render();
                return;
            }
            openMenu();
        }
        drawMenu();
    }

    private void openMenu() {
        screen = Screen.MENU;
        selection = 0;
    }

    private void updateMenu() {
        if (screen == Screen.MENU && developerMode && Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            if (developerRoom == null) {
                developerRoom = new DeveloperRoom(listener);
                developerRoom.create();
                developerRoom.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
            developerRoom.start();
            screen = Screen.DEVELOPER_ROOM;
            return;
        }
        boolean settings = screen == Screen.SETTINGS;
        if (settings && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            openMenu();
            return;
        }
        int count = settings ? 2 : MAIN_OPTIONS.length;
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selection = (selection + count - 1) % count;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selection = (selection + 1) % count;
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
            for (int index = 0; index < count; index++) {
                int y = FIRST_ROW - index * ROW_STEP;
                if (pointer.x >= OPTION_X && pointer.x <= OPTION_X + OPTION_WIDTH
                    && pointer.y >= y && pointer.y <= y + ROW_HEIGHT) {
                    selection = index;
                    activate();
                    return;
                }
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            activate();
        }
    }

    private void activate() {
        if (screen == Screen.SETTINGS) {
            if (selection == 0) {
                audioEnabled = !audioEnabled;
                if (exploration != null) exploration.setAudioEnabled(audioEnabled);
            } else {
                openMenu();
            }
        } else if (selection == 0) {
            if (exploration == null) {
                exploration = new ExplorationView(pixel);
                exploration.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
            exploration.setAudioEnabled(audioEnabled);
            exploration.begin();
            screen = Screen.CAMPAIGN;
        } else if (selection == 2) {
            screen = Screen.SETTINGS;
            selection = 0;
        } else if (selection == 3 && canExit()) {
            Gdx.app.exit();
        }
    }

    private boolean canExit() {
        return Gdx.app.getType() == Application.ApplicationType.Desktop;
    }

    private float axis(int negative, int alternateNegative, int positive, int alternatePositive) {
        boolean right = Gdx.input.isKeyPressed(positive) || Gdx.input.isKeyPressed(alternatePositive);
        boolean left = Gdx.input.isKeyPressed(negative) || Gdx.input.isKeyPressed(alternateNegative);
        return (right ? 1 : 0) - (left ? 1 : 0);
    }

    private void drawMenu() {
        boolean settings = screen == Screen.SETTINGS;
        viewport.apply();
        ScreenUtils.clear(0.04f, 0.035f, 0.03f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.draw(backdrop, 0, 0, WIDTH, HEIGHT);
        rect(48, 60, 366, 416, INK);
        rect(48, 474, 366, 2, COPPER);
        text("IRONBOUND", 72, 443, 2.9f, IVORY);
        text(settings ? "Settings" : "Echoes of the Last Forge", 74, 376, 1.24f, COPPER);

        if (settings) {
            option(0, audioEnabled ? "Master audio: On" : "Master audio: Off", true);
            option(1, "Back", true);
            text("Âm thanh áp dụng trong phiên chơi hiện tại.", 73, 140, 0.92f, IVORY);
        } else {
            for (int i = 0; i < MAIN_OPTIONS.length; i++) option(i, MAIN_OPTIONS[i], i != 1 && (i != 3 || canExit()));
            if (selection == 3 && !canExit()) text("Đóng tab để thoát trên Web.", 74, 91, 0.88f, DISABLED);
            else text("Continue chưa khả dụng trong bản này.", 74, 91, 0.88f, DISABLED);
            if (developerMode) text("DEVELOPER MODE   F2: COMBAT ROOM", 58, 38, 0.95f, COPPER);
        }
        batch.end();
    }

    private void option(int index, String name, boolean enabled) {
        int y = FIRST_ROW - index * ROW_STEP;
        if (selection == index) {
            rect(OPTION_X, y, OPTION_WIDTH, ROW_HEIGHT, SELECTED);
            rect(OPTION_X, y, 3, ROW_HEIGHT, COPPER);
        }
        text(name, OPTION_X + 14, y + 32, 1.15f, enabled ? IVORY : DISABLED);
    }

    private void text(String value, int x, int y, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(batch, value, x, y);
    }

    private void rect(int x, int y, int width, int height, Color color) {
        batch.setColor(color);
        batch.draw(pixel, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        if (exploration != null) exploration.dispose();
        if (developerRoom != null) developerRoom.dispose();
        backdrop.dispose();
        pixel.dispose();
        font.dispose();
        batch.dispose();
    }
}
