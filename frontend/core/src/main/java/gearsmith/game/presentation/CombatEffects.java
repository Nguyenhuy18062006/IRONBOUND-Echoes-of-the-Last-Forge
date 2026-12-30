package gearsmith.game.presentation;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R521Assets;
import java.util.ArrayList;

/** Hiệu ứng tại điểm phát sinh sự kiện. Tọa độ Y ở adapter này tăng lên. */
public final class CombatEffects {
    private final R521Assets art;
    private final ArrayList<Effect> active = new ArrayList<>();
    private final float[] offset = new float[2];

    public CombatEffects(R521Assets art) {
        this.art = art;
    }

    public void emit(String event, String variant, float x, float y, int facing) {
        emit(event, variant, x, y, facing, null, 0, 0, 0);
    }

    public void emit(String event, String variant, float x, float y, int facing, JsonValue pose,
                     float time, float duration, float height) {
        JsonValue variants = art.events().get(event);
        if (variants == null) return;
        JsonValue effects = variants.get(variant);
        if (effects == null) effects = variants.get("*");
        if (effects == null) return;
        for (JsonValue binding : effects) {
            JsonValue fallback = binding.require("offset");
            if (!art.socketOffset(pose, binding.getString("socket", null), time, duration, height, facing, offset)) {
                offset[0] = facing * fallback.getFloat(0);
                offset[1] = fallback.getFloat(1);
            }
            active.add(new Effect(binding, x + offset[0], y + offset[1], facing));
        }
    }

    public void advance(float step) {
        for (int i = active.size() - 1; i >= 0; i--) {
            Effect effect = active.get(i);
            effect.time += step;
            if (effect.time >= effect.duration) active.remove(i);
        }
    }

    public void clear() { active.clear(); }

    public void draw(SpriteBatch batch, boolean foreground, boolean reduceFlash) {
        float color = batch.getPackedColor();
        batch.setColor(1, 1, 1, reduceFlash ? 0.38f : 1);
        for (Effect effect : active) {
            if (effect.foreground == foreground) {
                art.drawClip(batch, effect.asset, effect.clip, effect.time, effect.duration,
                    effect.x, effect.y, effect.height, effect.facing);
            }
        }
        batch.setPackedColor(color);
    }

    private static final class Effect {
        final String asset, clip;
        final float x, y, duration, height;
        final int facing;
        final boolean foreground;
        float time;

        Effect(JsonValue data, float x, float y, int facing) {
            this.x = x;
            this.y = y;
            this.facing = facing;
            asset = data.getString("asset");
            clip = data.getString("clip");
            duration = data.getFloat("durationMs") / 1000f;
            height = data.getFloat("height");
            foreground = "front".equals(data.getString("layer"));
        }
    }
}
