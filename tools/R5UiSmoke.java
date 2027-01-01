import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.viewport.Viewport;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.audio.R5Audio.Bus;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.scene.Exploration;
import gearsmith.game.scene.ExplorationView;
import gearsmith.game.ui.GameSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Paths;
import java.util.UUID;

public final class R5UiSmoke extends ApplicationAdapter {
    private final DesktopSaveStore saves = new DesktopSaveStore(Paths.get("build", "r5-check", UUID.randomUUID() + ".json"));
    private GearsmithGame game = new GearsmithGame(false, null, saves);
    private final String screenshots;
    private final int heroIndex;
    private final boolean chapter;
    private final boolean campaign;
    private final boolean tutorial;
    private final boolean liveEntry;
    private final boolean dodgePreview, dodgeBefore;
    private int phase;
    private int heroSteps;
    private int key = -1;
    private int held = -1;
    private boolean tap, chargingMouse;
    private Vector2 pointerClick;
    private float pauseX, pauseY;
    private long start;
    private long waitForShot;
    private String storedItem;
    private int originalQuantity;
    private String preEnding;
    private int otherEnding;
    private float dodgeStartX, dodgeStartY, dodgeStartStamina;
    private float walkPixelsPerSecond;
    private boolean dodgeCaptured;
    private boolean dodgeCooldownCaptured;

    private R5UiSmoke(String screenshots, int heroIndex, String mode) {
        this.screenshots = screenshots;
        this.heroIndex = heroIndex;
        campaign = "--campaign".equals(mode);
        tutorial = "--tutorial".equals(mode);
        liveEntry = "--live-entry".equals(mode);
        dodgeBefore = "--dodge-before".equals(mode);
        dodgePreview = dodgeBefore || "--dodge".equals(mode);
        chapter = campaign || "--chapter".equals(mode);
    }

    public static void main(String[] args) {
        int width = args.length == 0 ? 960 : Integer.parseInt(args[0]);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(120);
        config.setPreferencesConfig("build/r5-check/prefs/" + UUID.randomUUID() + "/", Files.FileType.Local);
        new Lwjgl3Application(new R5UiSmoke(args.length > 1 ? args[1] : null, args.length > 2 ? Integer.parseInt(args[2]) : 0,
            args.length > 3 ? args[3] : ""), config);
    }

