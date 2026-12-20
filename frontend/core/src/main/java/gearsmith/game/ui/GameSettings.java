package gearsmith.game.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;

public final class GameSettings {
    public enum Volume { MASTER, MUSIC, EFFECTS, AMBIENCE }

    private static final int[] WIDTHS = {960, 1280, 1920};
    private static final int[] HEIGHTS = {540, 720, 1080};
    private static final String[] KEYS = {"master", "music", "effects", "ambience"};
    private final Preferences preferences = Gdx.app.getPreferences("ironbound-r5-settings");
    private final int[] levels = new int[Volume.values().length];
    private int resolution;
    private boolean fullscreen;
    private boolean subtitles;

    public GameSettings() {
        for (Volume bus : Volume.values()) {
            int index = bus.ordinal();
            levels[index] = Math.max(0, Math.min(10, preferences.getInteger(KEYS[index], 10)));
        }
        resolution = Math.max(0, Math.min(WIDTHS.length - 1, preferences.getInteger("resolution", 0)));
        fullscreen = preferences.getBoolean("fullscreen", false);
        subtitles = preferences.getBoolean("subtitles", true);
    }

    public static boolean desktop() {
        return Gdx.app.getType() == Application.ApplicationType.Desktop;
    }

    public boolean fullscreen() { return fullscreen; }

    public String resolution() {
        return desktop() ? Gdx.graphics.getWidth() + " x " + Gdx.graphics.getHeight() : "Theo cửa sổ trình duyệt";
    }

    public int percent(Volume bus) { return 10 * levels[bus.ordinal()]; }

    public boolean subtitles() { return subtitles; }

    public float gain(Volume bus) {
        float master = levels[Volume.MASTER.ordinal()] / 10f;
        return bus == Volume.MASTER ? master : master * levels[bus.ordinal()] / 10f;
    }

    public void adjust(Volume bus, int direction) {
        int index = bus.ordinal();
        levels[index] = Math.max(0, Math.min(10, levels[index] + direction));
        preferences.putInteger(KEYS[index], levels[index]).flush();
    }

    public void toggleSubtitles() {
        subtitles = !subtitles;
        preferences.putBoolean("subtitles", subtitles).flush();
    }

    public boolean changeResolution(int direction) {
        int next = (currentResolutionIndex() + direction + WIDTHS.length) % WIDTHS.length;
        return applyDisplay(next, fullscreen);
    }

    public boolean toggleFullscreen() {
        return applyDisplay(currentResolutionIndex(), !fullscreen);
    }

    public void restoreDisplay() {
        if (desktop() && (preferences.contains("resolution") || fullscreen)) applyDisplay(resolution, fullscreen);
    }

    private int currentResolutionIndex() {
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        for (int i = 0; i < WIDTHS.length; i++) {
            if (width == WIDTHS[i] && height == HEIGHTS[i]) return i;
        }
        return resolution;
    }

    private boolean applyDisplay(int index, boolean full) {
        if (!desktop()) return false;
        boolean changed;
        if (full) {
            Graphics.DisplayMode best = null;
            for (Graphics.DisplayMode mode : Gdx.graphics.getDisplayModes()) {
                if (mode.width == WIDTHS[index] && mode.height == HEIGHTS[index]
                    && (best == null || mode.refreshRate > best.refreshRate)) best = mode;
            }
            changed = best != null && Gdx.graphics.setFullscreenMode(best);
        } else {
            changed = Gdx.graphics.setWindowedMode(WIDTHS[index], HEIGHTS[index]);
        }
        if (changed) {
            resolution = index;
            fullscreen = full;
            preferences.putInteger("resolution", resolution).putBoolean("fullscreen", fullscreen).flush();
        }
        return changed;
    }
}
