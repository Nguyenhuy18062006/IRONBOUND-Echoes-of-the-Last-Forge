package gearsmith.game.presentation;

import java.util.Arrays;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Hiển thị lượng HP mất đi từ kết quả mô phỏng chiến đấu. */
public final class DamageNumbers {
    private static final int CAPACITY = 24;
    private static final float LIFETIME = 0.58f;
    private final float[] x = new float[CAPACITY], y = new float[CAPACITY], lifetime = new float[CAPACITY];
    private final boolean[] incoming = new boolean[CAPACITY];
    private final String[] labels = new String[CAPACITY];
    private final GlyphLayout text = new GlyphLayout();
    private int next;

    public void clear() { Arrays.fill(lifetime, 0); }

    public void advance(float step) {
        for (int i = 0; i < CAPACITY; i++) lifetime[i] = Math.max(0, lifetime[i] - step);
    }

    public void emit(int points, float atX, float atY, boolean hurtPlayer) {
        if (points <= 0) return;
        x[next] = atX;
        y[next] = atY;
        lifetime[next] = LIFETIME;
        incoming[next] = hurtPlayer;
        labels[next] = Integer.toString(points);
        next = (next + 1) % CAPACITY;
    }

    public void draw(SpriteBatch batch, BitmapFont font, float scale) {
        UiFonts.hudSize(font, scale);
        for (int i = 0; i < CAPACITY; i++) {
            if (lifetime[i] == 0) continue;
            float alpha = Math.min(1, lifetime[i] / 0.19f);
            if (incoming[i]) font.setColor(1, 0.58f, 0.49f, alpha);
            else font.setColor(1, 0.88f, 0.69f, alpha);
            text.setText(font, labels[i]);
            font.draw(batch, text, x[i] - text.width * 0.5f, y[i] + 32 * (LIFETIME - lifetime[i]));
        }
    }
}
