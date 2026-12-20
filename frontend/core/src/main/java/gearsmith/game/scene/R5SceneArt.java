package gearsmith.game.scene;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;

final class R5SceneArt {
    private static final String SMITH = "hero.smith/native";
    private static final String RAT = "enemy.rat";
    private static final String VFX = "vfx.combat";
    private final R5Assets assets;
    private final Texture shadow;
    private final int height;
    private final float smithScale, ratScale;

    R5SceneArt(R5Assets assets, int height) {
        this.assets = assets;
        this.height = height;
        smithScale = assets.frame(assets.action(SMITH, "idle"), 0).scaleForHeight(82);
        // Tỉ lệ thân chuột 0,3 lần thân Smith. Cả hai dùng cùng tỉ lệ cho mọi pose trong atlas native.
        ratScale = (82 * 0.30f) / 133;
        Pixmap image = new Pixmap(32, 16, Pixmap.Format.RGBA8888);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                float dx = (x + 0.5f) / 16 - 1;
                float dy = (y + 0.5f) / 8 - 1;
                float alpha = Math.max(0, 1 - dx * dx - dy * dy);
                image.setColor(0.02f, 0.012f, 0.008f, alpha * alpha * 0.6f);
                image.drawPixel(x, y);
            }
        }
        shadow = new Texture(image);
        image.dispose();
        shadow.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
    }

    void preload(Exploration.Room room) {
        assets.picture("backgrounds", room.background);
        for (Exploration.Prop prop : room.props) {
            if (!paintedInCamp(prop, prop.cell)) propFrame(prop, prop.cell);
        }
        if ("camp".equals(room.id)) assets.cell("prop.gate", "closed");
        layerFrame(room.id, "foreground");
        layerFrame(room.id, "atmosphere");
    }

    void background(SpriteBatch batch, Exploration.Room room, int width) {
        batch.draw(assets.picture("backgrounds", room.background), 0, 0, width, height);
    }

    void foreground(SpriteBatch batch, String room) {
        layerFrame(room, "foreground").fit(batch, 8, -2, 178, 40, true);
    }

    void atmosphere(SpriteBatch batch, String room, int width, float time) {
        batch.setColor(1, 1, 1, 0.28f);
        float drift = (float) Math.sin(time * 0.32f) * 14;
        layerFrame(room, "atmosphere").fit(batch, width * 0.14f + drift, height * 0.42f, 340, 160, false);
        batch.setColor(Color.WHITE);
    }

    private R5Assets.Frame layerFrame(String room, String layer) {
        JsonValue binding = assets.manifest().require("scenes").require(room).require("layerPlan").require(layer);
        return assets.cell(binding.getString("assetId"), binding.getString("cell"));
    }

    private R5Assets.Frame propFrame(Exploration.Prop prop, String cell) {
        JsonValue binding = assets.manifest().require("npcBindings").get(prop.asset);
        if (binding != null) return assets.frame(assets.action(binding.getString("group"), binding.getString("action")), 0);
        return assets.cell(prop.asset, cell == null ? "cell_0" : cell);
    }

    void prop(SpriteBatch batch, Exploration.Prop prop, String cell) {
        if (paintedInCamp(prop, cell)) return;
        R5Assets.Frame frame = propFrame(prop, cell);
        float target;
        switch (prop.asset) {
            case "prop.gate": target = 74; break;
            case "prop.quest_board":
            case "prop.cabinet": target = 55; break;
            case "prop.campfire": target = 35; break;
            case "dungeon.container": target = 27; break;
            case "item.lore": target = 17; break;
            default: target = 77; break;
        }
        frame.drawAt(batch, prop.x, height - prop.y, frame.scaleForHeight(target), false);
    }

    private static boolean paintedInCamp(Exploration.Prop prop, String cell) {
        return "prop.forge".equals(prop.asset) || "prop.merchant_stall".equals(prop.asset)
            || ("prop.gate".equals(prop.asset) && "open".equals(cell));
    }

    void smith(SpriteBatch batch, String animation, float x, float y, int facing, float progress, int ticks) {
        String group = SMITH;
        int guardFrame = -1;
        switch (animation) {
            case "attack": animation = "primary_attack"; break;
            case "heavy_prepare": group = "hero.smith/support_native"; break;
            case "heavy_release": animation = "secondary"; break;
            case "guard_enter": guardFrame = progress >= 1 ? 1 : 0; break;
            case "guard_hit": guardFrame = 2; break;
            case "parry_counter": group = "hero.smith/special_native"; break;
            default: break;
        }
        if (guardFrame >= 0) {
            pose(batch, "hero.smith/special_native", "guard_sequence", guardFrame, x, y, facing, 82f / 240);
        } else if ("heavy_prepare".equals(animation)) {
            pose(batch, group, "heavy_charge_sequence", Math.min(2, (int) (progress * 3)), x, y, facing, 82f / 268);
        } else {
            clip(batch, group, animation, x, y, facing, progress, ticks, SMITH.equals(group) ? smithScale : 82f / 240);
        }
    }

    void rat(SpriteBatch batch, String animation, float x, float y, int facing, float progress, int ticks) {
        clip(batch, RAT, animation, x, y, facing, progress, ticks, ratScale);
    }

    void effect(SpriteBatch batch, String animation, float x, float y, int facing, float progress, int ticks) {
        clip(batch, VFX, animation, x, y, facing, progress, ticks, 0.24f);
    }

    private void clip(SpriteBatch batch, String group, String action, float x, float y, int facing,
                      float progress, int ticks, float scale) {
        JsonValue clip = assets.action(group, action);
        int count = clip.require("frames").size;
        int index = clip.getBoolean("loop") ? ticks % count : Math.min((int) (progress * count), count - 1);
        pose(batch, group, action, index, x, y, facing, scale);
    }

    private void pose(SpriteBatch batch, String group, String action, int index, float x, float y, int facing, float scale) {
        assets.frame(assets.action(group, action), index).drawAt(batch, x, height - y, scale, assets.flipped(group, facing));
    }

    void shadow(SpriteBatch batch, float x, float y, float width, float depth) {
        Color previous = batch.getColor();
        float packed = previous.toFloatBits();
        batch.setColor(Color.WHITE);
        batch.draw(shadow, x - width / 2, height - y - depth / 2, width, depth);
        batch.setPackedColor(packed);
    }

    void dispose() {
        shadow.dispose();
    }
}
