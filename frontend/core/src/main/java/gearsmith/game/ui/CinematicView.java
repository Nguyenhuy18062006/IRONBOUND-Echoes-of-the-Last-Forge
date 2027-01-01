package gearsmith.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;

public final class CinematicView {
    private static final Color CAPTION = new Color(0.035f, 0.023f, 0.02f, 0.87f);
    private final R5Assets assets;
    private final Texture pixel;
    private final R5MenuArt menu;
    private final GameSettings settings;
    private final Rectangle skip;
    private final int width, height;
    private JsonValue sequence, shot;
    private float elapsed;

    public CinematicView(R5Assets assets, Texture pixel, R5MenuArt menu, GameSettings settings, int width, int height) {
        this.assets = assets;
        this.pixel = pixel;
        this.menu = menu;
        this.settings = settings;
        this.width = width;
        this.height = height;
        skip = new Rectangle(width - 148, 22, 121, 30);
    }

    public void start(String id) {
        sequence = assets.manifest().require("cinematics").require(id);
        JsonValue profiles = sequence.get("profiles");
        JsonValue profile = profiles == null ? sequence : profiles.require(GameSettings.desktop() ? "desktopFull" : "webDemo");
        JsonValue shots = profile.require("shots");
        for (JsonValue entry : shots) picture(entry);
        shot = shots.child;
        elapsed = 0;
    }

    public String update(float seconds, Vector2 pointer) {
        if (sequence.getBoolean("skippable", false)
            && (Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || (skip.contains(pointer) && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)))) shot = null;
        elapsed += seconds * 1000;
        while (shot != null && elapsed >= shot.getInt("durationMs")) {
            elapsed -= shot.getInt("durationMs");
            shot = shot.next;
        }
        return shot == null ? sequence.getString("setsFlag") : null;
    }

    public void draw(SpriteBatch batch, BitmapFont font, Vector2 pointer) {
        Texture image = picture(shot);
        JsonValue camera = shot.require("camera");
        JsonValue start = camera.require("start"), end = camera.require("end");
        float t = MathUtils.clamp(elapsed / shot.getInt("durationMs"), 0, 1);
        float scale = Math.max(width / (float) image.getWidth(), height / (float) image.getHeight())
            * mix(start, end, 2, t);
        float w = image.getWidth() * scale, h = image.getHeight() * scale;
        float x = MathUtils.clamp(width / 2f - w * mix(start, end, 0, t), width - w, 0);
        float y = MathUtils.clamp(height / 2f - h * (1 - mix(start, end, 1, t)), height - h, 0);
        batch.draw(image, x, y, w, h);

        JsonValue transition = shot.get("transitionIn");
        if (transition != null && "fade".equals(transition.getString("type"))) {
            float duration = transition.getFloat("durationMs");
            if (elapsed < duration) {
                batch.setColor(0, 0, 0, 1 - elapsed / duration);
                batch.draw(pixel, 0, 0, width, height);
                batch.setColor(Color.WHITE);
            }
        }
        if (settings.subtitles()) drawCaption(batch, menu.heading());
        if (sequence.getBoolean("skippable", false)) {
            menu.button(batch, font, skip, "Space: Bỏ qua", true, false, skip.contains(pointer), false);
        }
    }

    private void drawCaption(SpriteBatch batch, BitmapFont font) {
        for (JsonValue subtitle : shot.require("subtitles")) {
            if (elapsed < subtitle.getInt("startMs") || elapsed >= subtitle.getInt("endMs")) continue;
            batch.setColor(CAPTION);
            batch.draw(pixel, 92, 65, width - 184, 55);
            batch.setColor(Color.WHITE);
            font.setColor(Color.WHITE);
            UiFonts.size(font, 1.12f);
            font.draw(batch, subtitle.getString("textVi"), 112, 99, width - 224, Align.center, true);
            return;
        }
    }

    private Texture picture(JsonValue entry) {
        String id = entry.getString("asset");
        return assets.picture(assets.manifest().require("stills").has(id) ? "stills" : "backgrounds", id);
    }

    private static float mix(JsonValue start, JsonValue end, int channel, float t) {
        return MathUtils.lerp(start.getFloat(channel), end.getFloat(channel), t);
    }
}
