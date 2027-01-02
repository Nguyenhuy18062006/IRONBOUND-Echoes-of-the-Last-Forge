import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.application.PlatformTutorial.Lesson;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.save.PlatformSave;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.scene.PlatformerBindings;
import gearsmith.game.scene.PlatformerBindings.Action;
import gearsmith.game.scene.PlatformerView;
import java.lang.reflect.Proxy;
import java.nio.file.Paths;

public final class ReviewControls532 extends ApplicationAdapter {
    private GearsmithGame game;
    private final String output;
    private final boolean gates;
    private final boolean rpg;
    private final boolean forgeLate;
    private final DesktopSaveStore saves;
    private int frame, key, click, button;
    private int pointerX = -1, pointerY = -1, forgeWait;
    private String beforeForge;
    private int crossings;
    private boolean triedLockedGate;
    private PlatformSession beforeCrossing;
    private float staminaBefore;
    private float[] skillsBefore;
    private int healthBefore, ammoBefore;
    private DungeonEncounter.Rat[] dungeonEnemies;
    private int saveStep;

    private ReviewControls532(String output, String mode) {
        this.output = output;
        gates = "gates".equals(mode) || "save".equals(mode);
        rpg = "rpg".equals(mode);
        forgeLate = "forge-late".equals(mode);
        saves = "save".equals(mode) || rpg || forgeLate ? new DesktopSaveStore(Paths.get(output, "qa-platformer.json")) : null;
        game = GearsmithGame.platformerPreview(!gates && !rpg && !forgeLate, saves);
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        int width = args.length > 1 ? Integer.parseInt(args[1]) : 960;
        config.setWindowedMode(width, width * 9 / 16);
        config.useVsync(false);
        config.setForegroundFPS(0);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewControls532(args[0], args.length > 2 ? args[2] : ""), config);
    }

    @Override public void create() {
        if (forgeLate) require(saves.read() == null, "Dùng thư mục mới cho ca Forge mở khóa");
        game.create();
        if (gates) {
            ((PlatformerView) ReviewBench.get(game, "platformerRoom")).selectHero("hero.rogue");
        }
        Input input = Gdx.input;
        Graphics graphics = Gdx.graphics;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class}, (p, m, args) -> {
            String name = m.getName();
            if (name.equals("isKeyJustPressed") || name.equals("isKeyPressed")) return (int) args[0] == key;
            if (name.equals("isButtonJustPressed")) return (int) args[0] == click;
            if (name.equals("isButtonPressed")) return (int) args[0] == button;
            if (name.equals("getX") && pointerX >= 0) return pointerX;
            if (name.equals("getY") && pointerY >= 0) return pointerY;
            return m.invoke(input, args);
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
            (p, m, args) -> m.getName().equals("getDeltaTime") ? 1f / 60 : m.invoke(graphics, args));
    }

    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        key = click = button = -1;
        if (rpg) {
            replayRpg();
            return;
        }
        if (forgeLate) {
            replayForgeLate();
            return;
        }
        if (saveStep > 0) {
            replaySave();
            return;
        }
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
        if (frame == 200 || frame == 215 || frame == 224 || frame == 226) key = Input.Keys.ESCAPE;
        if (frame == 212) key = Input.Keys.D;
        if (frame == 214 || frame == 219) key = Input.Keys.G;
        if (frame == 221) key = Input.Keys.F10;
        if (frame >= 230 && frame < 232) {
            button = Input.Buttons.LEFT;
            if (frame == 230) click = Input.Buttons.LEFT;
            else game.pause();
        }
        if (frame == 235) click = button = Input.Buttons.LEFT;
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
        }
        if (frame == 233) {
            require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()) && !combat.swinging()
                && !combat.charging(), "Nhả chuột sau mất focus không tự phát đòn");
        }
        if (frame == 236) {
            require(combat.swinging(), "Lần bấm mới sau khi có focus hoạt động");
            System.out.println("PASS mouse tap/hold/guard, collision key, cancel, persistent apply, pause, focus loss and Developer Mode");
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
                if (saves == null) Gdx.app.exit();
                else saveStep = 1;
            }
            return;
        }
        if (beforeCrossing == null) {
            float x = session.motion().x();
            if (!session.questStarted()) {
                require((boolean) ReviewBench.get(view, "camp"), "Cổng Hầm yêu cầu gặp thợ trưởng");
                if (!triedLockedGate) {
                    if (x < 1715) key = Input.Keys.D;
                    else {
                        triedLockedGate = true;
                        key = Input.Keys.F;
                    }
                } else if (x > 392) key = Input.Keys.A;
                else {
                    require(x >= 331, "Đến vùng tương tác với thợ trưởng bằng phím A");
                    key = Input.Keys.F;
                }
                game.render();
                if (session.questStarted()) {
                    System.out.println("PASS cổng khóa trước nhiệm vụ, F tại thợ trưởng ghi quest_ember_started");
                }
                return;
            }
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

    private void replaySave() {
        switch (saveStep++) {
            case 1: key = Input.Keys.ESCAPE; break;
            case 2:
                require("PAUSE".equals(ReviewBench.get(game, "screen").toString()), "Mở Pause trong Hầm");
                key = Input.Keys.DOWN;
                break;
            case 3: key = Input.Keys.DOWN; break;
            case 4: key = Input.Keys.ENTER; break;
            case 5:
                require("MENU".equals(ReviewBench.get(game, "screen").toString()), "Lưu và về menu");
                PlatformSave saved = PlatformSave.parse(saves.read());
                require("dungeon_entry".equals(saved.scene) && "camp.exit.0".equals(saved.spawn),
                    "Lưu scene và điểm đến theo cổng");
                require(saved.experience == 18 && saved.health == healthBefore && saved.ammunition == ammoBefore,
                    "Lưu XP, HP và đạn");
                require(saved.questStarted && !saved.journalCollected, "Lưu cờ nhận nhiệm vụ");
                require((saved.tutorialProgress & (1 << Lesson.MOVE.ordinal())) != 0, "Save giữ bài di chuyển đạt bằng input");
                JsonValue legacy = new JsonReader().parse(saves.read());
                legacy.remove("tutorialProgress");
                legacy.require("version").set(2L, null);
                PlatformSave previous = PlatformSave.parse(legacy.toJson(JsonWriter.OutputType.json));
                require(previous.questStarted && previous.tutorialProgress == 0, "Save v2 giữ nhiệm vụ khi chưa có hướng dẫn");
                legacy.require("version").set(1L, null);
                legacy.remove("quest_ember_started");
                legacy.remove("journalCollected");
                saves.write(legacy.toJson(JsonWriter.OutputType.json));
                restart();
                key = Input.Keys.DOWN;
                break;
            case 6: key = Input.Keys.ENTER; break;
            case 7:
                PlatformerView view = (PlatformerView) ReviewBench.get(game, "platformerRoom");
                require(view != null && "hero.rogue".equals(view.heroId()), "Continue khôi phục đúng lớp");
                PlatformSession resumed = (PlatformSession) ReviewBench.get(view, "session");
                require(resumed.encounter().health() == healthBefore && resumed.encounter().ammunition() == ammoBefore,
                    "Continue giữ HP và đạn");
                require(resumed.questStarted() && !resumed.journalCollected(), "Continue từ v1 giữ quyền vào Hầm");
                require(resumed.encounter().rats()[0].hp == 0 && resumed.encounter().rats()[1].hp == 19
                    && resumed.progression().experience() == 18, "Continue giữ trạng thái quái và EXP");
                require(!resumed.progression().awardOnce(resumed.encounter().rats()[0].spawnId, 18), "Continue giữ sổ thưởng");
                capture("continue-dungeon");
                // Bố trí nhân vật gần nhật ký để kiểm riêng thao tác nhặt và lưu trạng thái.
                ReviewBench.setFloat(resumed.motion(), "x", 790);
                ReviewBench.setFloat(resumed.motion(), "previousX", 790);
                key = Input.Keys.F;
                break;
            case 8:
                PlatformerView journalRoom = (PlatformerView) ReviewBench.get(game, "platformerRoom");
                require(journalRoom.snapshot().journalCollected, "F thu nhật ký trong vùng tương tác ở tầng trệt");
                require(journalRoom.journal().visited("camp") && journalRoom.journal().visited("dungeon_entry")
                    && !journalRoom.journal().visited("holding_hall") && !journalRoom.journal().hasFlag("entry_clear"),
                    "Nhật ký đọc trạng thái cảnh đã tới và mục tiêu còn mở");
                key = Input.Keys.J;
                break;
            case 9:
                require("JOURNAL".equals(ReviewBench.get(game, "screen").toString()), "J mở Nhật ký platformer");
                capture("journal");
                key = Input.Keys.M;
                break;
            case 10:
                require((boolean) ReviewBench.get(ReviewBench.get(game, "journal"), "map"), "M chuyển sang bản đồ");
                capture("map");
                key = Input.Keys.ESCAPE;
                break;
            case 11:
                require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()), "Thoát bản đồ về đúng phòng platformer");
                key = Input.Keys.BACKSPACE;
                break;
            case 12:
                Object roomAfterMap = ReviewBench.get(game, "platformerRoom");
                PlatformSession tutorialSession = (PlatformSession) ReviewBench.get(roomAfterMap, "session");
                require(tutorialSession.tutorial().complete(), "Backspace bỏ qua hướng dẫn trong phòng");
                DungeonEncounter journalEncounter = tutorialSession.encounter();
                journalEncounter.restorePools(0, journalEncounter.ammunition());
                break;
            case 13:
                key = Input.Keys.ESCAPE;
                break;
            case 14:
            case 15: key = Input.Keys.DOWN; break;
            case 16: key = Input.Keys.ENTER; break;
            case 17:
                PlatformSave defeatedSave = PlatformSave.parse(saves.read());
                require(defeatedSave.health == 0 && defeatedSave.journalCollected, "Lưu tử trận và nhật ký đã thu");
                restart();
                key = Input.Keys.DOWN;
                break;
            case 18: key = Input.Keys.ENTER; break;
            case 19:
                PlatformerView defeated = (PlatformerView) ReviewBench.get(game, "platformerRoom");
                require(defeated != null && defeated.snapshot().health == 0, "Continue giữ trạng thái tử trận");
                if (!defeated.canRespawn()) saveStep--;
                else key = Input.Keys.F;
                break;
            case 20:
                PlatformerView camp = (PlatformerView) ReviewBench.get(game, "platformerRoom");
                PlatformSave recovered = camp.snapshot();
                require("camp".equals(recovered.scene) && recovered.health == 95 && recovered.ammunition == ammoBefore,
                    "Hồi sinh ở Trại và giữ đạn");
                require(recovered.experience == 18 && recovered.enemies.size() == 3,
                    "Hồi sinh giữ EXP và trạng thái địch ở Hầm");
                require(recovered.questStarted && recovered.journalCollected, "Continue và hồi sinh giữ nhiệm vụ và nhật ký");
                require(((PlatformSession) ReviewBench.get(camp, "session")).tutorial().complete(),
                    "Continue và hồi sinh giữ trạng thái đã bỏ qua");
                capture("respawn-camp");
                saves.write("{\"format\":\"ironbound-platformer\",\"version\":25}");
                restart();
                require("MENU".equals(ReviewBench.get(game, "screen").toString())
                    && ReviewBench.get(game, "previewSaved") == null && saves.read().contains("\"version\":25"),
                    "Từ chối bản lưu không hợp lệ và giữ nguyên tệp");
                System.out.println("PASS đóng/mở phiên, Continue, khôi phục tử trận, hồi sinh ở Trại và giữ bản lưu lỗi");
                Gdx.app.exit();
                return;
            default: throw new AssertionError("Bước kiểm bản lưu không hợp lệ");
        }
        game.render();
    }

    private void replayRpg() {
        PlatformerView room = (PlatformerView) ReviewBench.get(game, "platformerRoom");
        String screen = ReviewBench.get(game, "screen").toString();
        String screenshot = null;
        switch (frame++) {
            case 0: key = Input.Keys.TAB; break;
            case 1:
                require("INVENTORY".equals(screen), "Tab mở túi đồ trong Trại");
                screenshot = "bag";
                key = Input.Keys.RIGHT;
                break;
            case 2: break;
            case 3: key = Input.Keys.RIGHT; break;
            case 4: key = Input.Keys.ENTER; break;
            case 5:
                require(room.rpg().equipped("weapon") == null, "Enter tháo đúng búa sắt");
                require(!new JsonReader().parse(PlatformSave.parse(saves.read()).economy.gear)
                    .require("equipped").has("weapon"), "Thao tác trang bị ghi bản lưu");
                break;
            case 6: key = Input.Keys.ENTER; break;
            case 7:
                require("forge_hammer".equals(room.rpg().equipped("weapon")), "Enter trang bị lại");
                key = Input.Keys.ESCAPE;
                break;
            case 8:
                require("PLATFORMER_ROOM".equals(screen), "Thoát túi đúng Trại");
                positionAtService(room, 621);
                key = Input.Keys.F;
                break;
            case 9:
                require("INVENTORY".equals(screen), "F mở cửa hàng");
                screenshot = "shop";
                key = Input.Keys.ENTER;
                break;
            case 10:
                PlatformSave bought = PlatformSave.parse(saves.read());
                require(bought.economy.gold == 15 && bought.economy.items.get("health_potion") == 4,
                    "Mua bình qua cửa hàng cập nhật túi và xu");
                key = Input.Keys.ESCAPE;
                break;
            case 11:
                positionAtService(room, 1314);
                key = Input.Keys.F;
                break;
            case 12:
                require("INVENTORY".equals(screen), "F mở kho");
                screenshot = "storage";
                key = Input.Keys.ENTER;
                break;
            case 13:
                require(Integer.valueOf(1).equals(room.rpg().storage().get("health_potion")), "Cất bình hồi phục vào kho qua Enter");
                key = Input.Keys.ESCAPE;
                break;
            case 14:
                prepareForge(room);
                positionAtService(room, 234);
                key = Input.Keys.F;
                break;
            case 15:
                require("FORGE".equals(screen), "F mở lò rèn");
                beforeForge = saves.read();
                screenshot = "forge";
                break;
            case 16:
                forgePointer(180, 317);
                Gdx.input.getInputProcessor().scrolled(0, 7);
                break;
            case 17: {
                Object forge = ReviewBench.get(game, "forge");
                require((int) ReviewBench.get(forge, "index") == 7 && beforeForge.equals(saves.read()),
                    "Cuộn danh sách dài không sửa bản lưu");
                forgeClick(296, 464);
                break;
            }
            case 18:
                capture("refine-before");
                key = Input.Keys.ENTER;
                break;
            case 19:
                screenshot = "refine-confirm";
                require((boolean) ReviewBench.get(ReviewBench.get(game, "forge"), "confirming"), "Cường hóa mở xác nhận");
                key = Input.Keys.ENTER;
                break;
            case 20:
                require(beforeForge.equals(saves.read()), "Xác nhận nhanh không trừ phí");
                key = Input.Keys.ESCAPE;
                break;
            case 21:
                require(beforeForge.equals(saves.read()), "Hủy xác nhận không trừ phí");
                key = Input.Keys.ENTER;
                break;
            case 22:
            case 27:
                if (++forgeWait <= 19) frame--;
                else forgeWait = 0;
                break;
            case 23: key = Input.Keys.ENTER; break;
            case 24: {
                PlatformSave refined = PlatformSave.parse(saves.read());
                JsonValue gear = new JsonReader().parse(refined.economy.gear);
                JsonValue hammer = gear.require("conditions").require("forge_hammer");
                require(hammer.getInt(1) == 1 && hammer.getInt(0) == 56 && refined.economy.gold == 65
                    && refined.economy.items.get("coal") == 1 && refined.economy.items.get("scrap") == 3,
                    "Cường hóa qua giao diện giữ độ bền và chỉ tính chi phí một lần");
                screenshot = "refine-after";
                break;
            }
            case 25: forgeClick(480, 464); break;
            case 26:
                capture("repair-before");
                key = Input.Keys.ENTER;
                break;
            case 28: key = Input.Keys.ENTER; break;
            case 29: {
                PlatformSave repaired = PlatformSave.parse(saves.read());
                JsonValue hammer = new JsonReader().parse(repaired.economy.gear).require("conditions").require("forge_hammer");
                require(hammer.getInt(0) == 80 && hammer.getInt(1) == 1 && repaired.economy.gold == 62
                    && repaired.economy.items.get("scrap") == 2, "Sửa chữa qua giao diện trả đúng giá và giữ hạng");
                screenshot = "repair-after";
                break;
            }
            case 30: forgeClick(664, 464); break;
            case 31:
                screenshot = "ward-locked";
                require((int) ReviewBench.get(ReviewBench.get(game, "forge"), "mode") == 3, "Bấm tab Bảo hộ");
                break;
            case 32: forgeClick(848, 464); break;
            case 33:
                screenshot = "socket-empty";
                require((int) ReviewBench.get(ReviewBench.get(game, "forge"), "mode") == 4, "Bấm tab Khảm Rune");
                break;
            case 34: key = Input.Keys.ESCAPE; break;
            case 35:
                require("PLATFORMER_ROOM".equals(screen), "Thoát lò rèn đúng Trại");
                PlatformSave finalSave = PlatformSave.parse(saves.read());
                require(finalSave.economy.visitedForge && finalSave.economy.visitedShop
                    && finalSave.economy.items.get("health_potion") == 3
                    && new JsonReader().parse(finalSave.economy.gear).require("storage").getInt("health_potion") == 1,
                    "Bản lưu giữ giao dịch và hai mục tiêu phụ");
                System.out.println("PASS Desktop RPG + Forge tabs, scroll, cancel, refine, repair and persisted equipment");
                Gdx.app.exit();
                return;
            default: throw new AssertionError("Bước replay RPG không hợp lệ");
        }
        game.render();
        if (screenshot != null) capture(screenshot);
    }

    private void prepareForge(PlatformerView room) {
        // Bố trí tài nguyên thật và một lần rèn tất định trong ô QA riêng.
        JsonValue snapshot = new JsonReader().parse(room.snapshot().toJson());
        JsonValue economy = snapshot.require("economy");
        economy.require("gold").set(80L, null);
        economy.require("items").addChild("coal", new JsonValue(2L));
        economy.require("items").require("scrap").set(5L, null);
        JsonValue gear = economy.require("gear");
        gear.require("conditions").require("forge_hammer").get(0).set(56L, null);
        long seed = 0;
        while (new java.util.Random(seed).nextInt(10_000) >= 9000) seed++;
        gear.require("seed").set(seed, null);
        room.rpg().restoreEconomy(PlatformSave.parse(snapshot.toJson(JsonWriter.OutputType.json)));
    }

    private void replayForgeLate() {
        PlatformerView room = (PlatformerView) ReviewBench.get(game, "platformerRoom");
        String screenshot = null;
        switch (frame++) {
            case 0: {
                PlatformSession session = (PlatformSession) ReviewBench.get(room, "session");
                session.acceptQuest();
                session.rememberFlag("jailer_defeated_and_ember_collected");
                session.rememberFlag("grove_sentinel_defeated_and_coordinates_collected");
                JsonValue fixture = new JsonReader().parse(room.snapshot().toJson());
                long seed = 0;
                while (new java.util.Random(seed).nextInt(10_000) >= 7500) seed++;
                fixture.require("economy").require("gear").require("seed").set(seed, null);
                room.rpg().restoreEconomy(PlatformSave.parse(fixture.toJson(JsonWriter.OutputType.json)));
                positionAtService(room, 234);
                key = Input.Keys.F;
                break;
            }
            case 1:
                require("FORGE".equals(ReviewBench.get(game, "screen").toString()), "Mở Forge có ấn boss");
                screenshot = "evolution-before";
                break;
            case 2: case 7: case 14: case 19:
                key = Input.Keys.ENTER;
                break;
            case 3: case 8: case 15: case 20:
                if (++forgeWait <= 19) frame--;
                else forgeWait = 0;
                break;
            case 4: case 9: case 16: case 21:
                key = Input.Keys.ENTER;
                break;
            case 5: {
                PlatformSave evolved = PlatformSave.parse(saves.read());
                require(room.rpg().equipped("weapon").equals("ember_hammer") && !evolved.economy.items.containsKey("forge_hammer")
                    && evolved.economy.items.get("ember_hammer") == 1 && evolved.economy.items.get("scrap") == 14,
                    "Tiến hóa búa qua Forge giữ ô trang bị và trừ đúng nguyên liệu");
                screenshot = "evolution-after";
                break;
            }
            case 6: scrollToOffer(room, ForgeService.Action.CRAFT, "durability_ward"); break;
            case 10: {
                PlatformSave crafted = PlatformSave.parse(saves.read());
                require(crafted.economy.items.get("durability_ward") == 1 && crafted.economy.gold == 130,
                    "Forge chế đúng một ấn và trả 45 xu");
                forgeClick(664, 464);
                break;
            }
            case 11: break;
            case 12: scrollToOffer(room, ForgeService.Action.WARD, "ember_hammer"); break;
            case 13: screenshot = "ward-before"; break;
            case 17: {
                PlatformSave warded = PlatformSave.parse(saves.read());
                require(!warded.economy.items.containsKey("durability_ward") && warded.economy.gold == 130
                    && new JsonReader().parse(warded.economy.gear).require("conditions").require("ember_hammer").getInt(2) == 1,
                    "Gắn một charge và trừ đúng một ấn");
                screenshot = "ward-after";
                break;
            }
            case 18: forgeClick(848, 464); break;
            case 22: {
                PlatformSave socketed = PlatformSave.parse(saves.read());
                require(socketed.economy.items.get("fire_rune") == 1 && socketed.economy.gold == 130
                    && "fire_rune".equals(new JsonReader().parse(socketed.economy.gear).require("sockets").getString("ember_hammer")),
                    "Khảm Rune vào búa đang dùng và lưu đúng slot");
                screenshot = "socket-after";
                break;
            }
            case 23: key = Input.Keys.ESCAPE; break;
            case 24: restart(); key = Input.Keys.DOWN; break;
            case 25: key = Input.Keys.ENTER; break;
            case 26: {
                PlatformerView resumed = (PlatformerView) ReviewBench.get(game, "platformerRoom");
                PlatformSave save = resumed.snapshot();
                require("ember_hammer".equals(resumed.rpg().equipped("weapon")) && save.economy.gold == 130
                    && "fire_rune".equals(new JsonReader().parse(save.economy.gear).require("sockets").getString("ember_hammer")),
                    "Continue giữ búa, Rune, chi phí và tiến trình Forge");
                System.out.println("PASS Desktop Forge evolution, craft and install ward, socket Rune and Continue v5");
                Gdx.app.exit();
                return;
            }
            default: throw new AssertionError("Bước nghiệm thu Forge mở khóa không hợp lệ");
        }
        game.render();
        if (screenshot != null) capture(screenshot);
    }

    private void scrollToOffer(PlatformerView room, ForgeService.Action action, String item) {
        var offers = room.rpg().forgeOffers(action);
        for (int index = 0; index < offers.size(); index++) {
            if (!item.equals(offers.get(index).output.name)) continue;
            int current = (int) ReviewBench.get(ReviewBench.get(game, "forge"), "index");
            forgePointer(180, 317);
            Gdx.input.getInputProcessor().scrolled(0, index - current);
            return;
        }
        throw new AssertionError("Thiếu mục rèn " + item);
    }

    private void forgePointer(int x, int y) {
        pointerX = x * Gdx.graphics.getWidth() / 960;
        pointerY = (540 - y) * Gdx.graphics.getHeight() / 540;
    }

    private void forgeClick(int x, int y) {
        forgePointer(x, y);
        click = button = Input.Buttons.LEFT;
    }

    private void positionAtService(PlatformerView room, float x) {
        PlatformSession session = (PlatformSession) ReviewBench.get(room, "session");
        ReviewBench.setFloat(session.motion(), "x", x);
        ReviewBench.setFloat(session.motion(), "previousX", x);
    }

    private void restart() {
        game.dispose();
        game = GearsmithGame.platformerPreview(false, saves);
        game.create();
        game.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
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
