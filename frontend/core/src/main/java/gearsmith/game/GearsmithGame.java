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
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.save.PreferenceSaveStore;
import gearsmith.game.save.SaveStore;
import gearsmith.game.scene.ExplorationView;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.ui.CinematicView;
import gearsmith.game.ui.R5ClassSelection;
import gearsmith.game.ui.R5MenuArt;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private enum Screen { MENU, SETTINGS, PAUSE, CONFIRM_EXIT, CONFIRM_NEW, DEATH, INTRO, CLASS_SELECTION, AWAKENING, MEMORY,
        CAMPAIGN, DEVELOPER_ROOM }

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
    private final SaveStore platformSaveStore;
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
    private CinematicView cinematic;
    private R5ClassSelection classes;
    private ExplorationView exploration;
    private DeveloperRoom developerRoom;
    private Screen screen = Screen.MENU;
    private Screen dialogReturn = Screen.MENU;
    private int selection;
    private int hovered = -1, pressed = -1;
    private boolean audioEnabled = true;
    private String notice = "";
    private String saveNotice = "";
    private String introFlag;
    private SaveStore saves;
    private CampaignSave saved;
    private boolean hasSaveFile;

    public GearsmithGame() {
        this(false, null);
    }

    public GearsmithGame(boolean developerMode, RunListener listener) {
        this(developerMode, listener, null);
    }

    public GearsmithGame(boolean developerMode, RunListener listener, SaveStore saveStore) {
        this.developerMode = developerMode;
        this.listener = listener;
        this.platformSaveStore = saveStore;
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
            saves = platformSaveStore == null ? new PreferenceSaveStore() : platformSaveStore;
            readSave();
        }
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel = new Texture(dot);
        dot.dispose();
        if (assets != null) cinematic = new CinematicView(assets, pixel, menuArt, settings, WIDTH, HEIGHT);
        Gdx.input.setCatchKey(Input.Keys.SPACE, true);
        Gdx.input.setCatchKey(Input.Keys.UP, true);
        Gdx.input.setCatchKey(Input.Keys.DOWN, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
        Gdx.input.setCatchKey(Input.Keys.TAB, true);
        Gdx.input.setCatchKey(Input.Keys.LEFT, true);
        Gdx.input.setCatchKey(Input.Keys.RIGHT, true);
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
        boolean escapeCampaign = screen == Screen.CAMPAIGN && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
            && (developerMode || !exploration.dead());
        if (audio != null) audio.update(dt);
        if (screen == Screen.INTRO || screen == Screen.CLASS_SELECTION || screen == Screen.AWAKENING || screen == Screen.MEMORY) {
            renderOpening(dt);
            return;
        }
        if (screen != Screen.CAMPAIGN && screen != Screen.DEVELOPER_ROOM) {
            updateMenu();
            if (screen == Screen.INTRO) {
                renderOpening(0);
                return;
            }
        }
        if (screen == Screen.CAMPAIGN) {
            if (!escapeCampaign) {
                ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
                exploration.render(batch, dt,
                    axis(Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT),
                    axis(Input.Keys.W, Input.Keys.UP, Input.Keys.S, Input.Keys.DOWN));
                if (saves != null) {
                    if (exploration.takeSaveDirty()) saveCampaign();
                    if (exploration.showDeathMenu()) show(Screen.DEATH);
                    else if (exploration.needsJailerMemory()) {
                        cinematic.start("memory_1");
                        show(Screen.MEMORY);
                    }
                }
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
        if (screen != Screen.MENU && screen != Screen.DEATH && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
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
        if (screen == Screen.CONFIRM_EXIT || screen == Screen.CONFIRM_NEW) return 2;
        if (screen == Screen.DEATH) return 3;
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
        if (screen == Screen.MENU) return (index != 1 || saved != null) && (index != 3 || canExit());
        return screen != Screen.PAUSE || index != 3 || canExit();
    }

    private void activate(int direction) {
        if (audio != null) {
            audio.play("ui.select");
            if (screen == Screen.MENU && selection == 0) {
                if (hasSaveFile) {
                    dialogReturn = Screen.MENU;
                    show(Screen.CONFIRM_NEW);
                } else startIntro();
            } else activateR5Option(direction);
            return;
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
                exploration = new ExplorationView(pixel, null, null, null);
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

    private void startIntro() {
        cinematic.start("intro_fall");
        audio.scene("camp", false);
        show(Screen.INTRO);
    }

    private void renderOpening(float dt) {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        if (screen == Screen.CLASS_SELECTION) {
            boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || (click && classes.overBack(pointer))) {
                openMenu();
                drawMenu();
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) classes.move(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) classes.move(1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && classes.overConfirm(pointer))) {
                cinematic.start("awakening");
                show(Screen.AWAKENING);
            } else if (click) classes.selectAt(pointer);
        } else {
            String flag = cinematic.update(dt, pointer);
            if (flag != null && screen == Screen.INTRO) {
                introFlag = flag;
                classes = new R5ClassSelection(assets, menuArt, WIDTH, HEIGHT);
                show(Screen.CLASS_SELECTION);
            } else if (flag != null && screen == Screen.MEMORY) {
                exploration.remember(flag);
                saveCampaign();
                show(Screen.CAMPAIGN);
                return;
            } else if (flag != null) {
                beginCampaign(classes.selected(), flag);
                return;
            }
        }
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.022f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (screen == Screen.CLASS_SELECTION) classes.draw(batch, font, pointer);
        else cinematic.draw(batch, font, pointer);
        batch.end();
    }

    private void beginCampaign(JsonValue hero, String awakeningFlag) {
        createExploration(hero);
        exploration.begin();
        exploration.rememberOpening(introFlag, awakeningFlag);
        classes = null;
        saveCampaign();
        show(Screen.CAMPAIGN);
    }

    private void continueCampaign() {
        createExploration(hero(saved.hero));
        exploration.restore(saved);
        show(exploration.dead() ? Screen.DEATH : Screen.CAMPAIGN);
    }

    private void createExploration(JsonValue hero) {
        if (exploration != null) exploration.dispose();
        exploration = new ExplorationView(pixel, assets, audio, hero);
        exploration.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private JsonValue hero(String id) {
        for (JsonValue hero : assets.manifest().require("heroes")) {
            if (id.equals(hero.getString("id"))) return hero;
        }
        throw new IllegalArgumentException("Lớp nhân vật trong bản lưu không hợp lệ");
    }

    private void readSave() {
        try {
            String data = saves.read();
            hasSaveFile = data != null;
            if (data == null) return;
            CampaignSave candidate = CampaignSave.parse(data);
            hero(candidate.hero);
            assets.manifest().require("scenes").require(candidate.checkpoint);
            saved = candidate;
        } catch (RuntimeException error) {
            hasSaveFile = true;
            saveNotice = "Không đọc được bản lưu.";
            Gdx.app.error("CampaignSave", saveNotice, error);
        }
    }

    private boolean saveCampaign() {
        CampaignSave current = exploration.snapshot();
        try {
            saves.write(current.toJson());
            saved = current;
            hasSaveFile = true;
            saveNotice = "";
            return true;
        } catch (RuntimeException error) {
            saveNotice = "Không thể ghi bản lưu.";
            Gdx.app.error("CampaignSave", saveNotice, error);
            return false;
        }
    }

    private void activateR5Option(int direction) {
        if (screen == Screen.MENU && selection == 1) {
            continueCampaign();
        } else if (screen == Screen.SETTINGS) {
            if (selection < VOLUME_BUSES.length) settings.adjust(VOLUME_BUSES[selection], direction);
            else if (selection == 4) showDisplayResult(settings.changeResolution(direction));
            else if (selection == 5) showDisplayResult(settings.toggleFullscreen());
            else if (selection == 6) settings.toggleSubtitles();
            else show(dialogReturn);
        } else if (screen == Screen.PAUSE && selection == 0) {
            show(Screen.CAMPAIGN);
        } else if (screen == Screen.PAUSE && selection == 2) {
            if (saveCampaign()) {
                exploration.stop();
                openMenu();
            }
        } else if (screen == Screen.CONFIRM_EXIT) {
            if (selection == 0) show(dialogReturn);
            else if (dialogReturn != Screen.PAUSE || saveCampaign()) Gdx.app.exit();
        } else if (screen == Screen.CONFIRM_NEW) {
            if (selection == 0) openMenu();
            else startIntro();
        } else if (screen == Screen.DEATH) {
            if (selection == 2) {
                if (saveCampaign()) {
                    if (canExit()) Gdx.app.exit();
                    else {
                        exploration.stop();
                        openMenu();
                    }
                }
            } else {
                exploration.respawn(selection == 1);
                saveCampaign();
                show(Screen.CAMPAIGN);
            }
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
                if (!saveNotice.isEmpty()) text(saveNotice, 132, 134, 0.9f, IVORY);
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
        String title;
        if (settings) title = "Cài đặt";
        else if (screen == Screen.PAUSE) title = "Tạm dừng";
        else if (screen == Screen.CONFIRM_NEW) title = "Ghi đè tiến trình?";
        else if (screen == Screen.DEATH) title = assets.manifest().require("campaign").require("death").require("deathUi").getString("titleVi");
        else title = "Thoát game?";
        String status = !saveNotice.isEmpty() ? saveNotice : screen == Screen.DEATH ? exploration.deathSummary() : notice;
        menuArt.dialog(batch, font, title, status);
        for (int i = 0; i < optionCount(); i++) {
            String label;
            if (settings) label = settingsLabel(i);
            else if (screen == Screen.PAUSE) label = PAUSE_OPTIONS[i];
            else if (screen == Screen.DEATH) label = i == 0 ? "Hồi sinh tại checkpoint" : i == 1 ? "Về Trại Tro Tàn"
                : canExit() ? "Lưu và thoát" : "Lưu và về menu";
            else label = i == 0 ? "Quay lại" : screen == Screen.CONFIRM_NEW ? "Chơi mới" : "Thoát";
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
