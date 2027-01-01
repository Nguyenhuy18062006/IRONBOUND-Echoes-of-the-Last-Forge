package gearsmith.game.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Disposable;

/** Hai mặt chữ dùng chung cho vòng đời ứng dụng. Atlas có mật độ 2 pixel trên một đơn vị UI. */
public final class UiFonts implements Disposable {
    private static final float ATLAS_SCALE = 0.5f;
    private static final float HUD_SCALE = 1.20f;
    private final BitmapFont body = load("noto-sans-ui");
    private final BitmapFont heading = load("cormorant-ui");

    private static BitmapFont load(String name) {
        BitmapFont font = new BitmapFont(Gdx.files.internal("fonts/" + name + ".fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        font.setUseIntegerPositions(false);
        size(font, 1);
        return font;
    }

    public BitmapFont body() { return body; }
    public BitmapFont heading() { return heading; }

    public static void size(BitmapFont font, float scale) {
        font.getData().setScale(scale * ATLAS_SCALE);
    }

    public static void hudSize(BitmapFont font, float scale) { size(font, scale * HUD_SCALE); }

    public static void fit(BitmapFont font, GlyphLayout layout, String text, float width) {
        layout.setText(font, text);
        if (layout.width <= width) return;
        float scale = font.getData().scaleX * width / layout.width;
        font.getData().setScale(scale);
        layout.setText(font, text);
    }

    public static void fitBlock(BitmapFont font, GlyphLayout layout, String text, Color color,
                                float width, float height, int align) {
        layout.setText(font, text, color, width, align, true);
        if (layout.height <= height) return;
        font.getData().setScale(font.getData().scaleX * height / layout.height);
        layout.setText(font, text, color, width, align, true);
    }

    @Override public void dispose() {
        body.dispose();
        heading.dispose();
    }
}
