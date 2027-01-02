package gearsmith.web;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.gwt.GwtApplication;
import com.badlogic.gdx.backends.gwt.GwtApplicationConfiguration;
import com.google.gwt.dom.client.Element;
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
        Element container = RootPanel.get("game").getElement();
        boolean developer = "true".equals(container.getAttribute("data-developer-mode"));
        if (developer) setLogLevel(LOG_INFO);
        GearsmithGame game = developer ? GearsmithGame.developerPlatformer()
            : GearsmithGame.platformerCampaign(null, null);
        clearInputOnBlur(game);
        return game;
    }

    private native void clearInputOnBlur(GearsmithGame game) /*-{
        $wnd.addEventListener("blur", $entry(function () {
            game.@gearsmith.game.GearsmithGame::pause()();
        }));
    }-*/;

}
