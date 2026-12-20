package gearsmith.game.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

public final class PreferenceSaveStore implements SaveStore {
    private static final String SLOT = "campaign";
    private final Preferences preferences = Gdx.app.getPreferences("ironbound-r5-campaign");

    @Override
    public String read() {
        return preferences.contains(SLOT) ? preferences.getString(SLOT) : null;
    }

    @Override
    public void write(String json) {
        preferences.putString(SLOT, json).flush();
    }
}
