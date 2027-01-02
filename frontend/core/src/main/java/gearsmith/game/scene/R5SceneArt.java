package gearsmith.game.scene;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.combat.ClassActions;
import java.util.HashMap;
import java.util.Map;

final class R5SceneArt {
    private static final String SMITH = "hero.smith/native";
    private static final String RAT = "enemy.rat";
    private static final String VFX = "vfx.combat";
    private final R5Assets assets;
    private final Texture shadow;
    private final int height;
    private final float heroHeight, heroScale, ratScale;
    private final Map<String, Float> enemyScales = new HashMap<>();
    private final String hero;

    R5SceneArt(R5Assets assets, int height, String heroId) {
        this(assets, height, heroId, 82);
    }

    R5SceneArt(R5Assets assets, int height, String heroId, float heroHeight) {
        this.assets = assets;
        this.height = height;
        this.heroHeight = heroHeight;
        hero = heroId + "/native";
        heroScale = assets.frame(assets.action(hero, "idle"), 0).scaleForHeight(heroHeight);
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
        prop(batch, prop, cell, 77);
    }

    void prop(SpriteBatch batch, Exploration.Prop prop, String cell, float npcHeight) {
        if (paintedInCamp(prop, cell)) return;
        R5Assets.Frame frame = propFrame(prop, cell);
        float target;
        switch (prop.asset) {
            case "prop.gate": target = 74; break;
            case "prop.quest_board":
            case "prop.cabinet": target = 55; break;
            case "prop.campfire": target = 35; break;
            case "dungeon.container": target = 27; break;
            case "dungeon.mechanism": target = 35; break;
            case "dungeon.trap":
            case "dungeon.grate": target = 19; break;
            case "item.lore": target = 17; break;
            default: target = npcHeight; break;
        }
        frame.drawAt(batch, prop.x, height - prop.y, frame.scaleForHeight(target), false);
    }

    void trainingTarget(SpriteBatch batch, float x, float y, boolean ranged, boolean hit) {
        R5Assets.Frame frame = assets.cell(OpeningTutorial.TARGET_ID, ranged ? "archery_target" : hit ? "dummy_marked" : "dummy");
        shadow(batch, x, y, 30, 10);
        if (hit) batch.setColor(1, 0.81f, 0.58f, 1);
        frame.drawAt(batch, x, height - y, frame.scaleForHeight(52), false);
        batch.setColor(Color.WHITE);
    }

    private static boolean paintedInCamp(Exploration.Prop prop, String cell) {
        return "prop.forge".equals(prop.asset) || "prop.merchant_stall".equals(prop.asset)
            || ("prop.gate".equals(prop.asset) && "open".equals(cell));
    }

    void hero(SpriteBatch batch, String school, String animation, float x, float y, int facing, float progress, int ticks) {
        if ("bow".equals(school) || "magic".equals(school)) {
            sharedHero(batch, school, animation, x, y, facing, progress, ticks);
            return;
        }
        if (animation.startsWith("class.")) {
            String group = hero.substring(0, hero.indexOf('/')) + "/special_native";
            clip(batch, group, animation, x, y, facing, progress, ticks, heroHeight / 246);
            return;
        }
        if (!SMITH.equals(hero)) {
            switch (animation) {
                case "attack": animation = "primary_attack"; break;
                case "heavy_prepare":
                    pose(batch, hero, "secondary", progress >= 1 ? 1 : 0, x, y, facing, heroScale);
                    return;
                case "heavy_release":
                case "parry_counter": animation = "secondary"; break;
                case "guard_enter":
                case "guard_hit":
                    int frame = "guard_hit".equals(animation) ? 2 : progress >= 1 ? 1 : 0;
                    pose(batch, hero, "guard_parry_sequence", frame, x, y, facing, heroScale);
                    return;
                case "parry":
                    pose(batch, hero, "guard_parry_sequence", progress < 0.5f ? 2 : 3, x, y, facing, heroScale);
                    return;
                case "reload":
                    clip(batch, "hero.rogue/support_native", animation, x, y, facing, progress, ticks, heroHeight / 288);
                    return;
                default: break;
            }
            clip(batch, hero, animation, x, y, facing, progress, ticks, heroScale);
            return;
        }
        String group = SMITH;
        int guardFrame = -1;
        switch (animation) {
            case "attack": animation = "primary_attack"; break;
            case "heavy_prepare": group = "hero.smith/support_native"; break;
            case "heavy_release": animation = "secondary"; break;
            case "guard_enter": guardFrame = progress >= 1 ? 1 : 0; break;
            case "guard_hit": guardFrame = 2; break;
            case "parry": guardFrame = progress < 0.5f ? 2 : 3; break;
            case "parry_counter": group = "hero.smith/special_native"; break;
            default: break;
        }
        if (guardFrame >= 0) {
            pose(batch, "hero.smith/special_native", "guard_sequence", guardFrame, x, y, facing, heroHeight / 240);
        } else if ("heavy_prepare".equals(animation)) {
            pose(batch, group, "heavy_charge_sequence", Math.min(2, (int) (progress * 3)), x, y, facing, heroHeight / 268);
        } else {
            clip(batch, group, animation, x, y, facing, progress, ticks, SMITH.equals(group) ? heroScale : heroHeight / 240);
        }
    }

