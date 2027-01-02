package gearsmith.web;

import com.badlogic.gdx.backends.gwt.preloader.DefaultAssetFilter;
import gearsmith.game.assets.R521Assets;

/** Decks idle của Web được yêu cầu khi nhân vật hiện hành sử dụng. */
public final class IdleAssetFilter extends DefaultAssetFilter {
    @Override public boolean preload(String file) {
        String path = file.replace('\\', '/');
        String asset = path.startsWith("assets/") ? path.substring("assets/".length()) : path;
        return !R521Assets.idlePage(asset) && super.preload(file);
    }
}
