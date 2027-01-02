import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.save.PlatformSave;
import gearsmith.game.scene.PlatformerView;
import java.lang.reflect.Proxy;
import java.nio.file.Paths;

/** Kiểm input cổng, phần thưởng và Continue ở Chương I với vị trí và HP địch bố trí riêng. */
public final class ReviewChapterOne extends ApplicationAdapter {
    private final DesktopSaveStore saves;
    private GearsmithGame game;
    private int pressed = -1;

    private ReviewChapterOne(String path) { saves = new DesktopSaveStore(Paths.get(path, "chapter-one.json")); }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(960, 540);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewChapterOne(args[0]), config);
    }

    @Override public void create() {
        require(saves.read() == null, "Chọn thư mục QA mới cho lượt chạy");
        startGame();
        Input input = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed", "isKeyPressed" -> (int) args[0] == pressed;
                default -> method.invoke(input, args);
            });
        Graphics graphics = Gdx.graphics;
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
            (proxy, method, args) -> method.getName().equals("getDeltaTime") ? PlatformMotion.STEP : method.invoke(graphics, args));
    }

    private void startGame() {
        game = GearsmithGame.platformerPreview(false, saves);
        game.create();
        game.resize(960, 540);
    }

    private void input(int key) {
        pressed = key;
        game.render();
        pressed = -1;
        game.render();
    }

    private PlatformSession session() {
        PlatformerView room = (PlatformerView) ReviewBench.get(game, "platformerRoom");
        return (PlatformSession) ReviewBench.get(room, "session");
    }

    private void place(float x, float y) {
        PlatformMotion motion = session().motion();
        ReviewBench.setFloat(motion, "x", x);
        ReviewBench.setFloat(motion, "y", y);
        ReviewBench.setFloat(motion, "previousX", x);
        ReviewBench.setFloat(motion, "previousY", y);
        motion.slide(0);
        require(motion.grounded(), "Vị trí QA trên sàn " + session().currentScene() + " " + x + "," + y);
    }

    private void interact(float x, float y) {
        place(x, y);
        input(Input.Keys.F);
    }

    private void hazard(float x, float y, String name) {
        place(x, y);
        int hp = session().encounter().health();
        for (int tick = 0; tick < 480 && session().encounter().health() == hp; tick++) game.render();
        require(session().encounter().health() < hp, "Bẫy hoạt động trong vòng render: " + name);
        System.out.printf("HAZARD %s HP=%d->%d%n", name, hp, session().encounter().health());
    }

    private void scene(String name) { require(name.equals(session().currentScene()), "Cảnh mong đợi " + name); }
    private void defeatFixture() { for (DungeonEncounter.Rat enemy : session().encounter().rats()) enemy.hp = 0; }

    @Override public void render() {
        scene("camp");
        interact(387, 610);
        interact(1734, 610);
        scene("dungeon_entry");
        interact(1168, 210);
        scene("dungeon_entry");
        defeatFixture();
        interact(1168, 210);
        scene("holding_hall");
        interact(832, 210);
        scene("holding_hall");
        interact(499, 610);
        interact(832, 210);
        scene("secret_vault");
        interact(640, 610);
        interact(781, 610);
        int experience = session().progression().experience();
        interact(640, 610);
        require(session().hasFlag("blueprint_collected") && session().hasFlag("crest_collected")
            && session().progression().experience() == experience && experience == 45, "Thưởng bản thiết kế một lần");
        interact(65, 610);
        scene("holding_hall");
        interact(1336, 610);
        interact(1596, 610);
        scene("holding_hall");
        defeatFixture();
        input(-1);
        hazard(733, 410, "spike_trap");
        hazard(1019, 610, "steam_vent");
        interact(1596, 610);
        scene("jailer_arena");
        int goldAfterDefeat = retryJailer();
        interact(1120, 610);
        require(!session().hasFlag("jailer_defeated_and_ember_collected"), "Chưa thể lấy mảnh trước khi hạ boss");
        defeatFixture();
        interact(1120, 610);
        require("MEMORY".equals(ReviewBench.get(game, "screen").toString()), "Mở ký ức sau khi nhặt mảnh");
        input(Input.Keys.SPACE);
        require(session().hasFlag("memory_1_seen"), "Bỏ qua vẫn ghi cờ ký ức");
        PlatformSave save = PlatformSave.parse(saves.read());
        require(save.hasStoryFlag("memory_1_seen") && save.hasStoryFlag("blueprint_collected"), "Bản lưu giữ cờ truyện");
        game.dispose();
        startGame();
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("jailer_arena");
        require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()) && session().encounter().cleared(), "Continue giữ boss đã hạ và không chiếu lại ký ức");
        interact(1471, 610);
        scene("camp");
        require(session().rpg().items().getOrDefault("jailer_forge_seal", 0) == 1 && session().rpg().gold() == goldAfterDefeat + 65,
            "Về trại nhận đúng ấn và xu Chương I");
        require(!session().meetsGateRequirement("forest_entry", "jailer_defeated_and_ember_collected"), "Cổng Chương II giữ cấp yêu cầu");
        System.out.println("PASS Chapter I LWJGL3 fixture: gates, hazards, Jailer retry, memory, Continue and chapter reward");
        bountyBoard();
        Gdx.app.exit();
    }

    private int retryJailer() {
        DungeonEncounter encounter = session().encounter();
        DungeonEncounter.Rat jailer = encounter.rats()[0];
        require(jailer.maxHealth == 330, "Boss nạp từ cấu hình gốc");
        jailer.hp = 40;
        encounter.restorePools(1, encounter.savedAmmo());
        place(1092, 610);
        for (int tick = 0; tick < 720 && encounter.health() > 0; tick++) game.render();
        PlatformSave defeat = PlatformSave.parse(saves.read());
        require(encounter.health() == 0 && defeat.health == 0, "Đòn Cai Ngục ghi trạng thái tử trận");
        game.dispose();
        startGame();
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("jailer_arena");
        require(session().encounter().health() == 0, "Continue mở lại màn tử trận");
        for (int tick = 0; tick < 85; tick++) game.render();
        input(Input.Keys.R);
        scene("holding_hall");
        PlatformSave retry = PlatformSave.parse(saves.read());
        require("holding_hall.retry.2".equals(retry.spawn) && retry.health > 0 && retry.economy.gold == defeat.economy.gold,
            "Thử lại lưu chốt ngoài đấu trường và giữ ví sau tử trận");
        interact(1596, 610);
        scene("jailer_arena");
        require(session().encounter().rats()[0].hp == 330, "Cai Ngục trở lại 330 HP");
        System.out.println("PASS Jailer 40/330: lethal attack, Continue, R at the checkpoint, full boss HP on re-entry");
        return defeat.economy.gold;
    }

    private void bountyBoard() {
        interact(1578, 610);
        require("ROUTES".equals(ReviewBench.get(game, "screen").toString()), "Lính gác mở bảng tuyến platformer");
        input(Input.Keys.ESCAPE);
        scene("camp");

        ForgeService.Offer socket = session().rpg().forgeOffers(ForgeService.Action.SOCKET).get(0);
        require(session().rpg().executeForge(socket) != null, "Bố trí Rune Lửa ở lò rèn");
        int xp = session().progression().experience(), gold = session().rpg().gold();
        int scrap = session().rpg().items().getOrDefault("scrap", 0);
        PlatformSave before = PlatformSave.parse(saves.read());
        selectBounty(false);
        input(Input.Keys.F);
        scene("camp");
        require(session().progression().experience() == xp && session().rpg().gold() == gold, "Rút lui không thưởng và giữ ví");

        selectBounty(true);
        require(session().encounter().rats().length == 3, "Biến thể hai bắt đầu đúng ba địch");
        DungeonEncounter.Rat target = session().encounter().rats()[0];
        place(target.x - 50, 610);
        input(Input.Keys.NUM_3);
        require(target.hp < target.maxHealth && session().rpg().activeRuneCooldown() > 0,
            "Phím 3 dùng Rune Lửa trong vòng render LWJGL3");
        defeatFixture();
        game.render();
        require(!session().encounter().cleared() && session().encounter().rats().length == 3
            && session().progression().experience() == xp, "Đợt hai không trả XP từng địch");
        defeatFixture();
        game.render();
        scene("camp");
        require("BOUNTY_RESULT".equals(ReviewBench.get(game, "screen").toString()), "Kết quả mở từ phiên platformer");
        PlatformSave cleared = PlatformSave.parse(saves.read());
        require(cleared.experience == xp + 212 && cleared.economy.gold == gold + 10
            && session().rpg().items().getOrDefault("scrap", 0) == scrap + 1, "Thắng trả đúng 212 XP, 10 xu, 1 sắt vụn");
        require(cleared.enemies.keySet().equals(before.enemies.keySet()) && !cleared.enemies.keySet().stream().anyMatch(id -> id.contains("bounty")),
            "Không đưa bản sao quái vào save chiến dịch");
        input(Input.Keys.ENTER);
        require(session().progression().experience() == xp + 212 && session().rpg().gold() == gold + 10, "Đóng bảng không thưởng lại");

        selectBounty(false);
        DungeonEncounter combat = session().encounter();
        combat.restorePools(1, combat.savedAmmo());
        place(combat.rats()[0].x - 18, 610);
        for (int tick = 0; tick < 720 && combat.health() > 0; tick++) game.render();
        PlatformSave failed = PlatformSave.parse(saves.read());
        require(combat.health() == 0 && "camp".equals(failed.scene) && failed.experience == xp + 212
            && failed.economy.items.getOrDefault("scrap", 0) == scrap + 1, "Tử trận lưu tại Trại và không nhận thưởng hợp đồng");
        for (int tick = 0; tick < 85; tick++) game.render();
        input(Input.Keys.F);
        scene("camp");
        require(session().encounter().health() > 0 && session().rpg().gold() == failed.economy.gold, "Hồi sinh giữ giao dịch trước đó");
        System.out.println("PASS Bounty LWJGL3 fixture: two variants, retreat, two waves, one reward, death and return to camp");
    }

    private void selectBounty(boolean secondVariant) {
        interact(996, 610);
        require("BOUNTIES".equals(ReviewBench.get(game, "screen").toString()), "Bảng hợp đồng tại Trại");
        input(Input.Keys.ENTER);
        if (secondVariant) input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("holding_hall");
    }

    @Override public void dispose() { game.dispose(); }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