    private void sharedHero(SpriteBatch batch, String school, String animation, float x, float y, int facing, float progress, int ticks) {
        String family = hero.substring(0, hero.indexOf('/')) + "/" + school;
        String attack = family + "/shared_attack", defense = family + "/shared_defense";
        float scale = assets.frame(assets.action(attack, "idle"), 0).scaleForHeight(heroHeight);
        if (animation.startsWith("class.")) {
            clip(batch, defense, "guard_parry_sequence", x, y, facing, progress, ticks, scale);
            return;
        }
        switch (animation) {
            case "attack": animation = "primary_attack"; break;
            case "heavy_prepare":
                pose(batch, attack, "secondary", progress >= 1 ? 1 : 0, x, y, facing, scale);
                return;
            case "heavy_release": animation = "secondary"; break;
            case "guard_enter":
                pose(batch, defense, "guard_parry_sequence", progress >= 1 ? 1 : 0, x, y, facing, scale);
                return;
            case "guard_hit":
                pose(batch, defense, "guard_parry_sequence", 2, x, y, facing, scale);
                return;
            case "parry_counter": attack = defense; animation = "guard_parry_sequence"; break;
            case "dodge":
            case "hurt":
            case "defeat": attack = defense; break;
            default: break;
        }
        clip(batch, attack, animation, x, y, facing, progress, ticks, scale);
    }

    void enemy(SpriteBatch batch, String asset, String animation, float x, float y, int facing, float progress, int ticks) {
        float scale = ratScale;
        if (!RAT.equals(asset)) {
            Float cached = enemyScales.get(asset);
            if (cached == null) {
                float bodyHeight;
                switch (asset) {
                    case "enemy.root_scuttler": bodyHeight = 40; break;
                    case "enemy.jailer":
                    case "enemy.grove_sentinel":
                    case "enemy.furnace_overseer": bodyHeight = 164; break;
                    case "enemy.final_forge_guardian": bodyHeight = 213; break;
                    default: bodyHeight = 95; break;
                }
                cached = assets.frame(assets.action(asset, "idle"), 0).scaleForHeight(bodyHeight);
                enemyScales.put(asset, cached);
            }
            scale = cached;
        }
        clip(batch, asset, animation, x, y, facing, progress, ticks, scale);
    }

    void emberCore(SpriteBatch batch, String cell) {
        assets.cell("prop.ember_core", cell).fit(batch, 256, height - 180, 112, 112, false);
    }

    void effect(SpriteBatch batch, String animation, float x, float y, int facing, float progress, int ticks) {
        clip(batch, VFX, animation, x, y, facing, progress, ticks, 0.24f);
    }

