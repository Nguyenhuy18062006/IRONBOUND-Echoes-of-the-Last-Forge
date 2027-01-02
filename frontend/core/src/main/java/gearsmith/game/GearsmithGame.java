package gearsmith.game;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.TimeUtils;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.application.BountyRun;
import gearsmith.game.application.CampaignPanels;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.save.PreferenceSaveStore;
import gearsmith.game.save.PlatformSave;
import gearsmith.game.save.SaveStore;
import gearsmith.game.scene.ExplorationView;
import gearsmith.game.scene.PlatformerBindings;
import gearsmith.game.scene.PlatformerBindings.Action;
import gearsmith.game.scene.PlatformerView;
import gearsmith.game.scene.PlatformSceneData;
import gearsmith.game.ui.GameSettings;
import gearsmith.game.ui.CinematicView;
import gearsmith.game.ui.R5ClassSelection;
import gearsmith.game.ui.R5InventoryView;
import gearsmith.game.ui.R5JournalView;
import gearsmith.game.ui.R5ForgeView;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.presentation.UiFonts;
import gearsmith.game.ui.R5MenuArt;
import java.util.ArrayList;
import java.util.List;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private enum Screen { MENU, SETTINGS, PAUSE, CONFIRM_EXIT, CONFIRM_NEW, DEATH, INTRO, CLASS_SELECTION, AWAKENING, MEMORY,
        ROUTES, CHAPTER_LOADING, BOUNTIES, BOUNTY_VARIANTS, BOUNTY_RESULT, INVENTORY, FORGE, COMPANION, COMPANION_RESULT,
        ENDINGS, CONFIRM_ENDING, EPILOGUE, CREDITS, JOURNAL, CAMPAIGN, DEVELOPER_ROOM, PLATFORMER_ROOM }
    private enum SettingsPage { HOME, GRAPHICS, AUDIO, GAMEPLAY }

    private static final int WIDTH = 960, HEIGHT = 540;
    private static final float ROOM_FADE_SECONDS = 0.14f;
    private static final Color COPPER = Color.valueOf("d7a562");
    private static final Color IVORY = Color.valueOf("f6e8ca");
    private static final String[] R5_OPTIONS = {"Chơi mới", "Tiếp tục", "Cài đặt", "Thoát"};
    private static final String[] DEVELOPER_OPTIONS = {"Chơi thử R5.3.1", "Tiếp tục", "Cài đặt", "Thoát"};
    private static final String[] PAUSE_OPTIONS = {"Chơi tiếp", "Cài đặt", "Về menu", "Thoát"};
    private static final String[] VOLUME_LABELS = {"Âm lượng tổng", "Nhạc", "Hiệu ứng", "Âm nền", "Âm thanh UI"};
    private static final R5Audio.Bus[] VOLUME_BUSES = R5Audio.Bus.values();

    private final boolean developerMode;
    private final boolean platformerPreview;
    private final boolean platformerCampaign;
    private final boolean qaShortcuts;
    private final RunListener listener;
    private final SaveStore platformSaveStore;
    private final SaveStore legacySaveStore;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT);
    private final Vector2 pointer = new Vector2();
    private final Rectangle dialogButton = new Rectangle();
    private SpriteBatch batch;
    private BitmapFont font;
    private UiFonts uiFonts;
    private Texture pixel;
    private R5Assets assets;
    private R5MenuArt menuArt;
    private GameSettings settings;
    private SettingsPage settingsPage = SettingsPage.HOME;
    private PlatformerBindings controls;
    private Screen pauseReturn = Screen.CAMPAIGN;
    private Screen journalReturn = Screen.CAMPAIGN;
    private Screen panelReturn = Screen.CAMPAIGN;
    private float forgeScroll;
    private R5Audio audio;
    private CinematicView cinematic;
    private Screen memoryReturn = Screen.CAMPAIGN;
    private Screen endingReturn = Screen.CAMPAIGN;
    private Screen companionReturn = Screen.CAMPAIGN;
    private Screen bountyReturn = Screen.CAMPAIGN;
    private Screen routeReturn = Screen.CAMPAIGN;
    private R5ClassSelection classes;
    private R5InventoryView inventory;
    private R5JournalView journal;
    private R5ForgeView forge;
    private ExplorationView exploration;
    private DeveloperRoom developerRoom;
    private PlatformerView platformerRoom;
    private PlatformerView.Resources platformerResources;
    private Screen screen = Screen.MENU;
    private Screen dialogReturn = Screen.MENU;
    private int selection;
    private int hovered = -1, pressed = -1;
    private String notice = "";
    private String saveNotice = "";
    private String introFlag;
    private PlatformSceneData.Arrival loadingChapter;
    private long chapterLoadStarted;
    private float roomFadeRemaining;
    private final List<JsonValue> choices = new ArrayList<>();
    private JsonValue ending;
    private final List<JsonValue> epilogueQuests = new ArrayList<>();
    private int epiloguePage;
    private JsonValue bounty;
    private JsonValue companion;
    private String companionOrigin;
    private SaveStore saves;
    private CampaignSave saved;
    private SaveStore previewSaves;
    private PlatformSave previewSaved;
    private boolean hasPreviewFile, previewCanPersist, migrationPending;
    private boolean hasSaveFile;

    public GearsmithGame() {
        this(false, null);
    }

    public GearsmithGame(boolean developerMode, RunListener listener) {
        this(developerMode, listener, null);
    }

    public GearsmithGame(boolean developerMode, RunListener listener, SaveStore saveStore) {
        this(developerMode, listener, saveStore, false, false, false, null);
    }

    private GearsmithGame(boolean developerMode, RunListener listener, SaveStore saveStore,
                          boolean platformerPreview, boolean qaShortcuts, boolean platformerCampaign, SaveStore legacySaveStore) {
        this.developerMode = developerMode;
        this.listener = listener;
        this.platformSaveStore = saveStore;
        this.platformerPreview = platformerPreview;
        this.qaShortcuts = qaShortcuts;
        this.platformerCampaign = platformerCampaign;
        this.legacySaveStore = legacySaveStore;
    }

    public static GearsmithGame platformerCampaign(SaveStore active, SaveStore legacy) {
        return new GearsmithGame(false, null, active, false, false, true, legacy);
    }

    public static GearsmithGame platformerPreview() {
        return new GearsmithGame(true, null, null, true, true, false, null);
    }

    public static GearsmithGame platformerPreview(boolean developerMode) {
        return platformerPreview(developerMode, null);
    }

    public static GearsmithGame platformerPreview(boolean developerMode, SaveStore saveStore) {
        return new GearsmithGame(developerMode, null, saveStore, true, false, false, null);
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        uiFonts = new UiFonts();
        font = uiFonts.body();
        settings = new GameSettings();
        controls = new PlatformerBindings();
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean scrolled(float amountX, float amountY) {
                if (screen != Screen.FORGE || forge.confirming()) return false;
                viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
                if (!forge.overList(pointer)) return false;
                forgeScroll += amountY;
                return true;
            }
        });
        assets = new R5Assets();
        menuArt = new R5MenuArt(assets, uiFonts, WIDTH, HEIGHT);
        if (!platformerPreview) {
            audio = new R5Audio(assets.manifest().require("audio"), settings::gain);
            if (!developerMode && !platformerCampaign) {
                saves = platformSaveStore == null ? new PreferenceSaveStore() : platformSaveStore;
                readSave();
            }
        }
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel = new Texture(dot);
        dot.dispose();
        if (!developerMode && !platformerPreview) cinematic = new CinematicView(assets, pixel, menuArt, settings, WIDTH, HEIGHT);
        Gdx.input.setCatchKey(Input.Keys.SPACE, true);
        Gdx.input.setCatchKey(Input.Keys.UP, true);
        Gdx.input.setCatchKey(Input.Keys.DOWN, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
        Gdx.input.setCatchKey(Input.Keys.TAB, true);
        Gdx.input.setCatchKey(Input.Keys.F1, true);
        if (developerMode) Gdx.input.setCatchKey(Input.Keys.F8, true);
        Gdx.input.setCatchKey(Input.Keys.LEFT, true);
        Gdx.input.setCatchKey(Input.Keys.RIGHT, true);
        if (!platformerPreview) settings.restoreDisplay();
        if ((platformerCampaign || platformerPreview || developerMode && listener == null) && !qaShortcuts) {
            previewSaves = (platformerCampaign || platformerPreview) && platformSaveStore != null
                ? platformSaveStore : new PreferenceSaveStore("ironbound-r532-platformer");
            readPreviewSave();
            if (platformerCampaign && !hasPreviewFile) readLegacyPlatformerSave();
        }
        if (platformerPreview && !hasPreviewFile) {
            previewCanPersist = !qaShortcuts;
            openPlatformerRoom("camp");
        }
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
        controls.beginFrame();
        if (controls.open()) {
            controls.update();
            drawMenu();
            return;
        }
        boolean escapeCampaign = screen == Screen.CAMPAIGN && controls.pressed(Action.PAUSE)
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
        if (screen == Screen.CHAPTER_LOADING) {
            loadChapter(dt);
            return;
        }
        boolean journalKey = controls.pressed(Action.JOURNAL);
        boolean mapKey = controls.pressed(Action.MAP);
        boolean journalAvailable = screen == Screen.CAMPAIGN && !developerMode && !exploration.dead()
            || screen == Screen.PLATFORMER_ROOM && platformerRoom.canOpenJournal();
        if (journalAvailable && (journalKey || mapKey)) {
            if (journal == null) journal = new R5JournalView(assets, menuArt, pixel);
            journalReturn = screen;
            journal.open(journalState().currentScene(), mapKey);
            show(Screen.JOURNAL);
            drawJournal();
            return;
        }
        if (screen == Screen.JOURNAL) {
            updateJournal(journalKey, mapKey);
            if (screen == Screen.JOURNAL) drawJournal();
            return;
        }
        boolean bagAvailable = screen == Screen.CAMPAIGN && !developerMode && !exploration.dead()
            || screen == Screen.PLATFORMER_ROOM && platformerRoom.canOpenInventory();
        if (bagAvailable && controls.pressed(Action.CHARACTER)) {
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
            updateForge(dt);
            if (screen == Screen.FORGE) drawForge();
            return;
        }
        if (screen != Screen.CAMPAIGN && screen != Screen.DEVELOPER_ROOM && screen != Screen.PLATFORMER_ROOM) {
            updateMenu();
            if (screen == Screen.CHAPTER_LOADING) {
                drawChapterLoading();
                return;
            }
            if (screen == Screen.INTRO) {
                renderOpening(0);
                return;
            }
            if (screen == Screen.CLASS_SELECTION) {
                drawOpening();
                return;
            }
            if (screen == Screen.PLATFORMER_ROOM) {
                drawPlatformer(dt);
                return;
            }
        }
        if (screen == Screen.CAMPAIGN) {
            if (!escapeCampaign) {
                ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
                exploration.render(batch, dt,
                    controls.axis(Action.LEFT, Action.RIGHT), controls.axis(Action.UP, Action.DOWN));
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
                            memoryReturn = Screen.CAMPAIGN;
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
            } else pauseFrom(Screen.CAMPAIGN);
        } else if (screen == Screen.PLATFORMER_ROOM) {
            if (platformerRoom.controlsOpen() || platformerRoom.developerMenuOpen() || !controls.pressed(Action.PAUSE)) {
                PlatformSceneData.Arrival arrival = platformerRoom.takeRoomRequest();
                if (arrival == null && qaShortcuts && Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
                    arrival = platformerRoom.debugRoomRequest();
                }
                boolean returnToCamp = platformerRoom.canRespawn() && controls.pressed(Action.INTERACT);
                PlatformSceneData.Arrival retry = platformerRoom.canRespawn() && controls.pressed(Action.RELOAD)
                    ? platformerRoom.retryCheckpoint() : null;
                if (returnToCamp || retry != null) {
                    PlatformSceneData.Arrival launcher = platformerRoom.bountyLauncher();
                    if (returnToCamp) retry = launcher == null ? platformerResources.start("camp") : launcher;
                    openPlatformerRoom(retry, true, null);
                    platformerRoom.recoverAfterDefeat();
                    savePreview();
                } else if (arrival != null) {
                    boolean returningFromBounty = platformerRoom.bountyLauncher() != null;
                    if (!returningFromBounty && "camp".equals(platformerRoom.journal().currentScene())
                        && "dungeon_entry".equals(arrival.scene) && !platformerRoom.journal().visited(arrival.scene)) {
                        beginChapterLoad(arrival);
                        drawChapterLoading();
                        return;
                    }
                    openPlatformerRoom(arrival, true, null);
                    if (returningFromBounty) savePreview();
                }
                drawPlatformer(dt);
                handlePlatformerService();
                return;
            }
            pauseFrom(Screen.PLATFORMER_ROOM);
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

    private void pauseFrom(Screen from) {
        pauseReturn = from;
        show(Screen.PAUSE);
    }

    private void drawPlatformer(float dt) {
        ScreenUtils.clear(0.04f, 0.03f, 0.03f, 1);
        platformerRoom.render(batch, dt);
        if (roomFadeRemaining <= 0) return;
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.setColor(0, 0, 0, 0.52f * roomFadeRemaining / ROOM_FADE_SECONDS);
        batch.draw(pixel, 0, 0, WIDTH, HEIGHT);
        batch.setColor(Color.WHITE);
        batch.end();
        roomFadeRemaining = Math.max(0, roomFadeRemaining - dt);
    }

    private void show(Screen next) {
        clearGameplayInput();
        if (next == Screen.SETTINGS && screen != Screen.SETTINGS) settingsPage = SettingsPage.HOME;
        screen = next;
        selection = 0;
        pressed = -1;
        hovered = -1;
        notice = "";
    }

    private void clearGameplayInput() {
        if (controls != null) controls.suspendGameplay();
        if (platformerRoom != null) platformerRoom.clearPendingInput();
        if (exploration != null) exploration.clearPendingInput();
    }

    @Override public void pause() { clearGameplayInput(); }

    private void openPlatformerRoom(String scene) {
        openPlatformerRoom(platformerResources().start(scene), false, null);
    }

    private PlatformerView.Resources platformerResources() {
        if (platformerResources == null) platformerResources = new PlatformerView.Resources(settings::gain);
        return platformerResources;
    }

    private void openPlatformerRoom(PlatformSceneData.Arrival arrival, boolean transferSession, PlatformSave restore) {
        openPlatformerRoom(arrival, transferSession, restore, null);
    }

    private void openPlatformerRoom(PlatformSceneData.Arrival arrival, boolean transferSession, PlatformSave restore, BountyRun run) {
        if (restore != null || transferSession || platformerRoom == null || !platformerRoom.usesSpawn(arrival)) {
            PlatformerView previous = platformerRoom;
            platformerRoom = new PlatformerView(uiFonts, pixel, platformerResources, arrival,
                transferSession ? previous : null, restore, controls, developerMode, qaShortcuts, run);
            if (!transferSession) platformerRoom.applySettings(settings);
            if (previous != null) {
                if (!transferSession && restore == null) platformerRoom.selectHero(previous.heroId());
                previous.dispose();
            }
            platformerRoom.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        } else platformerRoom.reset();
        roomFadeRemaining = transferSession ? ROOM_FADE_SECONDS : 0;
        show(Screen.PLATFORMER_ROOM);
    }

    private void openChapter(String target) {
        PlatformSceneData.Arrival arrival = platformerResources().start(target);
        if (platformerRoom.journal().visited(target)) {
            openPlatformerRoom(arrival, true, null);
            return;
        }
        beginChapterLoad(arrival);
    }

    private void beginChapterLoad(PlatformSceneData.Arrival arrival) {
        loadingChapter = arrival;
        chapterLoadStarted = TimeUtils.nanoTime();
        show(Screen.CHAPTER_LOADING);
    }

    private void drawChapterLoading() {
        String target = loadingChapter.scene;
        Texture art = null;
        try {
            art = platformerResources().chapterBackdrop(target);
        } catch (RuntimeException error) {
            Gdx.app.error("ChapterLoad", "Không đọc được tranh chương " + target, error);
        }
        viewport.apply();
        ScreenUtils.clear(0.04f, 0.03f, 0.03f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (art != null) batch.draw(art, 0, 0, WIDTH, HEIGHT);
        menuArt.panel(batch, 120, 53, WIDTH - 240, 110);
        BitmapFont title = uiFonts.heading();
        UiFonts.size(title, 1.5f);
        title.setColor(IVORY);
        title.draw(batch, platformerResources().sceneName(target), 140, 137, WIDTH - 280, Align.center, true);
        UiFonts.size(font, 1);
        font.setColor(COPPER);
        font.draw(batch, "Đang tải…", 140, 91, WIDTH - 280, Align.center, true);
        menuArt.frame(batch);
        batch.end();
    }

    private void loadChapter(float dt) {
        PlatformSave camp = platformerRoom.snapshot();
        PlatformSceneData.Arrival arrival = loadingChapter;
        loadingChapter = null;
        try {
            openPlatformerRoom(arrival, true, null);
        } catch (RuntimeException error) {
            Gdx.app.error("ChapterLoad", "Không tải được chương " + arrival.scene, error);
            openPlatformerRoom(platformerResources().resume(camp), false, camp);
            show(Screen.ROUTES);
            if ("dungeon_entry".equals(arrival.scene)) {
                routeReturn = Screen.PLATFORMER_ROOM;
                choices.clear();
                notice = "Không tải được Hầm ngục. Quay lại cổng để thử lại.";
            } else notice = "Không tải được tuyến đường. Chọn tuyến để thử lại.";
            drawMenu();
            return;
        }
        drawPlatformer(dt);
        Gdx.app.log("ChapterLoad", arrival.scene + " " + (TimeUtils.nanoTime() - chapterLoadStarted) / 1_000_000 + " ms");
    }

    private void updateMenu() {
        if (screen == Screen.MENU && developerMode && Gdx.input.isKeyJustPressed(Input.Keys.F8)) {
            previewCanPersist = false;
            openPlatformerRoom("dungeon_entry");
            platformerRoom.openDeveloperMenu();
            return;
        }
        if (screen == Screen.MENU && developerMode && listener != null && Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
            if (developerRoom == null) {
                developerRoom = new DeveloperRoom(listener, uiFonts.body());
                developerRoom.create();
                developerRoom.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
            developerRoom.start();
            screen = Screen.DEVELOPER_ROOM;
            return;
        }
        if (screen != Screen.MENU && screen != Screen.DEATH && controls.pressed(Action.PAUSE)) {
            if (screen == Screen.PAUSE) show(pauseReturn);
            else if (screen == Screen.SETTINGS && settingsPage != SettingsPage.HOME) settingsPage(SettingsPage.HOME);
            else if (screen == Screen.BOUNTIES || screen == Screen.BOUNTY_RESULT) show(bountyReturn);
            else if (screen == Screen.ROUTES) show(routeReturn);
            else if (screen == Screen.ENDINGS) show(endingReturn);
            else if (screen == Screen.CONFIRM_ENDING) show(Screen.ENDINGS);
            else if (screen == Screen.COMPANION || screen == Screen.COMPANION_RESULT) show(companionReturn);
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
        } else if (screen == Screen.SETTINGS && settingsPage != SettingsPage.HOME && selection < count - 1 && enabledOption(selection)) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) activate(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) activate(1);
        }
    }

    private int optionCount() {
        if (screen == Screen.SETTINGS) {
            switch (settingsPage) {
                case GRAPHICS: return 9;
                case AUDIO: return VOLUME_BUSES.length + 1;
            case GAMEPLAY: return 5;
                default: return 5;
            }
        }
        if (screen == Screen.CONFIRM_EXIT || screen == Screen.CONFIRM_NEW || screen == Screen.CONFIRM_ENDING) return 2;
        if (screen == Screen.ENDINGS && endingReturn == Screen.PLATFORMER_ROOM) return choices.size() + 2;
        if (screen == Screen.DEATH) return 3;
        if (screen == Screen.ROUTES || screen == Screen.ENDINGS || screen == Screen.BOUNTIES || screen == Screen.BOUNTY_VARIANTS) {
            return choices.size() + 1;
        }
        if (screen == Screen.COMPANION) return companion.require("choices").size + 2;
        if (screen == Screen.CREDITS || screen == Screen.BOUNTY_RESULT || screen == Screen.COMPANION_RESULT) return 1;
        return R5_OPTIONS.length;
    }

    private boolean containsOption(int index) {
        Rectangle button = screen == Screen.MENU ? menuArt.button(index) : menuArt.dialogButton(index, dialogButton);
        return button.contains(pointer);
    }

    private boolean enabledOption(int index) {
        if (screen == Screen.SETTINGS) {
            if (settingsPage == SettingsPage.GRAPHICS && index < 4) return GameSettings.desktop();
            return settingsPage != SettingsPage.GAMEPLAY || index != 3 || exploration != null;
        }
        if (screen == Screen.MENU) return (index != 1 || saved != null || previewSaved != null) && (index != 3 || canExit());
        if (screen == Screen.ROUTES) return index == choices.size() || (routeReturn == Screen.PLATFORMER_ROOM
            ? platformerRoom.canTravel(choices.get(index)) : exploration.canTravel(choices.get(index)));
        if (screen == Screen.ENDINGS && endingReturn == Screen.PLATFORMER_ROOM && index < choices.size()) {
            return platformerRoom.canChooseEnding(choices.get(index));
        }
        return screen != Screen.PAUSE || index != 3 || canExit();
    }

    private void handleSceneRequest(String request) {
        if (request == null) return;
        JsonValue ready = exploration.readyCompanion(request);
        if (ready != null) {
            openCompanion(ready, request, Screen.CAMPAIGN);
            return;
        }
        openInteraction(request);
    }

    private void openCompanion(JsonValue quest, String interaction, Screen from) {
        companion = quest;
        companionOrigin = interaction;
        companionReturn = from;
        show(Screen.COMPANION);
        notice = quest.getString("storyVi");
    }

    private void openInteraction(String request) {
        JsonValue campaign = assets.manifest().require("campaign");
        choices.clear();
        if ("talk_guard".equals(request) || "talk_archivist".equals(request)) {
            openRoutes(request, Screen.CAMPAIGN);
        } else if ("choose_ember_fate".equals(request)) {
            endingReturn = Screen.CAMPAIGN;
            for (JsonValue choice : campaign.require("ending").require("choices")) {
                if (exploration.hasFlag(choice.getString("setsFlag"))) {
                    finishCredits();
                    return;
                }
                if (exploration.hasFlags(choice.require("requires").asStringArray())) choices.add(choice);
            }
            show(Screen.ENDINGS);
        } else if ("open_quest_log".equals(request)) {
            bountyReturn = Screen.CAMPAIGN;
            openBountyBoard();
        } else if ("open_shop".equals(request) || "talk_merchant".equals(request)) openInventory(R5InventoryView.Mode.SHOP);
        else if ("open_storage".equals(request)) openInventory(R5InventoryView.Mode.STORAGE);
        else if ("rest".equals(request)) {
            exploration.rest();
            saveCampaign();
        }
        else if ("open_forge".equals(request)) openForge();
    }

    private void handlePlatformerService() {
        String reward = platformerRoom.advanceBounty();
        if (reward != null) {
            openPlatformerRoom(platformerRoom.bountyLauncher(), true, null);
            savePreview();
            show(Screen.BOUNTY_RESULT);
            notice = reward;
            return;
        }
        if (platformerRoom.rpg().takeSaveDirty()) savePreview();
        String pending = platformerRoom.pendingCinematic();
        if (pending != null) {
            if (cinematic == null) cinematic = new CinematicView(assets, pixel, menuArt, settings, WIDTH, HEIGHT);
            cinematic.start(pending);
            memoryReturn = Screen.PLATFORMER_ROOM;
            show(Screen.MEMORY);
            return;
        }
        String request = platformerRoom.takeServiceRequest();
        JsonValue ready = platformerRoom.readyCompanion(request);
        if (ready != null) openCompanion(ready, request, Screen.PLATFORMER_ROOM);
        else openPlatformerInteraction(request);
    }

    private void openPlatformerInteraction(String request) {
        if ("open_forge".equals(request)) openForge();
        else if ("open_shop".equals(request) || "talk_merchant".equals(request)) openInventory(R5InventoryView.Mode.SHOP);
        else if ("open_storage".equals(request)) openInventory(R5InventoryView.Mode.STORAGE);
        else if ("open_quest_log".equals(request)) {
            bountyReturn = Screen.PLATFORMER_ROOM;
            openBountyBoard();
        } else if ("talk_guard".equals(request) || "talk_archivist".equals(request)) openRoutes(request, Screen.PLATFORMER_ROOM);
        else if ("choose_ember_fate".equals(request)) {
            JsonValue committed = platformerRoom.committedEnding();
            if (committed != null) startEpilogue(committed, Screen.PLATFORMER_ROOM);
            else {
                endingReturn = Screen.PLATFORMER_ROOM;
                choices.clear();
                for (JsonValue choice : assets.manifest().require("campaign").require("ending").require("choices")) choices.add(choice);
                show(Screen.ENDINGS);
            }
        }
    }

    private void openForge() {
        panelReturn = screen;
        if (forge == null) forge = new R5ForgeView(assets, menuArt, pixel);
        forgeScroll = 0;
        forge.open(forgeState());
        if (panelReturn == Screen.CAMPAIGN && exploration.previewTutorialForge()) saveCampaign();
        show(Screen.FORGE);
    }

    private CampaignPanels.Forge forgeState() {
        return panelReturn == Screen.PLATFORMER_ROOM ? platformerRoom.rpg() : exploration;
    }

    private CampaignPanels.Inventory inventoryState() {
        return panelReturn == Screen.PLATFORMER_ROOM ? platformerRoom.rpg() : exploration;
    }

    private Runnable panelRollback() {
        if (panelReturn == Screen.PLATFORMER_ROOM) {
            PlatformSave before = platformerRoom.snapshot();
            return () -> platformerRoom.rpg().restoreEconomy(before);
        }
        CampaignSave before = exploration.snapshot();
        return () -> exploration.restoreEconomy(before);
    }

    private boolean savePanelChange(Runnable rollback) {
        boolean saved = panelReturn == Screen.PLATFORMER_ROOM ? savePreview() : saveCampaign();
        if (!saved) rollback.run();
        if (panelReturn == Screen.PLATFORMER_ROOM) platformerRoom.syncWeaponPresentation();
        return saved;
    }

    private void openInventory(R5InventoryView.Mode mode) {
        panelReturn = screen;
        if (inventory == null) inventory = new R5InventoryView(assets, menuArt);
        inventory.open(inventoryState(), mode);
        show(Screen.INVENTORY);
    }

    private void updateInventory() {
        CampaignPanels.Inventory state = inventoryState();
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (controls.pressed(Action.PAUSE) || controls.pressed(Action.CHARACTER)
            || (click && inventory.overBack(pointer))) {
            show(panelReturn);
            return;
        }
        if (click && inventory.overTab(pointer)) inventory.tab(state);
        else if (Gdx.input.isKeyJustPressed(Input.Keys.T) || (click && inventory.overRepair(pointer))) {
            Runnable rollback = panelRollback();
            if (inventory.repairSelected(state)) {
                if (savePanelChange(rollback)) notice = "Đã sửa bằng bộ sửa chữa.";
                inventory.refresh(state);
            }
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && inventory.overAction(pointer))) {
            Runnable rollback = panelRollback();
            if (!inventory.activate(state)) notice = "Chưa thể thực hiện thao tác này.";
            else if (inventory.staysOpenAfterAction()) {
                if (savePanelChange(rollback)) {
                    if (inventory.mode() == R5InventoryView.Mode.SHOP) notice = "Đã giao dịch.";
                    else if (inventory.mode() == R5InventoryView.Mode.STORAGE) notice = "Đã chuyển vật phẩm.";
                    else notice = "Đã cập nhật trang bị.";
                }
                inventory.refresh(state);
            } else show(panelReturn);
        } else if (click) inventory.select(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) inventory.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) inventory.move(1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) inventory.move(-5);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) inventory.move(5);
        if (panelReturn == Screen.CAMPAIGN && inventory.mode() == R5InventoryView.Mode.BAG
            && exploration.inspectTutorialWeapon(inventory.selectedItem())) saveCampaign();
    }

    private void drawInventory() {
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.02f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        inventory.draw(batch, font, inventoryState(), pointer, saveNotice.isEmpty() ? notice : saveNotice);
        batch.end();
    }

    private void updateJournal(boolean journalKey, boolean mapKey) {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (controls.pressed(Action.PAUSE) || (click && journal.overBack(pointer))) {
            show(journalReturn);
            return;
        }
        if (journalKey || mapKey) journal.showMap(mapKey);
        else if (click) journal.select(pointer);
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.UP)) journal.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) journal.move(1);
    }

    private CampaignPanels.Journal journalState() {
        return journalReturn == Screen.PLATFORMER_ROOM ? platformerRoom.journal() : exploration;
    }

    private void drawJournal() {
        viewport.apply();
        ScreenUtils.clear(0.055f, 0.038f, 0.028f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        journal.draw(batch, font, journalState(), pointer, controls.label(Action.JOURNAL), controls.label(Action.MAP));
        batch.end();
    }

    private void updateForge(float dt) {
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean enter = Gdx.input.isKeyJustPressed(Input.Keys.ENTER);
        forge.advance(dt, Gdx.input.isKeyPressed(Input.Keys.ENTER) || Gdx.input.isButtonPressed(Input.Buttons.LEFT));
        if (controls.pressed(Action.PAUSE) || (click && forge.overBack(pointer))) {
            if (!forge.cancel()) show(panelReturn);
            forgeScroll = 0;
            return;
        }
        if (enter || (click && forge.overAction(pointer))) {
            ForgeService.Offer offer = forge.confirm();
            if (offer != null) {
                Runnable rollback = panelRollback();
                Integer result = panelReturn == Screen.PLATFORMER_ROOM
                    ? platformerRoom.rpg().executeForge(offer) : exploration.executeForge(offer);
                if (result == null) notice = "Công thức chưa đủ điều kiện.";
                else if (savePanelChange(rollback)) {
                    notice = result == 1 ? "Thành công" : result == 0 ? "Thất bại · Trang bị còn nguyên" : "Thất bại · Trang bị đã bị phá hủy";
                    String cue = result == 1 ? "forge.success" : "forge.fail_safe";
                    if (panelReturn == Screen.PLATFORMER_ROOM) platformerRoom.play(cue);
                    else audio.play(cue);
                }
                forge.refresh(forgeState());
            }
            forgeScroll = 0;
            return;
        }
        if (forge.confirming()) {
            forgeScroll = 0;
            return;
        }
        if (controls.pressed(Action.CHARACTER)) {
            forge.nextTab(forgeState());
            notice = "";
        } else if (click) {
            if (forge.clickTab(forgeState(), pointer)) notice = "";
            else forge.select(pointer);
        }
        int scroll = (int) forgeScroll;
        if (scroll != 0) {
            forge.move(scroll);
            forgeScroll -= scroll;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) forge.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) forge.move(1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.PAGE_UP)) forge.move(-5);
        if (Gdx.input.isKeyJustPressed(Input.Keys.PAGE_DOWN)) forge.move(5);
    }

    private void drawForge() {
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.02f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        forge.draw(batch, font, forgeState(), pointer, saveNotice.isEmpty() ? notice : saveNotice);
        batch.end();
    }

    private void openBountyBoard() {
        choices.clear();
        JsonValue board = assets.manifest().require("campaign").require("bounties");
        for (JsonValue contract : board.require("bounties")) {
            String flag = contract.getString("unlockStoryFlag");
            boolean unlocked = bountyReturn == Screen.PLATFORMER_ROOM
                ? platformerRoom.journal().hasFlag(flag) && platformerResources.supports(contract.getString("reuseSceneId"))
                : exploration.hasFlag(flag);
            if (unlocked) choices.add(contract);
        }
        show(Screen.BOUNTIES);
        if (choices.isEmpty()) notice = "Chưa có hợp đồng phù hợp với tiến trình.";
    }

    private void openRoutes(String interaction, Screen from) {
        routeReturn = from;
        choices.clear();
        for (JsonValue route : assets.manifest().require("campaign").require("chapterEntrances")) {
            if (!interaction.equals(route.getString("interaction"))) continue;
            String required = route.getString("requires");
            boolean available = from == Screen.PLATFORMER_ROOM
                ? platformerRoom.journal().hasFlag(required) && platformerResources.supports(route.getString("target"))
                : exploration.hasFlag(required);
            if (available) choices.add(route);
        }
        show(Screen.ROUTES);
        if (choices.isEmpty()) notice = "Chưa mở tuyến đường mới.";
    }

    private void activate(int direction) {
        if (audio != null) audio.play("ui.select");
        if (screen != Screen.MENU || selection != 0) activateR5Option(direction);
        else if (hasSaveFile || hasPreviewFile) {
            dialogReturn = Screen.MENU;
            show(Screen.CONFIRM_NEW);
        } else startNewGame();
    }

    private void startNewGame() {
        if (platformerPreview || developerMode) {
            classes = new R5ClassSelection(assets, menuArt, WIDTH, HEIGHT);
            show(Screen.CLASS_SELECTION);
        } else startIntro();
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
            if (controls.pressed(Action.PAUSE) || (click && classes.overBack(pointer))) {
                openMenu();
                drawMenu();
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) classes.move(-1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) classes.move(1);
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || (click && classes.overConfirm(pointer))) {
                if (platformerPreview || developerMode) {
                    previewCanPersist = true;
                    openPlatformerRoom("camp");
                    platformerRoom.selectHero(classes.selected().getString("id"));
                    drawPlatformer(dt);
                    return;
                }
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
                if (memoryReturn == Screen.PLATFORMER_ROOM) {
                    platformerRoom.finishCinematic(flag);
                    savePreview();
                } else {
                    exploration.remember(flag);
                    saveCampaign();
                }
                show(memoryReturn);
                return;
            } else if (flag != null) {
                beginCampaign(classes.selected(), flag);
                return;
            }
        }
        drawOpening();
    }

    private void drawOpening() {
        viewport.apply();
        ScreenUtils.clear(0.03f, 0.022f, 0.02f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (screen == Screen.CLASS_SELECTION) classes.draw(batch, font, pointer);
        else cinematic.draw(batch, font, pointer);
        batch.end();
    }

    private void beginCampaign(JsonValue hero, String awakeningFlag) {
        if (platformerCampaign) {
            previewCanPersist = true;
            migrationPending = false;
            openPlatformerRoom("camp");
            platformerRoom.selectHero(hero.getString("id"));
            platformerRoom.finishCinematic(introFlag);
            platformerRoom.finishCinematic(awakeningFlag);
            classes = null;
            savePreview();
            return;
        }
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
                    startEpilogue(choice, Screen.CAMPAIGN);
                    return;
                }
            }
        }
        show(exploration.dead() ? Screen.DEATH : Screen.CAMPAIGN);
    }

    private void createExploration(JsonValue hero) {
        if (exploration != null) exploration.dispose();
        exploration = new ExplorationView(pixel, assets, audio, hero, uiFonts);
        exploration.useControls(controls);
        exploration.useSettings(settings);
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

    private void readPreviewSave() {
        try {
            String data = previewSaves.read();
            hasPreviewFile = data != null;
            if (hasPreviewFile) {
                PlatformSave candidate = PlatformSave.parse(data);
                platformerResources().resume(candidate);
                previewSaved = candidate;
            }
        } catch (RuntimeException error) {
            hasPreviewFile = true;
            saveNotice = "Không đọc được bản lưu platformer.";
            Gdx.app.error("PlatformSave", saveNotice, error);
        }
    }

    private void readLegacyPlatformerSave() {
        try {
            SaveStore legacy = legacySaveStore == null ? new PreferenceSaveStore() : legacySaveStore;
            String data = legacy.read();
            hasSaveFile = data != null;
            if (data == null) return;
            previewSaved = platformerResources().migrate(CampaignSave.parse(data));
            migrationPending = true;
            saveNotice = "Tiếp tục để chuyển bản lưu R5 sang chiến dịch platformer.";
        } catch (RuntimeException error) {
            hasSaveFile = true;
            saveNotice = "Không thể chuyển bản lưu R5 hiện có.";
            Gdx.app.error("CampaignSave", saveNotice, error);
        }
    }

    private boolean savePreview() {
        if (previewSaves == null || !previewCanPersist || !platformerRoom.canSave()) return true;
        try {
            PlatformSave save = platformerRoom.snapshot();
            previewSaves.write(save.toJson());
            previewSaved = save;
            hasPreviewFile = true;
            saveNotice = "";
            return true;
        } catch (RuntimeException error) {
            saveNotice = "Không thể ghi bản lưu platformer.";
            Gdx.app.error("PlatformSave", saveNotice, error);
            return false;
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
            if (previewSaved == null) continueCampaign();
            else {
                previewCanPersist = true;
                openPlatformerRoom(platformerResources().resume(previewSaved), false, previewSaved);
                if (migrationPending) {
                    if (!savePreview()) {
                        openMenu();
                        return;
                    }
                    migrationPending = false;
                }
                JsonValue choice = platformerRoom.committedEnding();
                if (choice != null && previewSaved.scene.equals(assets.manifest().require("campaign").require("ending").getString("scene"))) {
                    startEpilogue(choice, Screen.PLATFORMER_ROOM);
                }
            }
        } else if (screen == Screen.SETTINGS) {
            activateSettings(direction);
        } else if (screen == Screen.PAUSE && selection == 0) {
            show(pauseReturn);
        } else if (screen == Screen.PAUSE && selection == 2) {
            if (pauseReturn == Screen.PLATFORMER_ROOM) {
                if (savePreview()) openMenu();
            }
            else if (saveCampaign()) {
                exploration.stop();
                openMenu();
            }
        } else if (screen == Screen.CONFIRM_EXIT) {
            if (selection == 0) show(dialogReturn);
            else if (dialogReturn != Screen.PAUSE
                || (pauseReturn == Screen.PLATFORMER_ROOM ? savePreview() : saveCampaign())) Gdx.app.exit();
        } else if (screen == Screen.CONFIRM_NEW) {
            if (selection == 0) openMenu();
            else startNewGame();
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
            if (selection == choices.size()) show(routeReturn);
            else if (routeReturn == Screen.PLATFORMER_ROOM) {
                JsonValue route = choices.get(selection);
                if (platformerRoom.canTravel(route)) openChapter(route.getString("target"));
            } else if (exploration.travel(choices.get(selection))) {
                saveCampaign();
                show(Screen.CAMPAIGN);
            }
        } else if (screen == Screen.ENDINGS) {
            if (endingReturn == Screen.PLATFORMER_ROOM) {
                if (selection == choices.size()) {
                    openPlatformerRoom(platformerResources().start("camp"), true, null);
                    savePreview();
                } else if (selection > choices.size()) show(endingReturn);
                else {
                    ending = choices.get(selection);
                    show(Screen.CONFIRM_ENDING);
                }
            } else if (selection == choices.size()) show(endingReturn);
            else {
                JsonValue choice = choices.get(selection);
                exploration.remember(choice.getString("setsFlag"));
                saveCampaign();
                startEpilogue(choice, Screen.CAMPAIGN);
            }
        } else if (screen == Screen.CONFIRM_ENDING) {
            if (selection == 0) show(Screen.ENDINGS);
            else if (platformerRoom.chooseEnding(ending.getString("id"), this::savePreview)) {
                startEpilogue(ending, Screen.PLATFORMER_ROOM);
            }
        } else if (screen == Screen.BOUNTIES) {
            if (selection == choices.size()) show(bountyReturn);
            else {
                bounty = choices.get(selection);
                choices.clear();
                for (JsonValue variant : bounty.require("variants")) choices.add(variant);
                show(Screen.BOUNTY_VARIANTS);
            }
        } else if (screen == Screen.BOUNTY_VARIANTS) {
            if (selection == choices.size()) openBountyBoard();
            else if (bountyReturn == Screen.PLATFORMER_ROOM) {
                BountyRun run = platformerRoom.startBounty(bounty.getString("id"), choices.get(selection).getString("id"));
                if (run != null) {
                    openPlatformerRoom(platformerResources.start(bounty.getString("reuseSceneId")), true, null, run);
                    savePreview();
                }
            } else if (exploration.startBounty(bounty, choices.get(selection))) show(Screen.CAMPAIGN);
        } else if (screen == Screen.BOUNTY_RESULT) {
            show(bountyReturn);
        } else if (screen == Screen.COMPANION) {
            JsonValue responses = companion.require("choices");
            if (selection == responses.size + 1) show(companionReturn);
            else if (selection == responses.size) {
                if (companionReturn == Screen.PLATFORMER_ROOM) {
                    show(companionReturn);
                    openPlatformerInteraction(companionOrigin);
                } else openInteraction(companionOrigin);
            }
            else {
                JsonValue choice = responses.get(selection);
                boolean completed = companionReturn == Screen.PLATFORMER_ROOM
                    ? platformerRoom.completeCompanion(companion, choice, this::savePreview)
                    : exploration.completeCompanion(companion, choice);
                if (completed) {
                    if (companionReturn == Screen.CAMPAIGN) saveCampaign();
                    show(Screen.COMPANION_RESULT);
                    notice = choice.getString("responseVi");
                }
            }
        } else if (screen == Screen.COMPANION_RESULT) {
            show(companionReturn);
        } else if (screen == Screen.CREDITS) {
            finishCredits();
        } else {
            dialogReturn = screen;
            show(selection == (screen == Screen.PAUSE ? 1 : 2) ? Screen.SETTINGS : Screen.CONFIRM_EXIT);
        }
    }

    private void finishCredits() {
        if (endingReturn == Screen.PLATFORMER_ROOM) {
            openPlatformerRoom(platformerResources().start("camp"), true, null);
            if (savePreview()) openMenu();
            else show(Screen.CREDITS);
            return;
        }
        exploration.returnToCamp();
        saveCampaign();
        show(Screen.CAMPAIGN);
    }

    private void startEpilogue(JsonValue choice, Screen from) {
        endingReturn = from;
        ending = choice;
        epilogueQuests.clear();
        for (JsonValue quest : assets.manifest().require("campaign").require("companionQuests")) {
            boolean complete = from == Screen.PLATFORMER_ROOM ? platformerRoom.journal().hasFlag(quest.getString("id"))
                : exploration.companionComplete(quest);
            if (complete) epilogueQuests.add(quest);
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
        BitmapFont storyFont = uiFonts.heading();
        UiFonts.size(storyFont, 1.15f);
        storyFont.setColor(COPPER);
        storyFont.draw(batch, title, 172, 169, WIDTH - 344, Align.center, true);
        UiFonts.size(storyFont, 1);
        storyFont.setColor(IVORY);
        storyFont.draw(batch, caption, 172, 141, WIDTH - 344, Align.center, true);
        menuArt.button(batch, font, next, "Tiếp tục", true, true, next.contains(pointer), false);
        menuArt.frame(batch);
        batch.end();
    }

    private void showDisplayResult(boolean changed) {
        notice = changed ? "" : "Màn hình không hỗ trợ chế độ này.";
        if (!changed && audio != null) audio.play("ui.error");
    }

    private void settingsPage(SettingsPage page) {
        settingsPage = page;
        selection = 0;
        pressed = hovered = -1;
        notice = "";
    }

    private void activateSettings(int direction) {
        if (selection == optionCount() - 1) {
            if (settingsPage == SettingsPage.HOME) show(dialogReturn);
            else settingsPage(SettingsPage.HOME);
            return;
        }
        switch (settingsPage) {
            case HOME:
                if (selection == 2) controls.openEditor();
                else settingsPage(selection == 0 ? SettingsPage.GRAPHICS : selection == 1 ? SettingsPage.AUDIO : SettingsPage.GAMEPLAY);
                break;
            case AUDIO:
                settings.adjust(VOLUME_BUSES[selection], direction);
                break;
            case GRAPHICS:
                if (selection == 0) showDisplayResult(settings.changeResolution(direction));
                else if (selection == 1) showDisplayResult(settings.toggleFullscreen());
                else if (selection == 2) settings.toggleVsync();
                else if (selection == 3) settings.changeFps(direction);
                else if (selection == 4) settings.changeLighting(direction);
                else if (selection == 5) settings.toggleEffects();
                else if (selection == 6) settings.changeShake(direction);
                else settings.toggleFlash();
                if (platformerRoom != null) platformerRoom.applySettings(settings);
                break;
            case GAMEPLAY:
                if (selection == 0) settings.toggleHints();
                else if (selection == 1) settings.changeHudScale(direction);
                else if (selection == 2) settings.toggleSubtitles();
                else if (pauseReturn == Screen.PLATFORMER_ROOM && platformerRoom != null) platformerRoom.replayTutorial();
                else if (exploration != null) exploration.replayTutorial();
                if (platformerRoom != null) platformerRoom.applySettings(settings);
                break;
        }
    }

    private String settingsLabel(int index) {
        if (index == optionCount() - 1) return "Quay lại";
        switch (settingsPage) {
            case HOME: return new String[] {"Đồ họa", "Âm thanh", "Điều khiển", "Gameplay"}[index];
            case AUDIO: return VOLUME_LABELS[index] + "  <  " + settings.percent(VOLUME_BUSES[index]) + "%  >";
            case GAMEPLAY:
                return index == 0 ? "Gợi ý điều khiển · " + onOff(settings.hints())
                    : index == 1 ? "Tỉ lệ HUD · " + Math.round(settings.hudScale() * 100) + "%"
                    : index == 2 ? "Phụ đề · " + onOff(settings.subtitles()) : "Xem lại hướng dẫn";
            default:
                switch (index) {
                    case 0: return "Độ phân giải · " + settings.resolution();
                    case 1: return settings.fullscreen() ? "Toàn màn hình" : "Cửa sổ";
                    case 2: return "VSync · " + (GameSettings.desktop() ? onOff(settings.vsync()) : "Trình duyệt quản lý");
                    case 3: return "Giới hạn FPS · " + (!GameSettings.desktop() ? "Trình duyệt quản lý" : settings.fpsLimit() == 0 ? "Tự do" : settings.fpsLimit());
                    case 4: return "Ánh sáng · " + settings.lighting();
                    case 5: return "VFX · " + onOff(settings.effects());
                    case 6: return "Cường độ rung · " + Math.round(settings.shake() * 100) + "%";
                    default: return "Giảm chớp · " + onOff(settings.reducedFlash());
                }
        }
    }

    private static String onOff(boolean enabled) { return enabled ? "Bật" : "Tắt"; }

    private boolean canExit() {
        return Gdx.app.getType() == Application.ApplicationType.Desktop;
    }

    private void drawMenu() {
        boolean settings = screen == Screen.SETTINGS;
        viewport.apply();
        ScreenUtils.clear(0.04f, 0.035f, 0.03f, 1);
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        menuArt.backdrop(batch);
        if (screen == Screen.MENU) {
            String[] labels = developerMode ? DEVELOPER_OPTIONS : R5_OPTIONS;
            for (int i = 0; i < labels.length; i++) {
                menuArt.button(batch, uiFonts.heading(), i, labels[i], enabledOption(i), selection == i, hovered == i, pressed == i);
            }
            if (!saveNotice.isEmpty()) text(saveNotice, 132, 134, 0.9f, IVORY);
        } else if (controls.open()) controls.draw(batch, font, pixel);
        else drawDialog(settings);
        menuArt.frame(batch);
        batch.end();
    }

    private String travelLabel(JsonValue route) {
        if (routeReturn != Screen.PLATFORMER_ROOM) return exploration.travelLabel(route);
        String scene = route.getString("target");
        int level = assets.manifest().require("campaign").require("gates").require(scene).getInt("minLevel");
        return platformerResources.sceneName(scene) + (platformerRoom.canTravel(route) ? "" : " · Cần cấp " + level);
    }

    private void drawDialog(boolean settings) {
        String title;
        if (settings) title = "Cài đặt";
        else if (screen == Screen.PAUSE) title = "Tạm dừng";
        else if (screen == Screen.CONFIRM_NEW) title = "Ghi đè tiến trình?";
        else if (screen == Screen.ROUTES) title = "Tuyến đường";
        else if (screen == Screen.ENDINGS) title = "Số phận Ember Core";
        else if (screen == Screen.CONFIRM_ENDING) title = "Xác nhận · " + ending.getString("labelVi");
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
            else if (screen == Screen.ROUTES) label = i == choices.size() ? "Quay lại" : travelLabel(choices.get(i));
            else if (screen == Screen.ENDINGS) {
                if (i < choices.size()) label = choices.get(i).getString("labelVi") + (enabledOption(i) ? "" : " · Thiếu vật chứng");
                else label = endingReturn == Screen.PLATFORMER_ROOM && i == choices.size() ? "Về Trại Tro Tàn" : "Quay lại";
            }
            else if (screen == Screen.CONFIRM_ENDING) label = i == 0 ? "Quay lại" : "Xác nhận lựa chọn";
            else if (screen == Screen.CREDITS) label = endingReturn == Screen.PLATFORMER_ROOM ? "Về menu chính" : "Về Trại Tro Tàn";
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

    private void text(String value, int x, int y, float scale, Color color) {
        UiFonts.size(font, scale);
        font.setColor(color);
        font.draw(batch, value, x, y);
    }

    @Override
    public void dispose() {
        if (exploration != null) exploration.dispose();
        if (developerRoom != null) developerRoom.dispose();
        if (platformerRoom != null) platformerRoom.dispose();
        if (platformerResources != null) platformerResources.dispose();
        if (audio != null) audio.dispose();
        if (assets != null) assets.dispose();
        pixel.dispose();
        uiFonts.dispose();
        batch.dispose();
    }
}
