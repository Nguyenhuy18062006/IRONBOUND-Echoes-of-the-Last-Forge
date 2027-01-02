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

public final class R5Assets implements Disposable {
    private final FileHandle root = Gdx.files.internal("r5");
    private final JsonValue manifest = new JsonReader().parse(root.child("assets.json"));
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<JsonValue, Frame> frames = new HashMap<>();

    public JsonValue manifest() {
        return manifest;
    }

    public Texture picture(String category, String id) {
        return texture(manifest.require(category).getString(id));
    }

    public Frame cell(String group, String cell) {
        return frame(group(group).require("cells").require(cell));
    }

    public JsonValue action(String group, String action) {
        return group(group).require("actions").require(action);
    }

    public Frame frame(JsonValue clip, int index) {
        return frame(clip.require("frames").get(index));
    }

    private Frame frame(JsonValue record) {
        Frame frame = frames.get(record);
        if (frame == null) {
            String path = manifest.require("textures").getString(record.getString("texture"));
            frame = new Frame(texture(path), record);
            frames.put(record, frame);
        }
        return frame;
    }

    public boolean flipped(String group, int facing) {
        return "left".equals(group(group).getString("nativeFacing", "right")) == (facing > 0);
    }

    private JsonValue group(String id) {
        return manifest.require("groups").require(id);
    }

    private Texture texture(String path) {
        Texture texture = textures.get(path);
        if (texture == null) {
            FileHandle file = root.child(path);
            texture = new Texture(file);
            Gdx.app.debug("IRONBOUND texture", file.path());
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(path, texture);
        }
        return texture;
    }

    @Override
    public void dispose() {
        for (Texture texture : textures.values()) texture.dispose();
        textures.clear();
        frames.clear();
    }

    public static final class Frame {
        private final Texture texture;
        private final int x, y, width, height, pivotX, pivotY;
        private final int left, top, visibleWidth, visibleHeight;

        Frame(Texture texture, JsonValue record) {
            this.texture = texture;
            int[] rect = record.require("rectPx").asIntArray();
            int[] pivot = record.require("pivotPx").asIntArray();
            int[] bounds = record.require("alphaBounds64Px").asIntArray();
            x = rect[0];
            y = rect[1];
            width = rect[2];
            height = rect[3];
            pivotX = pivot[0];
            pivotY = pivot[1];
            left = bounds[0];
            top = bounds[1];
            visibleWidth = bounds[2] - left;
            visibleHeight = bounds[3] - top;
        }

        public float scaleForHeight(float target) {
            return target / visibleHeight;
        }

        public void drawAt(SpriteBatch batch, float footX, float footY, float scale, boolean flip) {
            float drawX = footX - scale * (flip ? width - pivotX : pivotX);
            float drawY = footY - scale * (height - pivotY);
            batch.draw(texture, drawX, drawY, width * scale, height * scale, x, y, width, height, flip, false);
        }

        public void drawRotated(SpriteBatch batch, float pivotWorldX, float pivotWorldY, float scale,
                                boolean flip, float degrees) {
            float originX = scale * (flip ? width - pivotX : pivotX);
            float originY = scale * (height - pivotY);
            batch.draw(texture, pivotWorldX - originX, pivotWorldY - originY, originX, originY,
                width * scale, height * scale, 1, 1, degrees, x, y, width, height, flip, false);
        }

        public void fit(SpriteBatch batch, float drawX, float drawY, float maxWidth, float maxHeight, boolean trim) {
            int sourceWidth = trim ? visibleWidth : width;
            int sourceHeight = trim ? visibleHeight : height;
            float scale = Math.min(maxWidth / sourceWidth, maxHeight / sourceHeight);
            float w = sourceWidth * scale, h = sourceHeight * scale;
            batch.draw(texture, drawX + (maxWidth - w) / 2, drawY + (maxHeight - h) / 2, w, h,
                x + (trim ? left : 0), y + (trim ? top : 0), sourceWidth, sourceHeight, false, false);
        }

        public void panel(SpriteBatch batch, float drawX, float drawY, float w, float h, int inset, float corner) {
            int[] sourceX = {0, inset, visibleWidth - inset, visibleWidth};
            int[] sourceY = {0, inset, visibleHeight - inset, visibleHeight};
            float[] targetX = {drawX, drawX + corner, drawX + w - corner, drawX + w};
            float[] targetY = {drawY + h, drawY + h - corner, drawY + corner, drawY};
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 3; column++) {
                    batch.draw(texture, targetX[column], targetY[row + 1], targetX[column + 1] - targetX[column],
                        targetY[row] - targetY[row + 1], x + left + sourceX[column], y + top + sourceY[row],
                        sourceX[column + 1] - sourceX[column], sourceY[row + 1] - sourceY[row], false, false);
                }
            }
        }
    }
}
