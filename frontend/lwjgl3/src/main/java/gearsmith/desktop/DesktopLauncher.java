package gearsmith.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Files;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.GearsmithGame;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

public final class DesktopLauncher {
    public static void main(String[] args) {
        List<String> options = Arrays.asList(args);
        launch(options.contains("--developer"), options.contains("--platformer-preview"));
    }

    static void launch(boolean developer) {
        launch(developer, false);
    }

    private static void launch(boolean developer, boolean preview) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("IRONBOUND: Echoes of the Last Forge"
            + (preview ? " [R5.3.2 Platformer Preview]" : developer ? " [Developer Mode]" : ""));
        JsonValue manifest = new JsonReader().parse(new Lwjgl3Files().classpath("r5/assets.json"));
        String[] icons = manifest.require("windowIcons").asStringArray();
        for (int i = 0; i < icons.length; i++) icons[i] = "r5/" + icons[i];
        config.setWindowIcon(Files.FileType.Classpath, icons);
        config.setWindowedMode(960, 540);
        config.setPauseWhenLostFocus(true);
        config.useVsync(true);
        config.setForegroundFPS(60);
        DesktopSaveStore platformer = new DesktopSaveStore(Paths.get(System.getProperty("user.home"), ".ironbound", "platformer-r532.json"));
        DesktopSaveStore legacy = new DesktopSaveStore(Paths.get(System.getProperty("user.home"), ".ironbound", "campaign-r5.json"));
        GearsmithGame game = preview ? GearsmithGame.platformerPreview(developer, platformer)
            : developer ? new GearsmithGame(true, null, legacy) : GearsmithGame.platformerCampaign(platformer, legacy);
        new Lwjgl3Application(game, config);
    }
}
