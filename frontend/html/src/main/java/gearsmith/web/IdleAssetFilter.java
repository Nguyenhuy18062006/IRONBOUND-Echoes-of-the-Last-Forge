package gearsmith.web;

import com.badlogic.gdx.backends.gwt.preloader.DefaultAssetFilter;

/** Decks idle của Web được yêu cầu khi nhân vật hiện hành sử dụng. */
public final class IdleAssetFilter extends DefaultAssetFilter {
    @Override public boolean preload(String file) {
        String path = file.replace('\\', '/');
        return !path.startsWith("r53/idle532/") && !path.contains("/r53/idle532/") && super.preload(file);
    }
}
