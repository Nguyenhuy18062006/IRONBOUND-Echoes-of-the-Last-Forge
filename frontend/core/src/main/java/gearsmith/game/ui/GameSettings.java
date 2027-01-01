package gearsmith.game.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;
import gearsmith.game.audio.R5Audio.Bus;
import gearsmith.game.presentation.ForgeLighting;

public final class GameSettings {

    private static final int[] WIDTHS = {960, 1280, 1920};
    private static final int[] HEIGHTS = {540, 720, 1080};
    private static final String[] KEYS = {"master", "music", "effects", "ambience", "ui"};
    private static final int[] FPS_LIMITS = {30, 60, 120, 0};
    private final Preferences preferences = Gdx.app.getPreferences("ironbound-r5-settings");
    private final int[] levels = new int[Bus.values().length];
    private int resolution;
    private boolean fullscreen;
    private boolean subtitles;
    private ForgeLighting.Mode lighting;
    private boolean effects, reducedFlash, vsync, hints;
    private int shake, frameLimit, hudScale;

    public GameSettings() {
        for (Bus bus : Bus.values()) {
            int index = bus.ordinal();
            levels[index] = Math.max(0, Math.min(10, preferences.getInteger(KEYS[index], 10)));
        }
        resolution = Math.max(0, Math.min(WIDTHS.length - 1, preferences.getInteger("resolution", 0)));
        fullscreen = preferences.getBoolean("fullscreen", false);
        subtitles = preferences.getBoolean("subtitles", true);
        int mode = Math.max(0, Math.min(ForgeLighting.Mode.values().length - 1, preferences.getInteger("lighting", ForgeLighting.Mode.LITE.ordinal())));
        lighting = ForgeLighting.Mode.values()[mode];
        effects = preferences.getBoolean("vfx", true);
        reducedFlash = preferences.getBoolean("reducedFlash", false);
        vsync = preferences.getBoolean("vsync", true);
        hints = preferences.getBoolean("hints", true);
        shake = Math.max(0, Math.min(4, preferences.getInteger("shake", 4)));
        frameLimit = Math.max(0, Math.min(FPS_LIMITS.length - 1, preferences.getInteger("fps", 1)));
        hudScale = Math.max(8, Math.min(10, preferences.getInteger("hudScale", 10)));
    }

    public static boolean desktop() {
        return Gdx.app.getType() == Application.ApplicationType.Desktop;
    }

    public boolean fullscreen() { return fullscreen; }

    public String resolution() {
        return desktop() ? Gdx.graphics.getWidth() + " x " + Gdx.graphics.getHeight() : "Theo cửa sổ trình duyệt";
    }

    public int percent(Bus bus) { return 10 * levels[bus.ordinal()]; }

    public boolean subtitles() { return subtitles; }
    public ForgeLighting.Mode lighting() { return lighting; }
    public boolean effects() { return effects; }
    public boolean reducedFlash() { return reducedFlash; }
    public boolean vsync() { return vsync; }
    public boolean hints() { return hints; }
    public int fpsLimit() { return FPS_LIMITS[frameLimit]; }
    public float shake() { return shake / 4f; }
    public float hudScale() { return hudScale / 10f; }

    public void changeLighting(int direction) {
        ForgeLighting.Mode[] modes = ForgeLighting.Mode.values();
        lighting = modes[(lighting.ordinal() + direction + modes.length) % modes.length];
        preferences.putInteger("lighting", lighting.ordinal()).flush();
    }

    public void toggleEffects() { effects = !effects; preferences.putBoolean("vfx", effects).flush(); }
    public void toggleFlash() { reducedFlash = !reducedFlash; preferences.putBoolean("reducedFlash", reducedFlash).flush(); }
    public void toggleHints() { hints = !hints; preferences.putBoolean("hints", hints).flush(); }

    public void changeShake(int direction) {
        shake = Math.max(0, Math.min(4, shake + direction));
        preferences.putInteger("shake", shake).flush();
    }

    public void changeHudScale(int direction) {
        hudScale = Math.max(8, Math.min(10, hudScale + direction));
        preferences.putInteger("hudScale", hudScale).flush();
    }

    public void changeFps(int direction) {
        if (!desktop()) return;
        frameLimit = (frameLimit + direction + FPS_LIMITS.length) % FPS_LIMITS.length;
        Gdx.graphics.setForegroundFPS(fpsLimit());
        preferences.putInteger("fps", frameLimit).flush();
    }

    public void toggleVsync() {
        if (!desktop()) return;
        vsync = !vsync;
        Gdx.graphics.setVSync(vsync);
        preferences.putBoolean("vsync", vsync).flush();
    }

    public float gain(Bus bus) {
        float master = levels[Bus.MASTER.ordinal()] / 10f;
        return bus == Bus.MASTER ? master : master * levels[bus.ordinal()] / 10f;
    }

    public void adjust(Bus bus, int direction) {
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
        if (desktop()) {
            Gdx.graphics.setVSync(vsync);
            Gdx.graphics.setForegroundFPS(fpsLimit());
        }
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
