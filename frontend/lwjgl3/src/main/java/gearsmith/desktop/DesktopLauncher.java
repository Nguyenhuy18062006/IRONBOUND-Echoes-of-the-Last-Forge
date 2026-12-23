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

public final class DesktopLauncher {
    public static void main(String[] args) {
        launch(Arrays.asList(args).contains("--developer"));
    }

    static void launch(boolean developer) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("IRONBOUND: Echoes of the Last Forge" + (developer ? " [Developer Mode]" : ""));
        JsonValue manifest = new JsonReader().parse(new Lwjgl3Files().classpath("r5/assets.json"));
        String[] icons = manifest.require("windowIcons").asStringArray();
        for (int i = 0; i < icons.length; i++) icons[i] = "r5/" + icons[i];
        config.setWindowIcon(Files.FileType.Classpath, icons);
        config.setWindowedMode(960, 540);
        config.useVsync(true);
        config.setForegroundFPS(60);
        DesktopSaveStore saves = new DesktopSaveStore(Paths.get(System.getProperty("user.home"), ".ironbound", "campaign-r5.json"));
        new Lwjgl3Application(new GearsmithGame(developer, null, saves), config);
    }
}
