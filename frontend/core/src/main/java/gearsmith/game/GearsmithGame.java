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
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.save.PreferenceSaveStore;
import gearsmith.game.save.SaveStore;
import gearsmith.game.scene.ExplorationView;
import gearsmith.game.scene.PlatformerView;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.ui.CinematicView;
import gearsmith.game.ui.R5ClassSelection;
import gearsmith.game.ui.R5InventoryView;
import gearsmith.game.ui.R5JournalView;
import gearsmith.game.ui.R5ForgeView;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.ui.R5MenuArt;
import java.util.ArrayList;
import java.util.List;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private enum Screen { MENU, SETTINGS, PAUSE, CONFIRM_EXIT, CONFIRM_NEW, DEATH, INTRO, CLASS_SELECTION, AWAKENING, MEMORY,
        ROUTES, BOUNTIES, BOUNTY_VARIANTS, BOUNTY_RESULT, INVENTORY, FORGE, COMPANION, COMPANION_RESULT,
        ENDINGS, EPILOGUE, CREDITS, JOURNAL, CAMPAIGN, DEVELOPER_ROOM, PLATFORMER_ROOM }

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
    private R5InventoryView inventory;
    private R5JournalView journal;
    private R5ForgeView forge;
    private ExplorationView exploration;
    private DeveloperRoom developerRoom;
    private PlatformerView platformerRoom;
    private Screen screen = Screen.MENU;
    private Screen dialogReturn = Screen.MENU;
    private int selection;
    private int hovered = -1, pressed = -1;
    private boolean audioEnabled = true;
    private String notice = "";
    private String saveNotice = "";
    private String introFlag;
    private final List<JsonValue> choices = new ArrayList<>();
    private JsonValue ending;
    private final List<JsonValue> epilogueQuests = new ArrayList<>();
    private int epiloguePage;
    private JsonValue bounty;
    private JsonValue companion;
    private String companionOrigin;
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
        Gdx.input.setCatchKey(Input.Keys.F1, true);
        Gdx.input.setCatchKey(Input.Keys.LEFT, true);
        Gdx.input.setCatchKey(Input.Keys.RIGHT, true);
        if (settings != null) settings.restoreDisplay();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        if (exploration != null) exploration.resize(width, height);
        if (developerRoom != null) developerRoom.resize(width, height);
        if (platformerRoom != null) platformerRoom.resize(width, height);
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
        if (screen == Screen.EPILOGUE) {
            drawEpilogue();
            return;
        }
        boolean journalKey = Gdx.input.isKeyJustPressed(Input.Keys.J);
        boolean mapKey = Gdx.input.isKeyJustPressed(Input.Keys.M);
        if (screen == Screen.CAMPAIGN && !developerMode && !exploration.dead() && (journalKey || mapKey)) {
            if (journal == null) journal = new R5JournalView(assets, menuArt, pixel);
            journal.open(exploration.currentScene(), mapKey);
            show(Screen.JOURNAL);
            drawJournal();
            return;
        }
        if (screen == Screen.JOURNAL) {
            updateJournal(journalKey, mapKey);
            if (screen == Screen.JOURNAL) drawJournal();
            return;
        }
        if (screen == Screen.CAMPAIGN && !developerMode && !exploration.dead() && Gdx.input.isKeyJustPressed(Input.Keys.I)) {
            openInventory(R5InventoryView.Mode.BAG);
            drawInventory();
            return;
        }
        if (screen == Screen.INVENTORY) {
            updateInventory();
            if (screen == Screen.INVENTORY) drawInventory();
            return;
        }
        if (screen == Screen.FORGE) {
            updateForge();
            if (screen == Screen.FORGE) drawForge();
            return;
        }
        if (screen != Screen.CAMPAIGN && screen != Screen.DEVELOPER_ROOM && screen != Screen.PLATFORMER_ROOM) {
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
                    else {
                        String bountyResult = exploration.takeBountyResult();
                        String pending = exploration.pendingCinematic();
                        if (bountyResult != null) {
                            show(Screen.BOUNTY_RESULT);
                            notice = bountyResult;
                        } else if (pending != null) {
                            cinematic.start(pending);
                            show(Screen.MEMORY);
                        } else handleSceneRequest(exploration.takeRequest());
                    }
                }
                return;
            }
            if (developerMode) {
                exploration.stop();
                openMenu();
            } else show(Screen.PAUSE);
        } else if (screen == Screen.PLATFORMER_ROOM) {
            if (platformerRoom.controlsOpen() || !Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                ScreenUtils.clear(0.04f, 0.03f, 0.03f, 1);
                platformerRoom.render(batch, dt);
                return;
            }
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
        if (screen == Screen.MENU && developerMode && Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            if (platformerRoom == null) {
                platformerRoom = new PlatformerView(font, pixel);
                platformerRoom.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            } else platformerRoom.reset();
            screen = Screen.PLATFORMER_ROOM;
            return;
        }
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
            if (screen == Screen.PAUSE || screen == Screen.ROUTES || screen == Screen.ENDINGS || screen == Screen.BOUNTIES
                || screen == Screen.BOUNTY_RESULT || screen == Screen.COMPANION || screen == Screen.COMPANION_RESULT) show(Screen.CAMPAIGN);
            else if (screen == Screen.BOUNTY_VARIANTS) openBountyBoard();
            else if (screen == Screen.CREDITS) finishCredits();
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
        if (screen == Screen.ROUTES || screen == Screen.ENDINGS || screen == Screen.BOUNTIES || screen == Screen.BOUNTY_VARIANTS) {
            return choices.size() + 1;
        }
        if (screen == Screen.COMPANION) return companion.require("choices").size + 2;
        if (screen == Screen.CREDITS || screen == Screen.BOUNTY_RESULT || screen == Screen.COMPANION_RESULT) return 1;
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
        if (screen == Screen.ROUTES) return index == choices.size() || exploration.canTravel(choices.get(index));
        return screen != Screen.PAUSE || index != 3 || canExit();
    }

    private void handleSceneRequest(String request) {
        if (request == null) return;
        JsonValue ready = exploration.readyCompanion(request);
        if (ready != null) {
            companion = ready;
            companionOrigin = request;
            show(Screen.COMPANION);
            notice = ready.getString("storyVi");
            return;
        }
        openInteraction(request);
    }

    private void openInteraction(String request) {
        JsonValue campaign = assets.manifest().require("campaign");
        choices.clear();
        if ("talk_guard".equals(request) || "talk_archivist".equals(request)) {
            for (JsonValue route : campaign.require("chapterEntrances")) {
                if (request.equals(route.getString("interaction")) && exploration.hasFlag(route.getString("requires"))) choices.add(route);
            }
            show(Screen.ROUTES);
            if (choices.isEmpty()) notice = "Chưa mở tuyến đường mới.";
        } else if ("choose_ember_fate".equals(request)) {
            for (JsonValue choice : campaign.require("ending").require("choices")) {
                if (exploration.hasFlag(choice.getString("setsFlag"))) {
                    finishCredits();
                    return;
                }
                if (exploration.hasFlags(choice.require("requires").asStringArray())) choices.add(choice);
            }
            show(Screen.ENDINGS);
        } else if ("open_quest_log".equals(request)) openBountyBoard();
        else if ("open_shop".equals(request) || "talk_merchant".equals(request)) openInventory(R5InventoryView.Mode.SHOP);
        else if ("open_storage".equals(request)) openInventory(R5InventoryView.Mode.STORAGE);
        else if ("rest".equals(request)) {
            exploration.rest();
            saveCampaign();
        }
        else if ("open_forge".equals(request)) {
            if (forge == null) forge = new R5ForgeView(assets, menuArt);
            forge.open(exploration);
            if (exploration.previewTutorialForge()) saveCampaign();
            show(Screen.FORGE);
        }
    }

    private void openInventory(R5InventoryView.Mode mode) {
        if (inventory == null) inventory = new R5InventoryView(assets, menuArt);
        inventory.open(exploration, mode);
        show(Screen.INVENTORY);
    }

    private void updateInventory() {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.I)
            || (click && inventory.overBack(pointer))) {
            show(Screen.CAMPAIGN);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || (click && inventory.overTab(pointer))) inventory.tab(exploration);
        else if (Gdx.input.isKeyJustPressed(Input.Keys.T) || (click && inventory.overRepair(pointer))) {
            CampaignSave before = exploration.snapshot();
            if (inventory.repairSelected(exploration)) {
                if (!saveCampaign()) exploration.restoreEconomy(before);
                else notice = "Đã sửa bằng bộ sửa chữa.";
                inventory.refresh(exploration);
            }
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && inventory.overAction(pointer))) {
            CampaignSave before = exploration.snapshot();
            if (!inventory.activate(exploration)) notice = "Chưa thể thực hiện thao tác này.";
            else if (inventory.staysOpenAfterAction()) {
                if (!saveCampaign()) exploration.restoreEconomy(before);
                else if (inventory.mode() == R5InventoryView.Mode.SHOP) notice = "Đã giao dịch.";
                else if (inventory.mode() == R5InventoryView.Mode.STORAGE) notice = "Đã chuyển vật phẩm.";
                else notice = "Đã cập nhật trang bị.";
                inventory.refresh(exploration);
            } else show(Screen.CAMPAIGN);
        } else if (click) inventory.select(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) inventory.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) inventory.move(1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) inventory.move(-5);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) inventory.move(5);
        if (inventory.mode() == R5InventoryView.Mode.BAG && exploration.inspectTutorialWeapon(inventory.selectedItem())) saveCampaign();
    }

    private void drawInventory() {
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.02f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        inventory.draw(batch, font, exploration, pointer, saveNotice.isEmpty() ? notice : saveNotice);
        batch.end();
    }

    private void updateJournal(boolean journalKey, boolean mapKey) {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || (click && journal.overBack(pointer))) {
            show(Screen.CAMPAIGN);
            return;
        }
        if (journalKey || mapKey) journal.showMap(mapKey);
        else if (click) journal.select(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.UP)) journal.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) journal.move(1);
    }

    private void drawJournal() {
        viewport.apply();
        ScreenUtils.clear(0.055f, 0.038f, 0.028f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        journal.draw(batch, font, exploration, pointer);
        batch.end();
    }

    private void updateForge() {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || (click && forge.overBack(pointer))) {
            if (!forge.cancel()) show(Screen.CAMPAIGN);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || (click && forge.overTab(pointer))) {
            forge.nextTab(exploration);
            notice = "";
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && forge.overAction(pointer))) {
            ForgeService.Offer offer = forge.confirm();
            if (offer != null) {
                CampaignSave before = exploration.snapshot();
                int result = exploration.executeForge(offer);
                if (!saveCampaign()) exploration.restoreEconomy(before);
                else {
                    notice = result == 1 ? "Thành công" : result == 0 ? "Thất bại · Trang bị còn nguyên" : "Thất bại · Trang bị đã bị phá hủy";
                    audio.play(result == 1 ? "forge.success" : "forge.fail_safe");
                }
                forge.refresh(exploration);
            }
        } else if (click) forge.select(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) forge.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) forge.move(1);
    }

    private void drawForge() {
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.02f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        forge.draw(batch, font, exploration, pointer, saveNotice.isEmpty() ? notice : saveNotice);
        batch.end();
    }

    private void openBountyBoard() {
        choices.clear();
        JsonValue board = assets.manifest().require("campaign").require("bounties");
        for (JsonValue contract : board.require("bounties")) {
            if (exploration.hasFlag(contract.getString("unlockStoryFlag"))) choices.add(contract);
        }
        show(Screen.BOUNTIES);
        if (choices.isEmpty()) notice = "Chưa có hợp đồng phù hợp với tiến trình.";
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
        JsonValue endingContract = assets.manifest().require("campaign").require("ending");
        if (!exploration.dead() && saved.checkpoint.equals(endingContract.getString("scene"))) {
            for (JsonValue choice : endingContract.require("choices")) {
                if (exploration.hasFlag(choice.getString("setsFlag"))) {
                    startEpilogue(choice);
                    return;
                }
            }
        }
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
            JsonValue savedHero = hero(candidate.hero);
            assets.manifest().require("scenes").require(candidate.checkpoint);
            JsonValue campaign = assets.manifest().require("campaign");
            if (!candidate.gear.isEmpty()) {
                GearLedger ledger = new GearLedger(campaign.require("startingEquipped"), savedHero.require("weapon").getString("id"));
                ledger.restore(candidate.gear);
                ledger.validate(campaign, candidate.items, candidate.hero, savedHero.require("weapon").getString("weaponSchool"),
                    java.util.Arrays.asList(candidate.flags)::contains);
            } else {
                for (String item : candidate.items.keySet()) campaign.require("items").require(item);
            }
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
        } else if (screen == Screen.ROUTES) {
            if (selection == choices.size()) show(Screen.CAMPAIGN);
            else if (exploration.travel(choices.get(selection))) {
                saveCampaign();
                show(Screen.CAMPAIGN);
            }
        } else if (screen == Screen.ENDINGS) {
            if (selection == choices.size()) show(Screen.CAMPAIGN);
            else {
                JsonValue choice = choices.get(selection);
                exploration.remember(choice.getString("setsFlag"));
                saveCampaign();
                startEpilogue(choice);
            }
        } else if (screen == Screen.BOUNTIES) {
            if (selection == choices.size()) show(Screen.CAMPAIGN);
            else {
                bounty = choices.get(selection);
                choices.clear();
                for (JsonValue variant : bounty.require("variants")) choices.add(variant);
                show(Screen.BOUNTY_VARIANTS);
            }
        } else if (screen == Screen.BOUNTY_VARIANTS) {
            if (selection == choices.size()) openBountyBoard();
            else if (exploration.startBounty(bounty, choices.get(selection))) show(Screen.CAMPAIGN);
        } else if (screen == Screen.BOUNTY_RESULT) {
            show(Screen.CAMPAIGN);
        } else if (screen == Screen.COMPANION) {
            JsonValue responses = companion.require("choices");
            if (selection == responses.size + 1) show(Screen.CAMPAIGN);
            else if (selection == responses.size) openInteraction(companionOrigin);
            else {
                JsonValue choice = responses.get(selection);
                if (exploration.completeCompanion(companion, choice)) {
                    saveCampaign();
                    show(Screen.COMPANION_RESULT);
                    notice = choice.getString("responseVi");
                }
            }
        } else if (screen == Screen.COMPANION_RESULT) {
            show(Screen.CAMPAIGN);
        } else if (screen == Screen.CREDITS) {
            finishCredits();
        } else {
            dialogReturn = screen;
            show(selection == (screen == Screen.PAUSE ? 1 : 2) ? Screen.SETTINGS : Screen.CONFIRM_EXIT);
        }
    }

    private void finishCredits() {
        exploration.returnToCamp();
        saveCampaign();
        show(Screen.CAMPAIGN);
    }

    private void startEpilogue(JsonValue choice) {
        ending = choice;
        epilogueQuests.clear();
        for (JsonValue quest : assets.manifest().require("campaign").require("companionQuests")) {
            if (exploration.companionComplete(quest)) epilogueQuests.add(quest);
        }
        epiloguePage = 0;
        show(Screen.EPILOGUE);
    }

    private void drawEpilogue() {
        Rectangle next = dialogButton.set(WIDTH - 205, 21, 179, 32);
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || (next.contains(pointer) && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))) {
            if (epiloguePage == epilogueQuests.size()) show(Screen.CREDITS);
            else epiloguePage++;
            return;
        }
        Texture art = assets.picture("stills", ending.getString("cutscene"));
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.02f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        float scale = Math.min(WIDTH / (float) art.getWidth(), HEIGHT / (float) art.getHeight());
        float w = art.getWidth() * scale, h = art.getHeight() * scale;
        batch.draw(art, (WIDTH - w) / 2, (HEIGHT - h) / 2, w, h);
        menuArt.panel(batch, 150, 69, WIDTH - 300, 119);
        JsonValue quest = epiloguePage == 0 ? null : epilogueQuests.get(epiloguePage - 1);
        String title = quest == null ? ending.getString("labelVi") : quest.getString("titleVi");
        String caption = quest == null ? ending.getString("narrationVi")
            : assets.manifest().require("campaign").require("epilogues").require(ending.getString("id")).getString(quest.getString("heroId"));
        font.getData().setScale(1.15f);
        font.setColor(COPPER);
        font.draw(batch, title, 172, 169, WIDTH - 344, Align.center, true);
        font.getData().setScale(1);
        font.setColor(IVORY);
        font.draw(batch, caption, 172, 141, WIDTH - 344, Align.center, true);
        menuArt.button(batch, font, next, "Tiếp tục", true, true, next.contains(pointer), false);
        menuArt.frame(batch);
        batch.end();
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
            if (developerMode) text("F2 Phòng chiến đấu    F3 Kiểm thử platformer R5.2.1", 58, 38, 0.95f, COPPER);
        }
        batch.end();
    }

    private void drawDialog(boolean settings) {
        String title;
        if (settings) title = "Cài đặt";
        else if (screen == Screen.PAUSE) title = "Tạm dừng";
        else if (screen == Screen.CONFIRM_NEW) title = "Ghi đè tiến trình?";
        else if (screen == Screen.ROUTES) title = "Tuyến đường";
        else if (screen == Screen.ENDINGS) title = "Số phận Ember Core";
        else if (screen == Screen.BOUNTIES) title = "Hợp đồng săn quái";
        else if (screen == Screen.BOUNTY_VARIANTS) title = bounty.getString("nameVi");
        else if (screen == Screen.BOUNTY_RESULT) title = "Hoàn thành hợp đồng";
        else if (screen == Screen.COMPANION || screen == Screen.COMPANION_RESULT) title = companion.getString("titleVi");
        else if (screen == Screen.CREDITS) title = "IRONBOUND";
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
            else if (screen == Screen.ROUTES || screen == Screen.ENDINGS) label = i == choices.size() ? "Quay lại"
                : screen == Screen.ROUTES ? exploration.travelLabel(choices.get(i)) : choices.get(i).getString("labelVi");
            else if (screen == Screen.CREDITS) label = "Về Trại Tro Tàn";
            else if (screen == Screen.BOUNTIES) label = i == choices.size() ? "Quay lại" : choices.get(i).getString("nameVi");
            else if (screen == Screen.BOUNTY_VARIANTS) label = i == choices.size() ? "Quay lại" : "Biến thể " + (i + 1)
                + " · " + choices.get(i).require("waves").size + " đợt";
            else if (screen == Screen.BOUNTY_RESULT) label = "Tiếp tục";
            else if (screen == Screen.COMPANION_RESULT) label = "Tiếp tục";
            else if (screen == Screen.COMPANION) {
                JsonValue responses = companion.require("choices");
                label = i < responses.size ? responses.get(i).getString("labelVi") : i == responses.size ? "Tương tác thông thường" : "Quay lại";
            }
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
        if (platformerRoom != null) platformerRoom.dispose();
        if (backdrop != null) backdrop.dispose();
        if (audio != null) audio.dispose();
        if (assets != null) assets.dispose();
        pixel.dispose();
        font.dispose();
        batch.dispose();
    }
}
