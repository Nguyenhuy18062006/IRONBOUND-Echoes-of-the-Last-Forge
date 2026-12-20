import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.scene.Exploration;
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
    private int phase;
    private int heroSteps;
    private int key = -1;
    private float pauseX, pauseY;
    private long start;
    private long waitForShot;

    private R5UiSmoke(String screenshots, int heroIndex, boolean chapter) {
        this.screenshots = screenshots;
        this.heroIndex = heroIndex;
        this.chapter = chapter;
    }

    public static void main(String[] args) {
        int width = args.length == 0 ? 960 : Integer.parseInt(args[0]);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(120);
        config.setPreferencesConfig("build/r5-check/prefs/" + UUID.randomUUID() + "/", Files.FileType.Local);
        new Lwjgl3Application(new R5UiSmoke(args.length > 1 ? args[1] : null, args.length > 2 ? Integer.parseInt(args[2]) : 0,
            args.length > 3 && "--chapter".equals(args[3])), config);
    }

    @Override
    public void create() {
        game.create();
        Input input = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> {
                if (method.getName().equals("isKeyJustPressed")) return (int) args[0] == key;
                if (method.getName().equals("isKeyPressed")) return (int) args[0] == Input.Keys.D && phase == 17;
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
        require(System.nanoTime() - start < 22_000_000_000L, "timeout at " + phase);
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
                key = Input.Keys.E;
                break;
            case 24:
                require(scene().questStarted(), "blacksmith starts the canonical quest");
                scene().x = 574;
                scene().y = 242;
                key = Input.Keys.E;
                break;
            case 25:
                require(scene().inDungeon(), "active class reaches the dungeon");
                capture("dungeon");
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
                System.out.println("PASS: Chapter I route, canonical gates, combat, lore, memory and one-time XP (controlled enemy HP)");
                Gdx.app.exit();
                break;
            default: break;
        }
    }

    private void interactAt(float x, float y) {
        scene().x = x;
        scene().y = y;
        key = Input.Keys.E;
    }

    private boolean strikeRemaining() {
        Exploration state = scene();
        if (state.combat.actionLocked()) return true;
        for (gearsmith.game.combat.DungeonEncounter.Rat enemy : state.combat.rats()) {
            if (enemy.hp <= 0) continue;
            state.x = Math.max(16, enemy.x - 24);
            state.y = enemy.y;
            enemy.hp = 1;
            key = Input.Keys.F;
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
