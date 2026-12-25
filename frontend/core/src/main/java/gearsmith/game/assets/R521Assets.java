package gearsmith.game.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.HashMap;
import java.util.Map;

public final class R521Assets implements Disposable {
    private final FileHandle root = Gdx.files.internal("r521");
    private final JsonValue manifest = new JsonReader().parse(root.child("art.json"));
    private final JsonValue definitions = manifest.require("assets");
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Frame[]> frames = new HashMap<>();

    public Texture background(String id) { return texture(definitions.require(id).getString("path")); }

    public JsonValue sharedBinding(String hero, String family, String action) {
        return manifest.require("bindings").require("sharedWeapons").require(hero + "/" + family).require(action);
    }

    public JsonValue enemyBinding(String enemy, String action) {
        return manifest.require("bindings").require("enemies").require(enemy).require(action);
    }

    public void drawClip(SpriteBatch batch, String id, String name, float time, float duration,
                         float x, float y, float height, int facing) {
        JsonValue asset = definitions.require(id);
        JsonValue clip = asset.require("clips").require(name);
        JsonValue indices = clip.require("frameIndices");
        float frameTime = duration > 0 ? duration / indices.size : clip.getFloat("suggestedFrameMs") / 1000;
        int index = (int) Math.max(0, time / frameTime);
        if (duration <= 0 && clip.getBoolean("loop")) index %= indices.size;
        else index = Math.min(index, indices.size - 1);
        boolean flip = "left".equals(asset.getString("facing")) == (facing > 0);
        Frame frame = frame(id, asset, indices.getInt(index));
        frame.drawAt(batch, x, y, height / asset.getFloat("standingHeight"), flip);
    }

    public Frame tile(String id, String tile) {
        JsonValue asset = definitions.require(id);
        return frame(id, asset, asset.require("cells").getInt(tile));
    }

    private Frame frame(String id, JsonValue asset, int index) {
        Frame[] cache = frames.get(id);
        if (cache == null) {
            cache = new Frame[asset.require("frames").size];
            frames.put(id, cache);
        }
        if (cache[index] == null) {
            int[] record = asset.require("frames").get(index).asIntArray();
            cache[index] = new Frame(texture(asset.require("textures").getString(record[0])), record);
        }
        return cache[index];
    }

    private Texture texture(String path) {
        Texture result = textures.get(path);
        if (result == null) {
            FileHandle file = root.child(path);
            result = new Texture(file);
            Gdx.app.debug("IRONBOUND texture", file.path());
            result.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(path, result);
        }
        return result;
    }

    @Override
    public void dispose() {
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
        frames.clear();
    }

    public static final class Frame {
        private final Texture texture;
        private final int x, y, width, height, pivotX, pivotY, left, top, right, bottom;

        private Frame(Texture texture, int[] record) {
            this.texture = texture;
            x = record[1];
            y = record[2];
            width = record[3];
            height = record[4];
            pivotX = record[5];
            pivotY = record[6];
            left = record[7];
            top = record[8];
            right = record[9];
            bottom = record[10];
        }

        private void drawAt(SpriteBatch batch, float footX, float footY, float scale, boolean flip) {
            batch.draw(texture, footX - scale * (flip ? width - pivotX : pivotX),
                footY - scale * (height - pivotY), width * scale, height * scale, x, y, width, height, flip, false);
        }

        public void tileAt(SpriteBatch batch, float drawX, float surfaceY, float tileWidth, float tileDepth) {
            int visibleWidth = right - left;
            float scale = tileWidth / visibleWidth;
            int clippedBottom = Math.min(bottom, pivotY + Math.round(tileDepth / scale));
            int sourceHeight = Math.max(1, clippedBottom - top);
            float offset = (clippedBottom - pivotY) * scale;
            batch.draw(texture, drawX, surfaceY - offset, tileWidth, sourceHeight * scale,
                x + left, y + top, visibleWidth, sourceHeight, false, false);
        }

        public void ladderAt(SpriteBatch batch, float centerX, float upperY, float ladderWidth, float segmentHeight) {
            int visibleWidth = right - left;
            int sourceHeight = Math.min(bottom - top, Math.max(1, Math.round(segmentHeight * visibleWidth / ladderWidth)));
            batch.draw(texture, centerX - ladderWidth / 2, upperY - segmentHeight, ladderWidth, segmentHeight,
                x + left, y + top, visibleWidth, sourceHeight, false, false);
        }

        public void supportAt(SpriteBatch batch, float centerX, float baseY, float visualHeight) {
            int visibleWidth = right - left;
            int visibleHeight = bottom - top;
            float drawWidth = visibleWidth * visualHeight / visibleHeight;
            batch.draw(texture, centerX - drawWidth / 2, baseY, drawWidth, visualHeight,
                x + left, y + top, visibleWidth, visibleHeight, false, false);
        }
    }
}
