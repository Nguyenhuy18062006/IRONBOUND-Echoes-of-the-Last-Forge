import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import gearsmith.desktop.DesktopSaveStore;
import gearsmith.game.GearsmithGame;
import gearsmith.game.audio.R5Audio;
import gearsmith.game.ui.GameSettings;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Map;

/** Kiểm tra luồng âm thanh khi nạp cảnh bằng fixture LWJGL3 với OpenAL bật. */
public final class ReviewCampaignAudio extends ApplicationAdapter {
    private final GearsmithGame game;

    private ReviewCampaignAudio(Path output) {
        game = GearsmithGame.platformerCampaign(new DesktopSaveStore(output.resolve("audio-qa.json")), null);
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setPreferencesConfig(args[0] + "/prefs/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewCampaignAudio(Path.of(args[0])), config);
    }

    @Override public void create() { game.create(); }

    @Override public void render() {
        R5Audio audio = (R5Audio) ReviewBench.get(game, "audio");
        GameSettings settings = (GameSettings) ReviewBench.get(game, "settings");
        for (R5Audio.Bus bus : R5Audio.Bus.values()) settings.adjust(bus, 10);

        open("camp");
        Music camp = loop(audio, "music", "music_camp");
        Music ambience = loop(audio, "ambience", "amb_camp");
        audio.update(1.1f);
        require(camp.getVolume() > 0 && ambience.getVolume() > 0, "Nhạc và âm nền phải phát tại Trại");

        settings.adjust(R5Audio.Bus.MUSIC, -10);
        audio.update(0.1f);
        require(camp.getVolume() == 0 && ambience.getVolume() > 0, "Thanh Nhạc chỉ thay đổi bus nhạc");
        settings.adjust(R5Audio.Bus.MUSIC, 10);

        open("dungeon_entry");
        Object musicLayer = ReviewBench.get(audio, "music");
        Object outgoing = ReviewBench.get(musicLayer, "outgoing");
        require(outgoing != null && ReviewBench.get(outgoing, "music") == camp, "Qua chương phải fade nhạc Trại");
        Music dungeon = loop(audio, "music", "music_chapter_i");
        loop(audio, "ambience", "amb_chapter_i");
        open("holding_hall");
        require(loop(audio, "music", "music_chapter_i") == dungeon, "Qua phòng cùng chương phải giữ track đang phát");
        audio.update(1.1f);
        require(ReviewBench.get(musicLayer, "outgoing") == null, "Track cũ phải được giải phóng sau fade");

        String[] scenes = {"forest_entry", "mine_entry", "city_street", "last_forge_entry"};
        String[] chapters = {"ii", "iii", "iv", "v"};
        for (int i = 0; i < scenes.length; i++) {
            open(scenes[i]);
            loop(audio, "music", "music_chapter_" + chapters[i]);
            loop(audio, "ambience", "amb_chapter_" + chapters[i]);
            audio.update(1.1f);
        }

        open("camp");
        loop(audio, "music", "music_camp");
        loop(audio, "ambience", "amb_camp");
        audio.play("rune.earth");
        audio.play("ui.select");
        Map<?, ?> sounds = (Map<?, ?>) ReviewBench.get(audio, "sounds");
        require(sounds.get("rune_earth") != null && sounds.get("ui_click") != null, "SFX phải nạp qua audio dùng chung");

        invoke("openMenu", new Class<?>[0]);
        audio.update(1.1f);
        for (String layer : new String[] {"music", "ambience"}) {
            Object loops = ReviewBench.get(audio, layer);
            require(ReviewBench.get(loops, "current") == null && ReviewBench.get(loops, "outgoing") == null,
                "Về menu phải tắt vòng lặp " + layer);
        }
        System.out.println("PASS OpenAL: Trại, năm chương, crossfade, bus nhạc và SFX");
        Gdx.app.exit();
    }

    private Music loop(R5Audio audio, String layer, String expected) {
        Object current = ReviewBench.get(ReviewBench.get(audio, layer), "current");
        require(current != null && expected.equals(ReviewBench.get(current, "id")), "Thiếu track " + expected);
        Music music = (Music) ReviewBench.get(current, "music");
        require(music.isPlaying(), "Track chưa phát: " + expected);
        return music;
    }

    private void open(String scene) { invoke("openPlatformerRoom", new Class<?>[] {String.class}, scene); }

    private void invoke(String name, Class<?>[] parameters, Object... arguments) {
        try {
            Method method = GearsmithGame.class.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            method.invoke(game, arguments);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Không chạy được fixture " + name, error);
        }
    }

    private void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @Override public void dispose() { game.dispose(); }
}
