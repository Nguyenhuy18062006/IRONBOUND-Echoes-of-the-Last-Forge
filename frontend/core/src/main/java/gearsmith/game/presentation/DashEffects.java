package gearsmith.game.presentation;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R521Assets;

/** Lưu vị trí và frame atlas cùng tick để vẽ lại chính tư thế đã đi qua. */
public final class DashEffects {
    private static final float ECHO_SECONDS = 0.118f, SAMPLE_SECONDS = 1f / 30f;
    private static final Color[] ACCENTS = {
        Color.valueOf("dca268"), Color.valueOf("9ed3dd"), Color.valueOf("bbc7ba"), Color.valueOf("79c6c4")
    };
    private final Echo[] echoes = {new Echo(), new Echo(), new Echo()};
    private int next, style, facing;
    private float age, sampleDelay, sampleX;
    private boolean air;

    public void clear() {
        for (Echo echo : echoes) echo.binding = null;
    }

    public void start(int hero, int direction, boolean airborne) {
        clear();
        style = hero;
        facing = direction;
        air = airborne;
        age = sampleDelay = 0;
        next = 0;
    }

    public void advance(float step) {
        age += step;
        sampleDelay = Math.max(0, sampleDelay - step);
        for (Echo echo : echoes) echo.age += step;
    }

    public boolean ready(float x) {
        return sampleDelay <= 0.0001f && (echoes[(next + echoes.length - 1) % echoes.length].binding == null
            || Math.abs(x - sampleX) >= 12);
    }

    public void sample(JsonValue binding, int frame, float x, float y, int direction) {
        Echo echo = echoes[next];
        echo.binding = binding;
        echo.frame = frame;
        echo.x = sampleX = x;
        echo.y = y;
        echo.facing = direction;
        echo.age = 0;
        next = (next + 1) % echoes.length;
        sampleDelay = SAMPLE_SECONDS;
    }

    public void draw(SpriteBatch batch, Texture pixel, R521Assets art, float heroHeight, float currentX, boolean reduced) {
        float oldColor = batch.getPackedColor();
        Color accent = ACCENTS[style];
        for (int i = 0; i < echoes.length; i++) {
            Echo echo = echoes[(next + i) % echoes.length];
            if (echo.binding == null || echo.age >= ECHO_SECONDS || Math.abs(echo.x - currentX) < 16) continue;
            float fade = 1 - echo.age / ECHO_SECONDS;
            batch.setColor(accent.r, accent.g, accent.b, fade * (reduced ? 0.12f : 0.25f));
            art.drawBinding(batch, echo.binding, echo.frame, echo.x, echo.y, heroHeight, echo.facing);
            drawLines(batch, pixel, echo, accent, fade, reduced);
        }
        batch.setPackedColor(oldColor);
    }

    public void drawDevice(SpriteBatch batch, Texture pixel, float x, float y, boolean reduced) {
        if (age < 0.018f || age >= 0.086f) return;
        float fade = 1 - age / 0.10f;
        float previous = batch.getPackedColor();
        batch.setColor(0.62f, 0.92f, 0.91f, fade * (reduced ? 0.22f : 0.62f));
        batch.draw(pixel, x + facing * 2, y + 2, 2, 1);
        batch.draw(pixel, x + facing * 4, y + 4, 1, 2);
        batch.setColor(0.78f, 0.81f, 0.80f, fade * (reduced ? 0.15f : 0.35f));
        batch.draw(pixel, x - 1, y + 5 + age * 28, 3, 2);
        batch.setPackedColor(previous);
    }

    private void drawLines(SpriteBatch batch, Texture pixel, Echo echo, Color accent, float fade, boolean reduced) {
        float strength = fade * (reduced ? 0.16f : 0.44f);
        int count = air ? 2 : 1;
        for (int i = 0; i < count; i++) {
            float length = (style == 2 ? 39 : 28) * fade + i * 6;
            float start = echo.x - echo.facing * (25 + i * 28 + echo.age * 105);
            float y = echo.y + (air ? 32 + i * 61 : 11 + 9 * style);
            batch.setColor(accent.r, accent.g, accent.b, strength);
            batch.draw(pixel, start - (echo.facing > 0 ? length : 0), y, length, 1);
        }
    }

    private static final class Echo {
        JsonValue binding;
        int frame, facing;
        float x, y, age;
    }
}
