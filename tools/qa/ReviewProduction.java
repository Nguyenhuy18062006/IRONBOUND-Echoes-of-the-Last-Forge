import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.save.CampaignSave;
import gearsmith.game.save.PlatformSave;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Kiểm thử bootstrap dùng bởi launcher phát hành với tệp lưu riêng. */
public final class ReviewProduction extends ApplicationAdapter {
    private final DesktopSaveStore active, legacy;
    private final String legacyData;
    private GearsmithGame game;
    private int pressed = -1;

    private ReviewProduction(Path output, Path source) {
        active = new DesktopSaveStore(output.resolve("platformer.json"));
        legacy = new DesktopSaveStore(output.resolve("campaign-r5.json"));
        if (active.read() != null || legacy.read() != null) throw new IllegalArgumentException("Cần thư mục đầu ra mới");
        legacyData = source == null ? null : new DesktopSaveStore(source).read();
        if (source != null && legacyData == null) throw new IllegalArgumentException("Thiếu bản lưu R5 để kiểm chuyển đổi");
        if (legacyData != null) legacy.write(legacyData);
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(960, 540);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewProduction(Paths.get(args[0]), args.length > 1 ? Paths.get(args[1]) : null), config);
    }

    @Override public void create() {
        boot();
        Input input = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed", "isKeyPressed" -> pressed == (int) args[0];
                default -> method.invoke(input, args);
            });
    }

    private void boot() {
        game = GearsmithGame.platformerCampaign(active, legacy);
        game.create();
        game.resize(960, 540);
    }

    private void tap(int key) {
        pressed = key;
        game.render();
        pressed = -1;
        game.render();
    }

    private void screen(String expected) {
        String current = ReviewBench.get(game, "screen").toString();
        require(expected.equals(current), "Màn hình " + expected + " · thực tế " + current);
    }

    private void continueFromMenu() {
        tap(Input.Keys.DOWN);
        tap(Input.Keys.ENTER);
        screen("PLATFORMER_ROOM");
    }

    @Override public void render() {
        screen("MENU");
        if (legacyData == null) {
            tap(Input.Keys.ENTER);
            screen("INTRO");
            tap(Input.Keys.SPACE);
            screen("CLASS_SELECTION");
            tap(Input.Keys.RIGHT);
            tap(Input.Keys.ENTER);
            screen("AWAKENING");
            tap(Input.Keys.SPACE);
            screen("PLATFORMER_ROOM");
            PlatformSave started = PlatformSave.parse(active.read());
            require("camp".equals(started.scene) && "hero.runebound".equals(started.hero)
                && started.hasStoryFlag("intro_seen") && started.hasStoryFlag("awakening_seen") && started.tutorialProgress == 0,
                "Chơi mới qua intro và chọn lớp phải lưu vào Trại platformer");
        } else {
            require(active.read() == null, "Khởi động không tự ghi bản chuyển đổi");
            continueFromMenu();
            CampaignSave source = CampaignSave.parse(legacyData);
            PlatformSave migrated = PlatformSave.parse(active.read());
            require(source.hero.equals(migrated.hero) && source.checkpoint.equals(migrated.scene)
                && source.experience == migrated.experience && source.gold == migrated.economy.gold
                && source.items.equals(migrated.economy.items) && migrated.enemies.size() == source.defeated.length,
                "Save chuyển đổi giữ lớp, cảnh, XP, xu, túi và địch đã hạ");
            require(legacyData.equals(legacy.read()), "Bản lưu R5 nguồn phải giữ nguyên từng byte");
        }
        String written = active.read();
        game.dispose();
        boot();
        continueFromMenu();
        require(written.equals(active.read()), "Tiếp tục sử dụng đúng tệp platformer hiện hành");
        if (legacyData != null) {
            active.write("{}");
            game.dispose();
            boot();
            tap(Input.Keys.DOWN);
            tap(Input.Keys.ENTER);
            screen("MENU");
            require("{}".equals(active.read()) && legacyData.equals(legacy.read()), "Save lỗi phải giữ cả hai tệp và khóa Tiếp tục");
        }
        System.out.println(legacyData == null ? "PASS Desktop Chơi mới và Tiếp tục mặc định" : "PASS Desktop chuyển save R5 và từ chối slot lỗi");
        Gdx.app.exit();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void dispose() { game.dispose(); }
}
