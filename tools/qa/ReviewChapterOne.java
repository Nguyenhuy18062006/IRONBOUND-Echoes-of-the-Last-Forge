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
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.application.PlatformRpg;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.save.PlatformSave;
import gearsmith.game.scene.PlatformerView;
import java.lang.reflect.Proxy;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Kiểm input cổng, phần thưởng và Continue ở Chương I với vị trí và HP địch bố trí riêng. */
public final class ReviewChapterOne extends ApplicationAdapter {
    private final DesktopSaveStore saves;
    private final Path output;
    private final Path previousChapterSave;
    private final String route;
    private final int endingIndex;
    private GearsmithGame game;
    private int pressed = -1;

    private ReviewChapterOne(String path, Path previousChapterSave, String route, int endingIndex) {
        this.previousChapterSave = previousChapterSave;
        this.route = route;
        this.endingIndex = endingIndex;
        output = Paths.get(path);
        String name = "--companions".equals(route) ? "companions" : "--forge".equals(route) ? "chapter-five" : "--city".equals(route) ? "chapter-four" : "--mine".equals(route) ? "chapter-three"
            : previousChapterSave == null ? "chapter-one" : "chapter-two";
        saves = new DesktopSaveStore(Paths.get(path, name + ".json"));
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(960, 540);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewChapterOne(args[0], args.length > 1 ? Paths.get(args[1]) : null,
            args.length > 2 ? args[2] : "--forest", args.length > 3 ? Integer.parseInt(args[3]) : 2), config);
    }

    @Override public void create() {
        require(saves.read() == null, "Chọn thư mục QA mới cho lượt chạy");
        if (previousChapterSave != null) {
            try { saves.write(java.nio.file.Files.readString(previousChapterSave)); }
            catch (IOException error) { throw new IllegalArgumentException("Không đọc được bản lưu chương trước", error); }
        }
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
        if ("CHAPTER_LOADING".equals(ReviewBench.get(game, "screen").toString())) game.render();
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
        if (previousChapterSave != null) {
            if ("--companions".equals(route)) companions();
            else if ("--forge".equals(route)) forgeChapter();
            else if ("--city".equals(route)) cityChapter();
            else if ("--mine".equals(route)) mineChapter();
            else forestChapter();
            Gdx.app.exit();
            return;
        }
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

    private void forestChapter() {
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("camp");
        int gold = session().rpg().gold();
        interact(1578, 610);
        require("ROUTES".equals(ReviewBench.get(game, "screen").toString()), "Nói với lính gác bằng input");
        input(Input.Keys.ENTER);
        scene("forest_entry");
        interact(1719, 610);
        scene("forest_entry");
        interact(1540, 610);
        require(!session().hasFlag("forest_entry_clear_and_roots_cleared"), "Dọn rễ khi còn địch không mở cổng");
        defeatFixture();
        input(-1);
        hazard(876, 610, "forest_entry/spore");
        interact(1719, 610);
        scene("forest_relay_path");
        interact(1498, 210);
        scene("forest_relay_path");
        interact(1009, 610);
        interact(1269, 610);
        defeatFixture();
        input(-1);
        require(session().hasFlag("relay_record_collected") && session().hasFlag("relay_activated_and_path_clear"),
            "Trạm dẫn mở lối và ghi nhận vật chứng Tái sinh");
        interact(832, 610);
        interact(832, 210);
        scene("forest_glasshouse");
        interact(948, 610);
        require(!session().hasFlag("glasshouse_relay_active"), "Trạm nhà kính cần dọn địch");
        defeatFixture();
        input(-1);
        interact(948, 610);
        int xp = session().progression().experience();
        interact(1006, 610);
        interact(740, 410);
        interact(948, 610);
        require(session().hasFlag("glasshouse_relay_active") && session().rpg().ownedCount("earth_rune") == 1
            && session().progression().experience() == xp, "Nhánh Nhà kính trao Rune Đất và XP đúng một lần");
        interact(65, 610);
        scene("forest_relay_path");
        interact(1498, 210);
        scene("forest_boss");
        interact(1120, 610);
        require(!session().hasFlag("grove_sentinel_defeated_and_coordinates_collected"), "Tọa độ khóa trước Grove Sentinel");
        defeatFixture();
        interact(1120, 610);
        require("MEMORY".equals(ReviewBench.get(game, "screen").toString()), "Mở ký ức Chương II");
        input(Input.Keys.SPACE);
        interact(1471, 610);
        scene("camp");
        PlatformSave after = PlatformSave.parse(saves.read());
        require(after.hasStoryFlag("relay_record_collected") && after.hasStoryFlag("memory_2_seen")
            && after.experience == xp + 115 && session().rpg().ownedCount("grove_forge_seal") == 1
            && after.economy.gold == gold + 80, "Về Trại nhận thưởng, save giữ ký ức, vật chứng và XP Chương II");
        System.out.println("PASS Chapter II LWJGL3 fixture: unlocked route, spores, relay, optional greenhouse, boss reward and memory");
    }

    private void mineChapter() {
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("camp");
        int gold = session().rpg().gold();
        int initialOre = session().rpg().ownedCount("hot_ore");
        interact(1578, 610);
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("mine_entry");
        interact(1596, 610);
        scene("mine_entry");
        interact(447, 610);
        interact(1248, 610);
        require(session().claimed("ore_cart") && session().rpg().ownedCount("hot_ore") == initialOre + 2, "Xe và quặng ở lối vào mỏ");
        defeatFixture();
        input(-1);
        hazard(845, 410, "mine_entry/heat_vent");
        interact(1596, 610);
        scene("mine_pressure_hall");
        interact(1718, 210);
        scene("mine_pressure_hall");
        defeatFixture();
        input(-1);
        hazard(420, 610, "mine_pressure_hall/vent1");
        interact(825, 610);
        verifyCoolFloor(420, 610);
        interact(1060, 410);
        interact(1011, 610);
        interact(1014, 210);
        scene("mine_cooling_station");
        interact(980, 610);
        require(!session().hasFlag("coolant_flow_restored"), "Van làm nguội khóa khi còn địch");
        defeatFixture();
        input(-1);
        hazard(380, 610, "mine_cooling_station/coolant_vent1");
        interact(980, 610);
        verifyCoolFloor(380, 610);
        verifyCoolFloor(680, 410);
        int xp = session().progression().experience();
        int repairKits = session().rpg().ownedCount("repair_kit");
        interact(1030, 610);
        interact(680, 410);
        interact(1030, 610);
        require(session().rpg().ownedCount("ice_rune") == 1 && session().rpg().ownedCount("repair_kit") == repairKits + 1,
            "Rune Băng và bộ sửa chữa nhận một lần");
        interact(65, 610);
        scene("mine_pressure_hall");
        interact(1718, 210);
        scene("mine_boss");
        require(session().encounter().rats()[0].hp == 700, "Giám quản Lò Nung có đủ HP gốc");
        interact(1110, 610);
        require(!session().hasFlag("furnace_overseer_defeated_and_energy_key_collected"), "Chìa khóa chờ hạ boss");
        defeatFixture();
        interact(1110, 610);
        require("MEMORY".equals(ReviewBench.get(game, "screen").toString()), "Ký ức Mỏ Tro Đỏ");
        input(Input.Keys.SPACE);
        interact(1240, 610);
        interact(1471, 610);
        scene("camp");
        PlatformSave result = PlatformSave.parse(saves.read());
        require(result.hasStoryFlag("mine_memory_collected") && result.hasStoryFlag("memory_3_seen")
            && result.experience == xp + 150 && result.economy.gold == gold + 100
            && session().rpg().ownedCount("furnace_forge_seal") == 1 && session().rpg().ownedCount("lightning_rune") == 1,
            "Lưu vật chứng trong mỏ, ký ức và thưởng Chương III");
        System.out.println("PASS Chapter III LWJGL3 fixture: thermal hazards, coolant shutdown, optional rewards, boss key and memory");
    }

    private void verifyCoolFloor(float x, float y) {
        place(x, y);
        int hp = session().encounter().health();
        for (int tick = 0; tick < 520; tick++) game.render();
        require(hp == session().encounter().health(), "Van đã tắt bẫy tại " + x + "," + y);
    }

    private void cityChapter() {
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("camp");
        int crystals = session().rpg().ownedCount("memory_crystal");
        interact(1164, 610);
        pressed = Input.Keys.ENTER;
        game.render();
        require("CHAPTER_LOADING".equals(ReviewBench.get(game, "screen").toString()), "Vẽ thẻ chương trước khi nạp phòng");
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.local(output.resolve("chapter-loading.png").toString()), image, -1, true); }
        finally { image.dispose(); }
        game.render();
        pressed = -1;
        scene("city_street");
        interact(1781, 610);
        scene("city_street");
        interact(870, 610);
        require(session().hasFlag("city_record_collected") && session().rpg().ownedCount("city_record") == 1, "Ghi chép thành phố");
        defeatFixture();
        input(-1);
        interact(1781, 610);
        scene("city_workshop");
        interact(1258, 210);
        scene("city_workshop");
        defeatFixture();
        interact(1258, 210);
        scene("city_workshop");
        interact(664, 410);
        interact(1258, 210);
        scene("memory_archive");
        interact(1343, 610);
        scene("memory_archive");
        interact(1109, 610);
        require(!session().hasFlag("smith_identity_revealed"), "Máy chiếu chưa đủ điều kiện tiết lộ");
        interact(319, 610);
        interact(704, 410);
        require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()), "Còn địch trong kho ký ức");
        defeatFixture();
        input(-1);
        require("MEMORY".equals(ReviewBench.get(game, "screen").toString()), "Đủ ba thiết bị và dọn địch sẽ chiếu ký ức");
        require(!session().hasFlag("smith_identity_revealed"), "Cờ thân phận chờ hoàn tất cảnh phim");
        input(Input.Keys.SPACE);
        require(session().hasFlag("smith_identity_revealed"), "Bỏ qua vẫn ghi thân phận Smith");
        int xp = session().progression().experience();
        input(-1);
        require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()), "Ký ức chỉ chiếu một lần");
        interact(1343, 610);
        scene("camp");
        PlatformSave result = PlatformSave.parse(saves.read());
        require(result.hasStoryFlag("smith_identity_revealed") && result.hasStoryFlag("city_record_collected")
            && result.experience == xp && session().rpg().ownedCount("memory_crystal") == crystals + 1,
            "Save mang theo vật chứng, thân phận và thưởng Chương IV");
        interact(1164, 610);
        pressed = Input.Keys.ENTER;
        game.render();
        pressed = -1;
        require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()), "Quay lại cảnh đã ghé không chiếu lại thẻ chương");
        scene("city_street");
        System.out.printf("PASS Chương IV fixture LWJGL3: cổng, ghi chép, ký ức, thưởng và save. XP=%d%n", xp);
    }

    private void enterForgeChapter() {
        interact(1164, 610);
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("last_forge_entry");
    }

    private void forgeChapter() {
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("camp");
        enterForgeChapter();
        interact(1596, 610);
        scene("last_forge_entry");
        defeatFixture();
        input(-1);
        interact(837, 410);
        require(session().rpg().ownedCount("final_forge_record") == 1, "Bản ghi tại tiền sảnh");
        interact(1300, 610);
        interact(1596, 610);
        scene("last_forge_defense");
        defeatFixture();
        input(-1);
        interact(1620, 610);
        interact(1738, 210);
        scene("last_forge_defense");
        require(session().hasFlag("defense_clear_and_relay_disabled") && !session().meetsGateRequirement("ember_core_arena", null),
            "Đã ngắt relay, cổng Người Gác vẫn đòi cấp 18");
        interact(78, 610);
        scene("last_forge_entry");
        interact(68, 610);
        scene("camp");
        for (int variant = 0; variant < 2; variant++) {
            int xp = session().progression().experience();
            interact(1008, 610);
            for (int down = 0; down < 4; down++) input(Input.Keys.DOWN);
            input(Input.Keys.ENTER);
            if (variant == 1) input(Input.Keys.DOWN);
            input(Input.Keys.ENTER);
            scene("last_forge_defense");
            defeatFixture();
            input(-1);
            require(!session().encounter().cleared() && session().progression().experience() == xp, "Đợt một chưa phát EXP");
            defeatFixture();
            input(-1);
            scene("camp");
            require(session().progression().experience() == xp + 635, "Đợt cuối phát đúng 635 EXP");
            input(Input.Keys.ENTER);
        }
        require(session().meetsGateRequirement("ember_core_arena", null), "Hai hợp đồng đủ cấp 18");
        enterForgeChapter();
        interact(1596, 610);
        interact(1738, 210);
        scene("ember_core_arena");
        require("MEMORY".equals(ReviewBench.get(game, "screen").toString()), "Cảnh phim Người Gác vào đấu trường");
        input(Input.Keys.SPACE);
        require(session().encounter().rats()[0].hp == 1050, "Người Gác bắt đầu ở 1.050 HP");
        interact(768, 610);
        require("PLATFORMER_ROOM".equals(ReviewBench.get(game, "screen").toString()), "Bảng lựa chọn khóa khi Người Gác còn sống");
        defeatFixture();
        input(-1);
        require(!session().chooseEnding("rebirth", () -> false) && session().committedEnding() == null,
            "Ghi save thất bại phải bỏ cờ kết thúc chưa commit");
        interact(768, 610);
        require("ENDINGS".equals(ReviewBench.get(game, "screen").toString()), "Mở lựa chọn bằng tương tác");
        for (int i = 0; i < endingIndex; i++) input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        require("CONFIRM_ENDING".equals(ReviewBench.get(game, "screen").toString()), "Lựa chọn cần xác nhận riêng");
        String[] flags = {"ending_destroy", "ending_restore", "ending_rebirth"};
        String pending = saves.read();
        for (String flag : flags) require(!PlatformSave.parse(pending).hasStoryFlag(flag), "Chưa xác nhận thì chưa lưu kết thúc");
        new DesktopSaveStore(output.resolve("before-ending.json")).write(pending);
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        require("EPILOGUE".equals(ReviewBench.get(game, "screen").toString()), "Mở hậu truyện sau lựa chọn");
        PlatformSave result = PlatformSave.parse(saves.read());
        for (int i = 0; i < flags.length; i++) {
            require(result.hasStoryFlag(flags[i]) == (i == endingIndex), "Chỉ được lưu đúng một kết thúc");
        }
        if (endingIndex == 2) verifyEndingValidation(result);
        game.dispose();
        startGame();
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        require("EPILOGUE".equals(ReviewBench.get(game, "screen").toString()), "Continue sau chọn mở lại hậu truyện");
        input(Input.Keys.ENTER);
        require("CREDITS".equals(ReviewBench.get(game, "screen").toString()), "Hậu truyện đi tới credits");
        input(Input.Keys.ENTER);
        require("MENU".equals(ReviewBench.get(game, "screen").toString()), "Credits trả về menu");
        PlatformSave completed = PlatformSave.parse(saves.read());
        require("camp".equals(completed.scene) && completed.hasStoryFlag(flags[endingIndex]), "Menu giữ save Trại và cờ kết thúc");
        System.out.printf("PASS Chương V fixture LWJGL3: cổng 18, hai hợp đồng, Người Gác, %s và Continue%n", flags[endingIndex]);
    }

    private void verifyEndingValidation(PlatformSave result) {
        R5Assets assets = (R5Assets) ReviewBench.get(game, "assets");
        JsonValue campaign = assets.manifest().require("campaign");
        JsonValue hero = assets.manifest().require("heroes").get(2);
        require(result.hero.equals(hero.getString("id")), "Fixture Tái sinh dùng Rogue");
        PlatformRpg.validateSave(campaign, hero, result);
        String[] needed = {"final_guardian_defeated", "smith_identity_revealed", "blueprint_collected", "crest_collected",
            "relay_record_collected", "mine_memory_collected", "city_record_collected"};
        for (String flag : needed) {
            JsonValue saved = new JsonReader().parse(result.toJson());
            JsonValue story = saved.require("story");
            int index = 0;
            for (JsonValue entry : story) {
                if (entry.asString().equals("flag/" + flag)) break;
                index++;
            }
            require(index < story.size, "Fixture Tái sinh cần có " + flag);
            story.remove(index);
            requireInvalidEnding(campaign, hero, saved, "Thiếu " + flag);
        }
        JsonValue duplicate = new JsonReader().parse(result.toJson());
        duplicate.require("story").addChild(new JsonValue("flag/ending_destroy"));
        requireInvalidEnding(campaign, hero, duplicate, "Có hai kết thúc");
        System.out.println("PASS save ending: bảy điều kiện Tái sinh và kết thúc loại trừ nhau");
    }

    private void companions() {
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        scene("camp");
        interact(234, 610);
        require("COMPANION".equals(ReviewBench.get(game, "screen").toString()), "Lò rèn mở nhiệm vụ cá nhân");
        input(Input.Keys.DOWN);
        input(Input.Keys.DOWN);
        input(Input.Keys.ENTER);
        require("FORGE".equals(ReviewBench.get(game, "screen").toString()) && !session().hasFlag("companion.gadgeteer_formula"),
            "Tương tác thông thường vẫn mở lò rèn");
        input(Input.Keys.ESCAPE);
        verifyCompanion(1578, "companion.warrior_oath", "protect_survivors", "title.oathkeeper", 60, 0, "ROUTES");
        verifyCompanion(762, "companion.gunner_debt", "share_salvage", "title.ash_debt", 80, 15, "INVENTORY");
        verifyCompanion(234, "companion.gadgeteer_formula", "protect_memory", "title.memory_keeper", 100, 0, "FORGE");
        enterForgeChapter();
        interact(1596, 610);
        interact(1738, 210);
        scene("ember_core_arena");
        interact(768, 610);
        for (int page = 0; page < 4; page++) {
            require("EPILOGUE".equals(ReviewBench.get(game, "screen").toString())
                && (int) ReviewBench.get(game, "epiloguePage") == page, "Hậu truyện theo ba nhiệm vụ đã hoàn tất");
            input(Input.Keys.ENTER);
        }
        require("CREDITS".equals(ReviewBench.get(game, "screen").toString()), "Hậu truyện đủ bốn trang mới vào credits");
        System.out.println("PASS ba nhiệm vụ cá nhân, EXP và xu một lần, hậu truyện và tương tác thông thường");
    }

    private void verifyCompanion(float x, String id, String choice, String title, int rewardXp, int rewardGold, String ordinaryScreen) {
        int xp = session().progression().experience(), gold = session().rpg().gold();
        interact(x, 610);
        require("COMPANION".equals(ReviewBench.get(game, "screen").toString()), "Mở nhiệm vụ " + id);
        input(Input.Keys.ENTER);
        require("COMPANION_RESULT".equals(ReviewBench.get(game, "screen").toString()), "Mở câu trả lời đã chọn");
        PlatformSave saved = PlatformSave.parse(saves.read());
        require(saved.hasStoryFlag(id) && saved.hasStoryFlag(id + "/" + choice) && saved.hasStoryFlag(title)
            && saved.experience == xp + rewardXp && saved.economy.gold == gold + rewardGold, "Lưu nhánh và thưởng " + id);
        input(Input.Keys.ENTER);
        interact(x, 610);
        require(ordinaryScreen.equals(ReviewBench.get(game, "screen").toString()) && session().progression().experience() == saved.experience,
            "Đã hoàn tất nhiệm vụ thì dùng thao tác NPC bình thường");
        input(Input.Keys.ESCAPE);
    }

    private static void requireInvalidEnding(JsonValue campaign, JsonValue hero, JsonValue saved, String scenario) {
        try {
            PlatformRpg.validateSave(campaign, hero, PlatformSave.parse(saved.toJson(JsonWriter.OutputType.json)));
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Save kết thúc phải bị từ chối: " + scenario);
    }

    @Override public void dispose() { game.dispose(); }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