    void dodgeTrail(SpriteBatch batch, Texture pixel, String school, Exploration state, float progress) {
        float x0 = state.dodgeOriginX(), y0 = state.dodgeOriginY();
        float dx = state.dodgeEndX() - x0, dy = state.dodgeEndY() - y0;
        JsonValue clip = assets.action(VFX, "dodge_dust");
        int frames = clip.require("frames").size;
        R5Assets.Frame dust = assets.frame(clip, Math.min(frames - 1, (int) (frames * progress)));
        float fade = 1 - progress;
        batch.setColor(1, 0.86f, 0.65f, fade);
        dust.drawAt(batch, x0, height - y0, dust.scaleForHeight(32), dx < 0);
        if (dx * dx + dy * dy > 18 * 18) {
            batch.setColor(0.65f, 0.81f, 1, 0.31f * fade);
            hero(batch, school, "dodge", x0 + dx * 0.22f, y0 + dy * 0.22f, state.dodgeFacing(), 0.15f, 0);
            batch.setColor(0.88f, 0.93f, 1, 0.53f * fade);
            hero(batch, school, "dodge", x0 + dx * 0.53f, y0 + dy * 0.53f, state.dodgeFacing(), 0.38f, 0);
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            float angle = (float) Math.toDegrees(Math.atan2(-dy, dx));
            batch.setColor(1, 0.80f, 0.53f, 0.87f * fade);
            batch.draw(pixel, x0, height - y0 + 11, 0, 0, length * 0.78f, 3,
                1, 1, angle, 0, 0, 1, 1, false, false);
            batch.setColor(0.83f, 0.91f, 1, 0.80f * fade);
            batch.draw(pixel, x0 + dx * 0.09f, height - y0 - dy * 0.09f + 24, 0, 0, length * 0.56f, 2,
                1, 1, angle, 0, 0, 1, 1, false, false);
            batch.draw(pixel, x0 + dx * 0.23f, height - y0 - dy * 0.23f + 33, 0, 0, length * 0.29f, 1,
                1, 1, angle, 0, 0, 1, 1, false, false);
        }
        batch.setColor(Color.WHITE);
    }

    void projectile(SpriteBatch batch, String school, float x, float y, float direction) {
        projectileAt(batch, school, x, y - 8, direction, 0);
    }

    void projectileAt(SpriteBatch batch, String school, float x, float y, float dx, float dy) {
        String group = "vfx.source.combat_clean", cell;
        int size;
        switch (school) {
            case "alchemy": group = "vfx.source.support"; cell = "flask_projectile"; size = 13; break;
            case "bow": cell = "arrow_projectile"; size = 5; break;
            case "magic": cell = "magic_bolt"; size = 14; break;
            default: cell = "bullet_tracer"; size = 5; break;
        }
        R5Assets.Frame frame = assets.cell(group, cell);
        float scale = frame.scaleForHeight(size);
        boolean flip = dx < 0;
        if (dy == 0) frame.drawAt(batch, x, height - y, scale, flip);
        else {
            float rotation = MathUtils.atan2(flip ? dy : -dy, Math.abs(dx)) * MathUtils.radiansToDegrees;
            frame.drawRotated(batch, x, height - y, scale, flip, rotation);
        }
    }

    void gadgets(SpriteBatch batch, ClassActions state) {
        if (state.mistTime() > 0) {
            float radius = state.mistRadius();
            assets.cell("vfx.source.support", "cool_mist").fit(batch, state.mistX() - radius,
                height - state.mistY() - radius / 3, radius * 2, radius, true);
        }
        for (ClassActions.Mine mine : state.mines()) {
            assets.cell("vfx.source.combat_clean", "pressure_mine").fit(batch, mine.x - 11, height - mine.y - 5, 22, 15, true);
        }
    }

    void impact(SpriteBatch batch, String effect, float x, float y, float elapsed, int facing) {
        R5Assets.Frame frame = assets.cell("vfx.source.combat_clean", effect);
        batch.setColor(1, 1, 1, Math.max(0, 1 - elapsed / 0.28f));
        frame.drawAt(batch, x, height - y, frame.scaleForHeight(26), facing < 0);
        batch.setColor(Color.WHITE);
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
        shadow(batch, x, y, width, depth, 1);
    }

    void shadow(SpriteBatch batch, float x, float y, float width, float depth, float opacity) {
        Color previous = batch.getColor();
        float packed = previous.toFloatBits();
        batch.setColor(1, 1, 1, opacity);
        batch.draw(shadow, x - width / 2, height - y - depth / 2, width, depth);
        batch.setPackedColor(packed);
    }

    void dispose() {
        shadow.dispose();
    }
}
