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
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.scene.ExplorationView;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.ui.R5MenuArt;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private enum Screen { MENU, SETTINGS, PAUSE, CONFIRM_EXIT, CAMPAIGN, DEVELOPER_ROOM }

    private static final int WIDTH = 960, HEIGHT = 540;
    private static final Color INK = Color.valueOf("100e0de8");
    private static final Color COPPER = Color.valueOf("d7a562");
    private static final Color IVORY = Color.valueOf("f6e8ca");
    private static final Color DISABLED = Color.valueOf("98928a");
    private static final Color SELECTED = Color.valueOf("3d2917");
    private static final String[] MAIN_OPTIONS = {"New Game", "Continue", "Settings", "Exit"};
    private static final String[] R5_OPTIONS = {"Chơi mới", "Tiếp tục", "Cài đặt", "Thoát"};
    private static final String[] PAUSE_OPTIONS = {"Chơi tiếp", "Cài đặt", "Về menu", "Thoát"};
    private static final String[] VOLUME_LABELS = {"Âm lượng tổng", "Nhạc", "Hiệu ứng", "Âm nền"};
    private static final GameSettings.Volume[] VOLUME_BUSES = GameSettings.Volume.values();
    private static final int OPTION_X = 72, OPTION_WIDTH = 314, ROW_HEIGHT = 42, ROW_STEP = 53, FIRST_ROW = 272;

    private final boolean developerMode;
    private final RunListener listener;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final Vector2 pointer = new Vector2();
    private final Rectangle dialogButton = new Rectangle();
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture backdrop, pixel;
    private R5Assets assets;
    private R5MenuArt menuArt;
    private GameSettings settings;
    private R5Audio audio;
    private ExplorationView exploration;
    private DeveloperRoom developerRoom;
    private Screen screen = Screen.MENU;
    private Screen dialogReturn = Screen.MENU;
    private int selection;
    private int hovered = -1, pressed = -1;
    private boolean audioEnabled = true;
    private String notice = "";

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
        if (developerMode) backdrop = new Texture(Gdx.files.internal("exploration/main-menu.png"));
        else {
            assets = new R5Assets();
            menuArt = new R5MenuArt(assets, WIDTH, HEIGHT);
            settings = new GameSettings();
            audio = new R5Audio(assets.manifest().require("audio"), settings);
        }
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel = new Texture(dot);
        dot.dispose();
        Gdx.input.setCatchKey(Input.Keys.SPACE, true);
        Gdx.input.setCatchKey(Input.Keys.UP, true);
        Gdx.input.setCatchKey(Input.Keys.DOWN, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
        if (settings != null) settings.restoreDisplay();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        if (exploration != null) exploration.resize(width, height);
        if (developerRoom != null) developerRoom.resize(width, height);
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.083f);
        boolean escapeCampaign = screen == Screen.CAMPAIGN && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);
        if (screen != Screen.CAMPAIGN && screen != Screen.DEVELOPER_ROOM) updateMenu();
        if (audio != null) audio.update(dt);
        if (screen == Screen.CAMPAIGN) {
            if (!escapeCampaign) {
                ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
                exploration.render(batch, dt,
                    axis(Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT),
                    axis(Input.Keys.W, Input.Keys.UP, Input.Keys.S, Input.Keys.DOWN));
                return;
            }
            if (developerMode) {
                exploration.stop();
                openMenu();
            } else show(Screen.PAUSE);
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
        show(Screen.MENU);
    }

    private void show(Screen next) {
        screen = next;
        selection = 0;
        pressed = -1;
        hovered = -1;
        notice = "";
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
        if (screen != Screen.MENU && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (screen == Screen.PAUSE) show(Screen.CAMPAIGN);
            else show(dialogReturn);
            return;
        }
        int count = optionCount();
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selection = (selection + count - 1) % count;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selection = (selection + 1) % count;
        }
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        hovered = -1;
        for (int index = 0; index < count; index++) {
            if (containsOption(index)) hovered = index;
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            pressed = hovered != -1 && enabledOption(hovered) ? hovered : -1;
        } else if (!Gdx.input.isButtonPressed(Input.Buttons.LEFT) && pressed != -1) {
            int released = pressed;
            pressed = -1;
            if (hovered == released && enabledOption(released)) {
                selection = released;
                int direction = menuArt != null && screen == Screen.SETTINGS && pointer.x < 718 ? -1 : 1;
                activate(direction);
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) && enabledOption(selection)) {
            pressed = -1;
            activate(1);
        } else if (menuArt != null && screen == Screen.SETTINGS && selection < 7 && enabledOption(selection)) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) activate(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) activate(1);
        }
    }

    private int optionCount() {
        if (screen == Screen.SETTINGS) return developerMode ? 2 : 8;
        if (screen == Screen.CONFIRM_EXIT) return 2;
        return MAIN_OPTIONS.length;
    }

    private boolean containsOption(int index) {
        if (menuArt != null) {
            Rectangle button = screen == Screen.MENU ? menuArt.button(index) : menuArt.dialogButton(index, dialogButton);
            return button.contains(pointer);
        }
        int y = FIRST_ROW - index * ROW_STEP;
        return pointer.x >= OPTION_X && pointer.x <= OPTION_X + OPTION_WIDTH && pointer.y >= y && pointer.y <= y + ROW_HEIGHT;
    }

    private boolean enabledOption(int index) {
        if (screen == Screen.SETTINGS) return developerMode || canExit() || (index != 4 && index != 5);
        if (screen == Screen.MENU) return index != 1 && (index != 3 || canExit());
        return screen != Screen.PAUSE || index != 3 || canExit();
    }

    private void activate(int direction) {
        if (audio != null) {
            audio.play("ui.select");
            if (screen != Screen.MENU || selection != 0) {
                activateR5Option(direction);
                return;
            }
        }
        if (screen == Screen.SETTINGS) {
            if (selection == 0) {
                audioEnabled = !audioEnabled;
                if (exploration != null) exploration.setAudioEnabled(audioEnabled);
            } else {
                openMenu();
            }
        } else if (selection == 0) {
            if (exploration == null) {
                exploration = new ExplorationView(pixel, assets, audio);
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

    private void activateR5Option(int direction) {
        if (screen == Screen.SETTINGS) {
            if (selection < VOLUME_BUSES.length) settings.adjust(VOLUME_BUSES[selection], direction);
            else if (selection == 4) showDisplayResult(settings.changeResolution(direction));
            else if (selection == 5) showDisplayResult(settings.toggleFullscreen());
            else if (selection == 6) settings.toggleSubtitles();
            else show(dialogReturn);
        } else if (screen == Screen.PAUSE && selection == 0) {
            show(Screen.CAMPAIGN);
        } else if (screen == Screen.PAUSE && selection == 2) {
            exploration.stop();
            openMenu();
        } else if (screen == Screen.CONFIRM_EXIT) {
            if (selection == 0) show(dialogReturn);
            else Gdx.app.exit();
        } else {
            dialogReturn = screen;
            show(selection == (screen == Screen.PAUSE ? 1 : 2) ? Screen.SETTINGS : Screen.CONFIRM_EXIT);
        }
    }

    private void showDisplayResult(boolean changed) {
        notice = changed ? "" : "Màn hình không hỗ trợ chế độ này.";
        if (!changed) audio.play("ui.error");
    }

    private String settingsLabel(int index) {
        if (index < VOLUME_BUSES.length) return VOLUME_LABELS[index] + "  <  " + settings.percent(VOLUME_BUSES[index]) + "%  >";
        switch (index) {
            case 4: return "Độ phân giải  <  " + settings.resolution() + "  >";
            case 5: return settings.fullscreen() ? "Chế độ: Toàn màn hình" : "Chế độ: Cửa sổ";
            case 6: return settings.subtitles() ? "Phụ đề: Bật" : "Phụ đề: Tắt";
            default: return "Quay lại";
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
        if (menuArt != null) {
            menuArt.backdrop(batch);
            if (screen == Screen.MENU) {
                for (int i = 0; i < R5_OPTIONS.length; i++) {
                    menuArt.button(batch, font, i, R5_OPTIONS[i], enabledOption(i), selection == i, hovered == i, pressed == i);
                }
            } else drawDialog(settings);
            menuArt.frame(batch);
            batch.end();
            return;
        }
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

    private void drawDialog(boolean settings) {
        String title = settings ? "Cài đặt" : screen == Screen.PAUSE ? "Tạm dừng" : "Thoát game?";
        menuArt.dialog(batch, font, title, notice);
        for (int i = 0; i < optionCount(); i++) {
            String label = settings ? settingsLabel(i) : screen == Screen.PAUSE ? PAUSE_OPTIONS[i] : i == 0 ? "Quay lại" : "Thoát";
            menuArt.button(batch, font, menuArt.dialogButton(i, dialogButton), label, enabledOption(i),
                selection == i, hovered == i, pressed == i);
        }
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
        if (backdrop != null) backdrop.dispose();
        if (audio != null) audio.dispose();
        if (assets != null) assets.dispose();
        pixel.dispose();
        font.dispose();
        batch.dispose();
    }
}
