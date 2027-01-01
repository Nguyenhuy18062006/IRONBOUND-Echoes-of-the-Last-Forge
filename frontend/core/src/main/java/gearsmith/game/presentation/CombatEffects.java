package gearsmith.game.presentation;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R521Assets;
import java.util.ArrayList;

/** Hiệu ứng tại điểm phát sinh sự kiện. Tọa độ Y ở adapter này tăng lên. */
public final class CombatEffects {
    private final R521Assets art;
    private final ArrayList<Effect> active = new ArrayList<>();
    private final ArrayList<Effect> recycled = new ArrayList<>();
    private final float[] offset = new float[2];

    public CombatEffects(R521Assets art) {
        this.art = art;
    }

    public void emit(String event, String variant, float x, float y, int facing) {
        emit(event, variant, x, y, facing, null, 0, 0, 0);
    }

    public void emit(String event, String variant, float x, float y, int facing, JsonValue pose,
                     float time, float duration, float height) {
        emit(event, variant, x, y, facing, pose, time, duration, height, false);
    }

    public void emitAt(String event, String variant, float x, float y, int facing) {
        emit(event, variant, x, y, facing, null, 0, 0, 0, true);
    }

    private void emit(String event, String variant, float x, float y, int facing, JsonValue pose,
                      float time, float duration, float height, boolean resolved) {
        JsonValue variants = art.events().get(event);
        if (variants == null) return;
        JsonValue effects = variants.get(variant);
        if (effects == null) effects = variants.get("*");
        if (effects == null) return;
        for (JsonValue binding : effects) {
            if (resolved) {
                offset[0] = offset[1] = 0;
            } else if (!art.socketOffset(pose, binding.getString("socket", null), time, duration, height, facing, offset)) {
                JsonValue fallback = binding.require("offset");
                offset[0] = facing * fallback.getFloat(0);
                offset[1] = fallback.getFloat(1);
            }
            play(binding, x + offset[0], y + offset[1], facing, binding.getFloat("durationMs") / 1000f,
                binding.getFloat("height"), "front".equals(binding.getString("layer")),
                resolved && "add".equals(binding.getString("blend", "")));
        }
    }

    public void emitClip(JsonValue binding, float x, float y, int facing, float height) {
        play(binding, x, y, facing, 0.24f, height, true, false);
    }

    public boolean emitSuggested(String event, JsonValue pose, float x, float y, int facing,
                                 float time, float duration, float height) {
        JsonValue binding = art.suggestedEffect(pose, event);
        if (binding == null) return false;
        String anchor = binding.getString("anchor");
        if (!("muzzle".equals(anchor) || "release".equals(anchor) || "weapon_grip".equals(anchor))
            || !art.socketOffset(pose, anchor, time, duration, height, facing, offset)) return false;
        play(binding, x + offset[0], y + offset[1], facing, binding.getFloat("durationMs") / 1000f,
            binding.getFloat("height") * 0.76f, "front".equals(binding.getString("layer")),
            "add".equals(binding.getString("blend")));
        return true;
    }

    private void play(JsonValue binding, float x, float y, int facing, float duration, float height, boolean front,
                      boolean additive) {
        if (active.size() >= 64) return;
        Effect effect = recycled.isEmpty() ? new Effect() : recycled.remove(recycled.size() - 1);
        effect.asset = binding.getString("asset");
        effect.clip = binding.getString("clip");
        effect.x = x;
        effect.y = y;
        effect.facing = facing;
        effect.duration = duration;
        effect.height = height;
        effect.foreground = front;
        effect.additive = additive;
        effect.time = 0;
        active.add(effect);
    }

    public void advance(float step) {
        for (int i = active.size() - 1; i >= 0; i--) {
            Effect effect = active.get(i);
            effect.time += step;
            if (effect.time >= effect.duration) recycled.add(active.remove(i));
        }
    }

    public void clear() {
        recycled.addAll(active);
        active.clear();
    }

    public void draw(SpriteBatch batch, boolean foreground, boolean reduceFlash) {
        float color = batch.getPackedColor();
        int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
        int srcAlpha = batch.getBlendSrcFuncAlpha(), dstAlpha = batch.getBlendDstFuncAlpha();
        for (Effect effect : active) {
            if (effect.foreground == foreground) {
                if (effect.additive) batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                else batch.setBlendFunctionSeparate(src, dst, srcAlpha, dstAlpha);
                batch.setColor(1, 1, 1, reduceFlash ? 0.32f : effect.additive ? 0.80f : 1);
                art.drawClip(batch, effect.asset, effect.clip, effect.time, effect.duration,
                    effect.x, effect.y, effect.height, effect.facing);
            }
        }
        batch.setBlendFunctionSeparate(src, dst, srcAlpha, dstAlpha);
        batch.setPackedColor(color);
    }

    private static final class Effect {
        String asset, clip;
        float x, y, duration, height, time;
        int facing;
        boolean foreground, additive;
    }
}
