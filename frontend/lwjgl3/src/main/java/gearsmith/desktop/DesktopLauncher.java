package gearsmith.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import gearsmith.game.GearsmithGame;
import java.util.Arrays;

public final class DesktopLauncher {
    public static void main(String[] args) {
        boolean developer = Arrays.asList(args).contains("--developer");
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("IRONBOUND: Echoes of the Last Forge" + (developer ? " [Developer Mode]" : ""));
        config.setWindowedMode(960, 540);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new GearsmithGame(developer, null), config);
    }
}