    @Override
    public void create() {
        if (Boolean.getBoolean("ironbound.textureAudit")) Gdx.app.setLogLevel(com.badlogic.gdx.Application.LOG_DEBUG);
        game.create();
        Input input = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> {
                if (method.getName().equals("isKeyJustPressed")) return (int) args[0] == key;
                if (method.getName().equals("isKeyPressed")) return (int) args[0] == held || ((int) args[0] == Input.Keys.D && phase == 17);
                if (method.getName().equals("isButtonJustPressed")) return (int) args[0] == Input.Buttons.LEFT && (tap || pointerClick != null);
                if (method.getName().equals("isButtonPressed")) return (int) args[0] == Input.Buttons.LEFT && chargingMouse;
                if (pointerClick != null && method.getName().equals("getX")) return (int) pointerClick.x;
                if (pointerClick != null && method.getName().equals("getY")) return Gdx.graphics.getHeight() - (int) pointerClick.y;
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
        require(System.nanoTime() - start < (campaign || liveEntry ? 90_000_000_000L : 22_000_000_000L), "timeout at " + phase);
        game.render();
        key = -1;
        tap = false;
        pointerClick = null;
        if (phase >= 67 && campaign && "MEMORY".equals(field(game, "screen").toString())) {
            key = Input.Keys.SPACE;
            return;
        }
        switch (phase++) {
            case 0: capture("menu"); key = Input.Keys.F2; break;
            case 1: screen("MENU"); key = Input.Keys.DOWN; break;
            case 2: key = Input.Keys.ENTER; break;
            case 3: screen("MENU"); key = Input.Keys.DOWN; break;
            case 4: key = Input.Keys.ENTER; break;
            case 5: screen("SETTINGS"); key = Input.Keys.DOWN; phase = 500; break;
            case 500: key = Input.Keys.ENTER; break;
            case 501: key = Input.Keys.LEFT; phase = 6; break;
            case 6:
                require(new GameSettings().percent(Bus.MASTER) == 90, "master volume persists");
                capture("settings");
                key = Input.Keys.DOWN;
                break;
            case 7: key = Input.Keys.LEFT; break;
            case 8:
                GameSettings fresh = new GameSettings();
                require(fresh.percent(Bus.MUSIC) == 90, "music volume persists");
                require(Math.abs(fresh.gain(Bus.MUSIC) - 0.81f) < 0.0001f, "master and music gains combine");
                require(fresh.percent(Bus.AMBIENCE) == 100, "ambience is independent of music");
                key = Input.Keys.ESCAPE;
                phase = 502;
                break;
            case 502: key = Input.Keys.ESCAPE; phase = 9; break;
            case 9: screen("MENU"); key = Input.Keys.ENTER; break;
            case 10:
                screen("INTRO");
                if (!shotReady()) { phase--; break; }
                capture("intro");
                key = Input.Keys.SPACE;
                break;
            case 11:
                screen("CLASS_SELECTION");
                if (heroSteps < heroIndex) {
                    heroSteps++;
                    key = Input.Keys.RIGHT;
                    phase--;
                } else {
                    capture("class-selection");
                    key = Input.Keys.ENTER;
                }
                break;
            case 12:
                screen("AWAKENING");
                if (!shotReady()) { phase--; break; }
                capture("awakening");
                key = Input.Keys.SPACE;
                break;
            case 13: screen("CAMPAIGN"); break;
            case 14:
                require(scene().combat.maxHealth() == new int[] {110, 122, 95, 102}[heroIndex], "selected hero stats reached gameplay");
                capture("camp");
                if (dodgePreview) { phase = 200; break; }
                if (tutorial) { phase = 150; break; }
                key = Input.Keys.ESCAPE;
                break;
            case 15:
                screen("PAUSE");
                capture("pause");
                pauseX = scene().x;
                pauseY = scene().y;
                break;
            case 16: break;
            case 17:
                require(scene().x == pauseX && scene().y == pauseY, "movement is suspended while paused");
                key = Input.Keys.ESCAPE;
                break;
            case 18: screen("CAMPAIGN"); key = Input.Keys.ESCAPE; break;
            case 19: screen("PAUSE"); key = Input.Keys.UP; break;
            case 20: key = Input.Keys.ENTER; break;
            case 21: screen("CONFIRM_EXIT"); key = Input.Keys.ESCAPE; break;
            case 22:
                screen("PAUSE");
                key = Input.Keys.ESCAPE;
                break;
            case 23:
                screen("CAMPAIGN");
                scene().x = 136;
                scene().y = 260;
                key = Input.Keys.F;
                break;
            case 24:
                require(scene().questStarted(), "blacksmith starts the canonical quest");
                scene().x = 574;
                scene().y = 242;
                key = Input.Keys.F;
                break;
            case 25:
                require(scene().inDungeon(), "active class reaches the dungeon");
                capture("dungeon");
                if (liveEntry) { phase = 180; break; }
                if (chapter) { phase = 40; break; }
                scene().x = 352;
                scene().y = 295;
                scene().combat.restorePools(1, scene().combat.ammunition());
                break;
            case 26:
                if (!"DEATH".equals(field(game, "screen").toString())) { phase--; break; }
                CampaignSave defeated = CampaignSave.parse(saves.read());
                require(defeated.health == 0 && defeated.gold == 27 && defeated.deathLoss == 3, "one 10% death debit was saved");
                capture("death");
                game.dispose();
                game = new GearsmithGame(false, null, saves);
                game.create();
                game.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
                key = Input.Keys.DOWN;
                break;
            case 27: screen("MENU"); key = Input.Keys.ENTER; break;
            case 28:
                screen("DEATH");
                require(scene().questStarted() && scene().combat.health() == 0, "Continue restores class, quest and pending death");
                key = Input.Keys.ENTER;
                break;
            case 29:
                screen("CAMPAIGN");
                CampaignSave revived = CampaignSave.parse(saves.read());
                require(revived.health == scene().combat.maxHealth() && revived.gold == 27 && revived.deathLoss == 0
                    && scene().room.id.equals("camp"), "respawn uses safe checkpoint and retains the debit");
                key = Input.Keys.ESCAPE;
                break;
            case 30: screen("PAUSE"); key = Input.Keys.DOWN; break;
            case 31: key = Input.Keys.DOWN; break;
            case 32: key = Input.Keys.ENTER; break;
            case 33: screen("MENU"); key = Input.Keys.ENTER; break;
            case 34: screen("CONFIRM_NEW"); key = Input.Keys.ESCAPE; break;
            case 35:
                screen("MENU");
                require(CampaignSave.parse(saves.read()).gold == 27, "canceling a new campaign preserves the old file");
                System.out.println("PASS: R5 class " + heroIndex + ", opening, settings, pause, atomic save, Continue and respawn");
                Gdx.app.exit();
                break;
            case 40:
                if (strikeRemaining()) { phase--; break; }
                require(scene().progression.experience() == 54, "three entry kills award XP once");
                interactAt(612, 265);
                break;
            case 41:
                require(scene().room.id.equals("holding_hall") && scene().combat.rats().length == 2, "entry clear opens holding hall");
                capture("holding-hall");
                interactAt(192, 250);
                break;
            case 42: interactAt(320, 220); break;
            case 43:
                require(scene().room.id.equals("secret_vault"), "lever opens secret vault");
                capture("secret-vault");
                interactAt(400, 272);
                break;
            case 44: interactAt(488, 280); break;
            case 45: interactAt(20, 287); break;
            case 46:
                require(scene().room.id.equals("holding_hall"), "secret vault returns to hall");
                interactAt(514, 254);
                break;
            case 47:
                if (strikeRemaining()) { phase--; break; }
                interactAt(612, 265);
                break;
            case 48:
                require(scene().room.id.equals("jailer_arena") && scene().combat.rats()[0].maxHealth == 330,
                    "hall clear and key unlock the canonical Jailer");
                capture("jailer");
                break;
            case 49:
                if (strikeRemaining()) { phase--; break; }
                interactAt(470, 278);
                break;
            case 50:
                screen("MEMORY");
                if (!shotReady()) { phase--; break; }
                capture("memory-1");
                key = Input.Keys.SPACE;
                break;
            case 51:
                screen("CAMPAIGN");
                require(scene().progression.experience() == 382, "Chapter I combat and lore awards pay once");
                interactAt(612, 265);
                break;
            case 52:
                require(scene().room.id.equals("camp"), "Chapter I returns to Ashen Camp");
                CampaignSave chapterSave = CampaignSave.parse(saves.read());
                require(java.util.Arrays.asList(chapterSave.flags).contains("memory_1_seen"), "memory completion is saved");
                require(java.util.Arrays.asList(chapterSave.flags).contains("crest_collected"), "optional lore remains saved");
                interactWith("talk_guard");
                break;
            case 53:
                screen("ROUTES");
                key = Input.Keys.ENTER;
                break;
            case 54:
                screen("ROUTES");
                require(scene().room.id.equals("camp"), "chapter gate cannot be bypassed below level five");
                key = Input.Keys.ESCAPE;
                break;
            case 55: interactWith("open_quest_log"); break;
            case 56: screen("BOUNTIES"); key = Input.Keys.ENTER; break;
            case 57: screen("BOUNTY_VARIANTS"); key = Input.Keys.ENTER; break;
            case 58:
                if ("BOUNTY_RESULT".equals(field(game, "screen").toString())) break;
                if (strikeRemaining()) { phase--; break; }
                phase--;
                break;
            case 59:
                screen("BOUNTY_RESULT");
                CampaignSave paid = CampaignSave.parse(saves.read());
                require(paid.experience == 594 && paid.gold == 105 && paid.items.get("scrap") == 13,
                    "two bounty waves award exactly 212 XP, ten coins and one scrap alongside first-clear rewards");
                key = Input.Keys.ENTER;
                break;
            case 60: key = Input.Keys.TAB; break;
            case 61: screen("INVENTORY"); capture("inventory"); key = Input.Keys.ESCAPE; break;
            case 62: interactWith("open_forge"); break;
            case 63:
                screen("FORGE");
                if (!shotReady()) { phase--; break; }
                capture("forge");
                key = Input.Keys.ESCAPE;
                break;
            case 64: interactWith("talk_guard"); break;
            case 65: screen("ROUTES"); key = Input.Keys.ENTER; break;
            case 66:
                require(scene().room.id.equals("forest_entry"), "bounty level gain and Chapter I flag unlock the forest");
                capture("forest-entry");
                System.out.println("PASS: Chapter I route, memory, lore, one-time XP, bounty waves and Chapter II gate (controlled enemy HP)");
                if (!campaign) Gdx.app.exit();
                break;
            case 67: clearAndInteract("clear_roots"); break;
            case 68: exitRight(); break;
            case 69: room("forest_relay_path"); clearAndInteract("activate_relay"); break;
            case 70: interactWith("collect_relay_record"); break;
            case 71: interactWith("open_greenhouse_route"); break;
            case 72: interactAt(320, 214); break;
            case 73: room("forest_glasshouse"); clearAndInteract("activate_glasshouse_relay"); break;
            case 74: interactWith("collect_glasshouse_earth_rune"); break;
            case 75: interactWith("collect_glasshouse_spring"); break;
            case 76: exitLeft(); break;
            case 77: room("forest_relay_path"); exitRight(); break;
            case 78: room("forest_boss"); clearAndInteract("collect_core_coordinates"); break;
            case 79: flag("memory_2_seen"); exitRight(); break;
            case 80: room("camp"); interactWith("talk_guard"); break;
            case 81: screen("COMPANION"); key = Input.Keys.ENTER; break;
            case 82: screen("COMPANION_RESULT"); key = Input.Keys.ENTER; break;
            case 83:
                require(CampaignSave.parse(saves.read()).items.get("earth_rune") == 1, "glasshouse rune is awarded");
                raiseExperienceTo(1620);
                interactWith("talk_guard");
                break;
            case 84: screen("ROUTES"); key = Input.Keys.DOWN; break;
            case 85: key = Input.Keys.ENTER; break;
            case 86: room("mine_entry"); clearAndExitRight(); break;
            case 87: room("mine_pressure_hall"); clearAndInteract("regulate_pressure"); break;
            case 88: interactWith("collect_mine_memory"); break;
            case 89: interactWith("open_cooling_route"); break;
            case 90: interactAt(338, 214); break;
            case 91: room("mine_cooling_station"); clearAndInteract("restore_coolant_flow"); break;
            case 92: interactWith("collect_cooling_ice_rune"); break;
            case 93: interactWith("collect_cooling_repair_kit"); break;
            case 94: exitLeft(); break;
            case 95: room("mine_pressure_hall"); exitRight(); break;
            case 96: room("mine_boss"); clearAndInteract("collect_energy_key"); break;
            case 97: flag("memory_3_seen"); exitRight(); break;
            case 98: room("camp"); interactWith("talk_merchant"); break;
            case 99: screen("COMPANION"); key = Input.Keys.ENTER; break;
            case 100: screen("COMPANION_RESULT"); key = Input.Keys.ENTER; break;
            case 101: raiseExperienceTo(3270); interactWith("talk_archivist"); break;
            case 102: screen("ROUTES"); key = Input.Keys.ENTER; break;
            case 103: room("city_street"); clearAndInteract("collect_city_record"); break;
            case 104: exitRight(); break;
            case 105: room("city_workshop"); clearAndInteract("activate_memory_console"); break;
            case 106: exitRight(); break;
            case 107: room("memory_archive"); clearAndInteract("activate_memory_pod"); break;
            case 108: interactWith("decode_full_memory"); break;
            case 109: interactWith("project_memory"); break;
            case 110: flag("smith_identity_revealed"); exitRight(); break;
            case 111: room("camp"); interactWith("open_forge"); break;
            case 112: screen("COMPANION"); key = Input.Keys.ENTER; break;
            case 113: screen("COMPANION_RESULT"); key = Input.Keys.ENTER; break;
            case 114: raiseExperienceTo(4875); interactWith("talk_archivist"); break;
            case 115: screen("ROUTES"); key = Input.Keys.DOWN; break;
            case 116: key = Input.Keys.ENTER; break;
            case 117: room("last_forge_entry"); clearAndInteract("unlock_forge_approach"); break;
            case 118: exitRight(); break;
            case 119: room("last_forge_defense"); clearAndInteract("disable_defense_relay"); break;
            case 120: exitRight(); break;
            case 121: screen("BOUNTIES"); room("last_forge_defense"); key = Input.Keys.ESCAPE; break;
            case 122: raiseExperienceTo(6120); exitRight(); break;
            case 123: room("ember_core_arena"); flag("guardian_dialogue_seen"); clearAndInteract("choose_ember_fate"); break;
            case 124:
                screen("ENDINGS");
                require(((java.util.List<?>) field(game, "choices")).size() == 3, "all lore unlocks all endings");
                preEnding = saves.read();
                key = Input.Keys.DOWN;
                break;
            case 125: key = Input.Keys.DOWN; break;
            case 126: key = Input.Keys.ENTER; break;
            case 127:
                screen("EPILOGUE");
                flag("ending_rebirth");
                require(((java.util.List<?>) field(game, "epilogueQuests")).size() == 3, "three completed quests have epilogues");
                require(!hasFlag("ending_destroy") && !hasFlag("ending_restore"), "ending is exclusive");
                restartAtMenu();
                key = Input.Keys.DOWN;
                break;
            case 128: screen("MENU"); key = Input.Keys.ENTER; break;
            case 129: screen("EPILOGUE"); key = Input.Keys.ENTER; break;
            case 130: case 131: case 132:
                screen("EPILOGUE");
                require((int) field(game, "epiloguePage") == phase - 130, "epilogue advances one page");
                key = Input.Keys.ENTER;
                break;
            case 133: screen("CREDITS"); key = Input.Keys.ENTER; break;
            case 134:
                screen("CAMPAIGN");
                room("camp");
                require(CampaignSave.parse(saves.read()).checkpoint.equals("camp"), "credits save the camp checkpoint");
                flag("ending_rebirth");
                key = Input.Keys.J;
                break;
            case 135: screen("JOURNAL"); capture("journal"); key = Input.Keys.M; break;
            case 136:
                screen("JOURNAL");
                require((boolean) field(field(game, "journal"), "map"), "M opens the map tab");
                require(java.util.Arrays.asList(CampaignSave.parse(saves.read()).claimed).contains("visit/ember_core_arena"),
                    "visited areas survive the checkpoint save and reload");
                capture("map");
                key = Input.Keys.ESCAPE;
                break;
            case 137:
                screen("CAMPAIGN");
                interactWith("open_storage");
                break;
            case 138:
                screen("INVENTORY");
                if (!selectStorableItem()) { phase--; break; }
                key = Input.Keys.ENTER;
                break;
            case 139:
                require(view().storage().get(storedItem) == 1 && view().items().getOrDefault(storedItem, 0) == originalQuantity - 1,
                    "deposit conserves quantity");
                restartAtMenu();
                key = Input.Keys.DOWN;
                break;
            case 140: screen("MENU"); key = Input.Keys.ENTER; break;
            case 141: screen("CAMPAIGN"); interactWith("open_storage"); break;
            case 142:
                screen("INVENTORY");
                Rectangle storageTab = (Rectangle) field(field(game, "inventory"), "tab");
                Viewport viewport = (Viewport) field(game, "viewport");
                pointerClick = viewport.project(storageTab.getCenter(new Vector2()));
                break;
            case 143:
                require(view().storage().get(storedItem) == 1, "storage persists across Continue");
                capture("storage");
                key = Input.Keys.ENTER;
                break;
            case 144:
                require(!view().storage().containsKey(storedItem) && view().items().get(storedItem) == originalQuantity,
                    "withdraw conserves quantity");
                System.out.println("PASS: journal, map and camp storage preserve discoveries and item quantities");
                verifyConsumables();
                verifyEmberEffects();
                phase = 170;
                break;
            case 150:
                held = Input.Keys.D;
                if (scene().x < 83) phase--;
                break;
            case 151:
                held = Input.Keys.W;
                if (scene().y > 291) phase--;
                break;
            case 152:
                require(lesson("PRIMARY"), "moving in depth and across opens safe target practice");
                held = Input.Keys.D;
                scene().x = 144;
                scene().y = 324;
                break;
            case 153: held = -1; tap = true; break;
            case 154:
                if (!lesson("SECONDARY") || scene().combat.actionLocked()) { phase--; break; }
                tap = chargingMouse = true;
                break;
            case 155:
                if (!scene().combat.charging()) { phase--; break; }
                if (scene().combat.chargeTime() < 0.80f) { phase--; break; }
                chargingMouse = false;
                break;
            case 156:
                if (!lesson("DODGE") || scene().combat.actionLocked()) { phase--; break; }
                float warning = (float) field(field(view(), "tutorial"), "warning");
                if (warning <= 0 || warning > 0.26f) { phase--; break; }
                key = Input.Keys.SHIFT_LEFT;
                break;
            case 157:
                if (!lesson("DEFENSE")) {
                    if (scene().dodge.active()) phase--;
                    else {
                        scene().x = 144;
                        phase = 156;
                    }
                    break;
                }
                if (scene().dodge.active()) { phase--; break; }
                if (scene().x > 150) { held = Input.Keys.A; phase--; break; }
                if (scene().x < 138) { held = Input.Keys.D; phase--; break; }
                held = Input.Keys.SHIFT_LEFT;
                break;
            case 158:
                if (!lesson("INVENTORY")) { phase--; break; }
                held = -1;
                key = Input.Keys.TAB;
                break;
            case 159: screen("INVENTORY"); break;
            case 160:
                if (!lesson("FORGE")) { key = Input.Keys.RIGHT; phase--; break; }
                key = Input.Keys.ESCAPE;
                break;
            case 161: interactWith("open_forge"); break;
            case 162:
                screen("FORGE");
                require(lesson("INTERACT"), "forge preview completes lesson without paying a cost");
                CampaignSave trained = CampaignSave.parse(saves.read());
                require(trained.experience == 0 && trained.gold == 30 && trained.health == scene().combat.maxHealth(),
                    "training does not award XP, alter health, or consume gold");
                System.out.println("PASS: safe movement, target hit, charge, timed dodge, guard and first inventory/forge preview");
                Gdx.app.exit();
                break;
            case 170:
                JsonValue copy = new JsonReader().parse(preEnding);
                JsonValue flags = copy.require("flags");
                for (int i = 0; i < flags.size; i++) {
                    if ("city_record_collected".equals(flags.getString(i))) { flags.remove(i); break; }
                }
                saves.write(copy.toJson(JsonWriter.OutputType.json));
                restartAtMenu();
                key = Input.Keys.DOWN;
                break;
            case 171: screen("MENU"); key = Input.Keys.ENTER; break;
            case 172: screen("CAMPAIGN"); room("ember_core_arena"); interactWith("choose_ember_fate"); break;
            case 173:
                screen("ENDINGS");
                require(((java.util.List<?>) field(game, "choices")).size() == 2, "a missing record locks Rebirth");
                if (otherEnding == 0) { key = Input.Keys.ENTER; phase = 175; }
                else key = Input.Keys.DOWN;
                break;
            case 174: key = Input.Keys.ENTER; break;
            case 175:
                screen("EPILOGUE");
                flag(otherEnding == 0 ? "ending_destroy" : "ending_restore");
                require(!hasFlag("ending_rebirth") && !(hasFlag("ending_destroy") && hasFlag("ending_restore")),
                    "alternate ending remains exclusive");
                require(((java.util.List<?>) field(game, "epilogueQuests")).size() == 3, "other endings have canon epilogues");
                if (otherEnding == 0) {
                    otherEnding = 1;
                    phase = 170;
                } else {
                    System.out.println("PASS: Chapters II–V, optional rooms and companion quests, level 18 gate, cinematics, all endings, missing-lore gate, epilogues, Continue and credits (controlled enemy HP and XP)");
                    verifyInvalidContinue();
                    Gdx.app.exit();
                }
                break;
            default: break;
            case 180:
                require(!view().dead(), "Smith survives the official opening fight");
                if (scene().combat.cleared()) {
                    require(scene().progression.experience() == 54, "three official rat rewards");
                    capture("entry-clear-official");
                    System.out.println("PASS: actual keyboard combat against three rats at authored HP/XP; HP remaining " + scene().combat.health());
                    Gdx.app.exit();
                } else {
                    fightOpeningRats();
                    phase--;
                }
                break;
            case 200:
                scene().x = 202;
                scene().y = 300;
                for (int i = 0; i < 12; i++) scene().step(1f / 120, 1, 0, false);
                walkPixelsPerSecond = (scene().x - 202) * 10;
                require(walkPixelsPerSecond > 100, "walk speed sampled on open floor");
                scene().x = 202;
                held = Input.Keys.D;
                break;
            case 201:
                if (scene().x <= 203) { phase--; break; }
                require(!scene().dodge.active(), "preview begins before dodge");
                dodgeStartX = scene().x;
                dodgeStartY = scene().y;
                dodgeStartStamina = scene().dodge.stamina();
                capture("before-space");
                held = -1;
                key = Input.Keys.SPACE;
                break;
            case 202:
                if (scene().dodge.active()) {
                    if (!dodgeCaptured && scene().dodge.elapsed() >= 0.10f) {
                        float burst = scene().x - dodgeStartX;
                        float dodgeBurstRatio = burst / (walkPixelsPerSecond * scene().dodge.elapsed());
                        require(dodgeBefore ? dodgeBurstRatio < 3 : dodgeBurstRatio >= 5 && burst >= 74,
                            "initial dash speed relative to walking: " + dodgeBurstRatio);
                        System.out.printf("Space at %.0f ms: %.1f px vs %.1f px walking (%.1fx)%n", scene().dodge.elapsed() * 1000,
                            burst, walkPixelsPerSecond * scene().dodge.elapsed(), dodgeBurstRatio);
                        capture("during-space");
                        dodgeCaptured = true;
                    }
                    phase--;
                    break;
                }
                if (scene().x == dodgeStartX) { phase--; break; }
                float distance = scene().x - dodgeStartX;
                float expected = dodgeBefore ? 92 : 128;
                require(Math.abs(distance - expected) < 0.2f && scene().y == dodgeStartY,
                    "Space travels expected distance: " + distance);
                require(Math.abs(scene().dodge.stamina() - (dodgeStartStamina - 20)) < 0.01f,
                    "Space spends 20 stamina once");
                require(dodgeCaptured, "actual mid-dodge frame captured");
                capture("after-space");
                if (dodgeBefore) {
                    System.out.println("PASS: previous dodge travelled " + distance + " px");
                    Gdx.app.exit();
                } else {
                    key = Input.Keys.SPACE;
                }
                break;
            case 203:
                require(!scene().dodge.active(), "repeated Space is blocked during cooldown");
                if (!dodgeCooldownCaptured) {
                    capture("dodge-cooldown");
                    dodgeCooldownCaptured = true;
                }
                if (scene().dodge.stamina() < 98) { phase--; break; }
                held = Input.Keys.W;
                dodgeStartY = scene().y;
                break;
            case 204:
                if (scene().y >= dodgeStartY) { phase--; break; }
                held = -1;
                dodgeStartX = scene().x;
                dodgeStartY = scene().y;
                key = Input.Keys.SPACE;
                break;
            case 205:
                if (scene().dodge.active() || scene().x == dodgeStartX) { phase--; break; }
                require(Math.abs(scene().x - dodgeStartX - 128) < 0.2f && scene().y == dodgeStartY,
                    "Space after walking up defaults to facing, not the prior depth direction");
                break;
            case 206:
                if (scene().dodge.stamina() < 98) { phase--; break; }
                scene().x = 510;
                scene().y = 300;
                held = Input.Keys.A;
                key = Input.Keys.SPACE;
                break;
            case 207:
                held = -1;
                if (scene().dodge.active() || scene().x == 510) { phase--; break; }
                require(Math.abs(scene().x - 382) < 0.2f, "held direction makes Space glide left");
                break;
            case 208:
                if (scene().dodge.stamina() < 98) { phase--; break; }
                scene().x = 305;
                scene().y = 310;
                held = Input.Keys.D;
                key = Input.Keys.SPACE;
                break;
            case 209:
                held = -1;
                if (scene().dodge.active() || scene().x == 305) { phase--; break; }
                require(scene().x < 309, "fast dash cannot tunnel through the campfire footbox");
                break;
            case 210:
                if (scene().dodge.stamina() < 98) { phase--; break; }
                scene().x = 622;
                key = Input.Keys.SPACE;
                break;
            case 211:
                if (scene().dodge.active() || scene().x == 622) { phase--; break; }
                require(scene().x <= 624 && field(view(), "dodgeNotice").toString().startsWith("Vướng vật cản"),
                    "wall stops the dash and reports the obstruction");
                capture("dodge-wall");
                System.out.println("PASS: 128 px dodge, initial speed, visuals, stamina, cooldown, direction and collisions");
                Gdx.app.exit();
                break;
        }
    }

    private void verifyInvalidContinue() {
        JsonValue bad = new JsonReader().parse(saves.read());
        JsonValue gear = bad.require("gear");
        gear.remove("storage");
        gear.addChild("storage", new JsonValue(JsonValue.ValueType.array));
        String corrupt = bad.toJson(JsonWriter.OutputType.json);
        saves.write(corrupt);
        restartAtMenu();
        screen("MENU");
        require(field(game, "saved") == null && Boolean.TRUE.equals(field(game, "hasSaveFile")),
            "invalid gear prevents Continue but the app still recognizes the existing save");
        require(corrupt.equals(saves.read()), "rejected save was not rewritten");
        System.out.println("PASS: Continue rejects malformed gear and preserves the saved file");
    }

    private void fightOpeningRats() {
        held = -1;
        Exploration state = scene();
        if (state.combat.actionLocked()) return;
        gearsmith.game.combat.DungeonEncounter.Rat target = null;
        float nearest = Float.MAX_VALUE;
        for (gearsmith.game.combat.DungeonEncounter.Rat rat : state.combat.rats()) {
            if (rat.hp <= 0) continue;
            float dx = rat.x - state.x, dy = rat.y - state.y;
            float distance = dx * dx + dy * dy;
            if (distance < nearest) { nearest = distance; target = rat; }
        }
        if (target == null) return;
        float dx = target.x - state.x, dy = target.y - state.y;
        float forward = dx * (float) field(state, "aimX") + dy * (float) field(state, "aimY");
        if (nearest < 38 * 38 && forward >= 0) tap = true;
        else if (Math.abs(dx) > Math.abs(dy)) held = dx > 0 ? Input.Keys.D : Input.Keys.A;
        else held = dy > 0 ? Input.Keys.S : Input.Keys.W;
    }

    private void verifyConsumables() {
        JsonValue catalog = ((R5Assets) field(game, "assets")).manifest().require("campaign").require("items");
        JsonValue weapon = catalog.require(view().equippedWeapon());
        GearLedger.Item condition = view().condition(weapon);
        int kits = view().items().get("repair_kit");
        condition.durability = GearLedger.maxDurability(weapon);
        require(!view().fieldRepair(weapon) && view().items().get("repair_kit") == kits, "full durability rejects repair");
        condition.durability = 1;
        require(view().fieldRepair(weapon) && condition.durability == 21, "field kit repairs 20 durability");
        require(view().items().getOrDefault("repair_kit", 0) == kits - 1, "one field kit is spent");
        require(view().buy(catalog.require("energy_potion")), "tonic can be bought from the camp stock");
        int tonics = view().items().get("energy_potion");
        GearLedger ledger = (GearLedger) field(view(), "gear");
        setTestEmber(0);
        require(!view().requestConsumable("energy_potion"), "field repair shares the two-second consumable cooldown");
        ledger.advance(2);
        setTestEmber(scene().emberMax());
        require(!view().requestConsumable("energy_potion"), "full Ember rejects use");
        setTestEmber(0);
        require(view().requestConsumable("energy_potion") && scene().ember() == 30, "tonic restores canonical Ember");
        require(view().items().getOrDefault("energy_potion", 0) == tonics - 1, "one tonic is spent");
        CampaignSave committed = CampaignSave.parse(view().snapshot().toJson());
        GearLedger decoded = new GearLedger(new JsonValue(JsonValue.ValueType.object), weapon.name);
        decoded.restore(committed.gear);
        require(decoded.itemCooldown("energy_potion") == 3 && decoded.itemCooldown("consumable.shared") == 2,
            "saved tonic cooldowns are unchanged");
        require(committed.items.getOrDefault("energy_potion", 0) == tonics - 1
            && decoded.item(weapon).durability == 21, "spent tonic and repaired equipment survive serialization");
        int flasks = view().items().getOrDefault("health_potion", 0);
        if (flasks == 0) {
            require(view().buy(catalog.require("health_potion")), "camp stocks a health flask");
            flasks = 1;
        }
        ledger.advance(2);
        scene().combat.restorePools(1, scene().combat.ammunition());
        require(view().requestConsumable("health_potion") && scene().combat.health() == 36
            && view().items().getOrDefault("health_potion", 0) == flasks - 1, "health flask restores 35 once");
        ledger.advance(5);
        if (!view().items().containsKey("repair_kit")) require(view().buy(catalog.require("repair_kit")), "camp stocks repair kits");
        require(!view().canUseConsumable("repair_kit"), "health consumables share six seconds even across types");
        System.out.println("PASS: repair, Ember and health flasks, shared cooldowns, and committed save data");
    }

    private void verifyEmberEffects() {
        CampaignSave before = view().snapshot();
        JsonValue campaign = ((R5Assets) field(game, "assets")).manifest().require("campaign");
        JsonValue pendant = campaign.require("items").require("ember_pendant");
        JsonValue crystal = campaign.require("items").require("memory_crystal");
        try {
            java.lang.reflect.Method grant = ExplorationView.class.getDeclaredMethod("grantItem", String.class, int.class);
            java.lang.reflect.Method event = ExplorationView.class.getDeclaredMethod("restoreEmberFromGear", String.class);
            grant.setAccessible(true);
            event.setAccessible(true);
            grant.invoke(view(), pendant.name, 1);
            require(view().equip(pendant), "fixture equips the Ember Pendant under its boss gate");
            setTestEmber(0);
            for (int i = 0; i < 4; i++) event.invoke(view(), "on_successful_parry");
            require(view().emberEffectDescription(pendant.name, "warmth_reserve").contains("???") && scene().ember() == 0,
                "pendant does not disclose or proc before the fifth valid event");
            event.invoke(view(), "on_successful_parry");
            require(view().emberEffectDescription(pendant.name, "warmth_reserve").contains("6 Ember") && scene().ember() == 0,
                "fifth event reveals without proccing mid-event");
            event.invoke(view(), "on_successful_parry");
            event.invoke(view(), "on_successful_parry");
            require(scene().ember() == 6, "Warmth Reserve restores six Ember once before cooldown");
            CampaignSave revealed = CampaignSave.parse(view().snapshot().toJson());
            GearLedger decoded = new GearLedger(campaign.require("startingEquipped"), view().equippedWeapon());
            decoded.restore(revealed.gear);
            require(decoded.effectCount(pendant.name, "parries_with_ember_pendant") == 5
                && decoded.itemCooldown("warmth_reserve") == 5, "discovery counter and cooldown reload");
            grant.invoke(view(), crystal.name, 1);
            if (!crystal.name.equals(view().equipped("accessory"))) require(view().equip(crystal), "fixture equips memory item");
            setTestEmber(0);
            event.invoke(view(), "on_rune_cast");
            event.invoke(view(), "on_rune_cast");
            require(scene().ember() == 8, "Memory Echo after story reveal restores Ember once per cooldown");
            view().condition(crystal).durability = 0;
            ((GearLedger) field(view(), "gear")).advance(12);
            event.invoke(view(), "on_rune_cast");
            require(scene().ember() == 8, "broken gear never procs");
            System.out.println("PASS: hidden Ember effect gates, persistence, cooldown, and broken gear");
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        } finally {
            view().restoreEconomy(before);
            setTestEmber(before.skillPools[0]);
        }
    }
    private void setTestEmber(float value) {
        ClassActions skills = (ClassActions) field(scene(), "classActions");
        float[] pools = skills.snapshot();
        pools[0] = value;
        skills.restore(pools);
    }

    private boolean lesson(String name) {
        return name.equals(field(field(view(), "tutorial"), "lesson").toString());
    }

    private ExplorationView view() {
        return (ExplorationView) field(game, "exploration");
    }

    private boolean selectStorableItem() {
        Object inventory = field(game, "inventory");
        int index = (int) field(inventory, "choice");
        java.util.List<?> visible = (java.util.List<?>) field(inventory, "visible");
        JsonValue item = (JsonValue) visible.get(index);
        if (!view().canStore(item)) {
            require(index < visible.size() - 1, "test has a storable material");
            key = Input.Keys.RIGHT;
            return false;
        }
        storedItem = item.name;
        originalQuantity = view().items().get(storedItem);
        return true;
    }

    private void room(String expected) {
        require(expected.equals(scene().room.id), "expected room " + expected + ", got " + scene().room.id + " in phase " + (phase - 1));
    }

    private void flag(String expected) {
        require(hasFlag(expected), "missing saved flag " + expected + " in phase " + (phase - 1));
    }

    private boolean hasFlag(String name) {
        return java.util.Arrays.asList(CampaignSave.parse(saves.read()).flags).contains(name);
    }

    private void restartAtMenu() {
        game.dispose();
        game = new GearsmithGame(false, null, saves);
        game.create();
        game.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void raiseExperienceTo(int total) {
        scene().progression.award(Math.max(0, total - scene().progression.experience()));
    }

    private void clearAndInteract(String interaction) {
        if (strikeRemaining()) phase--;
        else interactWith(interaction);
    }

    private void clearAndExitRight() {
        if (strikeRemaining()) phase--;
        else exitRight();
    }

    private void exitRight() { interactAt(614, 268); }

    private void exitLeft() { interactAt(26, 268); }

    private void interactAt(float x, float y) {
        scene().x = x;
        scene().y = y;
        key = Input.Keys.F;
    }

    private void interactWith(String interaction) {
        for (Exploration.Prop prop : scene().room.props) {
            if (interaction.equals(prop.interaction)) {
                interactAt(prop.x, prop.y + 21);
                return;
            }
        }
        throw new AssertionError("Missing prop for " + interaction);
    }

    private boolean strikeRemaining() {
        Exploration state = scene();
        if (state.combat.actionLocked()) return true;
        for (gearsmith.game.combat.DungeonEncounter.Rat enemy : state.combat.rats()) {
            if (enemy.hp <= 0) continue;
            if (campaign && phase >= 67) state.combat.restorePools(state.combat.maxHealth(), state.combat.ammunition());
            state.x = Math.max(16, enemy.x - 24);
            state.y = enemy.y;
            enemy.hp = 1;
            tap = true;
            return true;
        }
        return false;
    }

    private boolean shotReady() {
        if (screenshots == null) return true;
        if (waitForShot == 0) waitForShot = System.nanoTime() + 1_500_000_000L;
        if (System.nanoTime() < waitForShot) return false;
        waitForShot = 0;
        return true;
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
