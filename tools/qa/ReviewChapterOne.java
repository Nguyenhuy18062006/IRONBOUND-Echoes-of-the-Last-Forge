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
        require(session().encounter().rats()[0].maxHealth > 0, "Boss nạp từ cấu hình gốc");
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
        require(session().rpg().items().getOrDefault("jailer_forge_seal", 0) == 1 && session().rpg().gold() == 95,
            "Về trại nhận đúng ấn và xu Chương I");
        require(!session().meetsGateRequirement("forest_entry", "jailer_defeated_and_ember_collected"), "Cổng Chương II giữ cấp yêu cầu");
        System.out.println("PASS Chapter I LWJGL3 fixture: 5 scenes, gates, optional lore, memory, Continue and chapter reward");
        Gdx.app.exit();
    }

    @Override public void dispose() { game.dispose(); }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
