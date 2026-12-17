package gearsmith.web;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.gwt.GwtApplication;
import com.badlogic.gdx.backends.gwt.GwtApplicationConfiguration;
import com.google.gwt.user.client.ui.RootPanel;
import gearsmith.game.GearsmithGame;

public final class WebLauncher extends GwtApplication {
    @Override
    public GwtApplicationConfiguration getConfig() {
        GwtApplicationConfiguration config = new GwtApplicationConfiguration(960, 540);
        config.rootPanel = RootPanel.get("game");
        return config;
    }

    @Override
    public ApplicationListener createApplicationListener() {
        return "true".equals(RootPanel.get("game").getElement().getAttribute("data-report-runs"))
            ? new GearsmithGame(this::publishResult) : new GearsmithGame();
    }

    private native void publishResult(boolean won, int gold, int wave, int durationMs) /*-{
        $wnd.dispatchEvent(new $wnd.CustomEvent("gearsmith:run-finished", {
            detail: { won: won, gold: gold, wave: wave, durationMs: durationMs }
        }));
    }-*/;
}
