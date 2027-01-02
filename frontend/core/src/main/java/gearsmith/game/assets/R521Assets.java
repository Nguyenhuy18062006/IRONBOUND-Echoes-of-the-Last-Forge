package gearsmith.game.assets;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.HashMap;
import java.util.Map;

public final class R521Assets implements Disposable {
    private final R5Assets sharedTextures;
    private final JsonValue manifest, definitions, presentation;
    private final JsonValue extraAssets, extraBindings, attacks, candidates;
    private final JsonValue newAssets, newHeroBindings, newAttacks, sync, newEffects, materials, backgroundLights;
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Frame[]> frames = new HashMap<>();
    private final Map<JsonValue, JsonValue> sequences = new HashMap<>();
    private AssetManager idlePages;
    private String idleAsset, idleSprite, idleMaterial;

    public static final String PRESENTATION = "data/presentation/";

    public R521Assets(R5Assets textures) {
        this(Gdx.files.internal(PRESENTATION + "base"), Gdx.files.internal(PRESENTATION + "combat"),
            Gdx.files.internal(PRESENTATION + "lighting"), textures);
    }

    public R521Assets(FileHandle root) { this(root, null); }

    public R521Assets(FileHandle root, FileHandle expansion) {
        this(root, expansion, null);
    }

    public R521Assets(FileHandle root, FileHandle expansion, FileHandle lightingPack) {
        this(root, expansion, lightingPack, null);
    }

    private R521Assets(FileHandle root, FileHandle expansion, FileHandle lightingPack, R5Assets sharedTextures) {
        this.sharedTextures = sharedTextures;
        JsonReader reader = new JsonReader();
        manifest = reader.parse(root.child("art.json"));
        definitions = manifest.require("assets");
        presentation = reader.parse(root.child("presentation.json"));
        if (presentation.getInt("schemaVersion") != 1) throw new IllegalArgumentException("presentation.schemaVersion");
        extraAssets = expansion == null ? null : reader.parse(expansion.child("art.json")).require("assets");
        extraBindings = expansion == null ? null : reader.parse(expansion.child("bindings.json"));
        attacks = expansion == null ? null : reader.parse(expansion.child("attacks.json"));
        candidates = expansion == null ? null : reader.parse(expansion.child("socket-candidates.json"));
        if (extraAssets != null) for (JsonValue extra : extraAssets) {
            if (definitions.has(extra.name)) throw new IllegalArgumentException("Duplicate asset " + extra.name);
        }
        if (extraBindings != null) for (JsonValue group : extraBindings) for (JsonValue binding : group) {
            if (binding.has("sequence")) sequences.put(binding, slice(binding));
        }
        newAssets = lightingPack == null ? null : reader.parse(lightingPack.child("art.json")).require("assets");
        JsonValue bindings = lightingPack == null ? null : reader.parse(lightingPack.child("bindings.json"));
        newHeroBindings = bindings == null ? null : bindings.require("heroBindings");
        sync = bindings == null ? null : bindings.require("sync");
        newAttacks = lightingPack == null ? null : reader.parse(lightingPack.child("enemy-attacks.json"));
        newEffects = lightingPack == null ? null : reader.parse(lightingPack.child("fx.json")).require("events");
        materials = lightingPack == null ? null : reader.parse(lightingPack.child("materials.json"));
        backgroundLights = lightingPack == null ? null : reader.parse(lightingPack.child("air/layers.json"));
    }

    private JsonValue slice(JsonValue binding) {
        JsonValue original = asset(binding.getString("asset")).require("clips").require(binding.getString("clip"));
        JsonValue indices = original.require("frameIndices"), times = original.get("frameDurationsMs");
        JsonValue clip = new JsonValue(JsonValue.ValueType.object);
        JsonValue selected = new JsonValue(JsonValue.ValueType.array), timing = new JsonValue(JsonValue.ValueType.array);
        for (JsonValue slot : binding.require("sequence")) {
            selected.addChild(new JsonValue((long) indices.getInt(slot.asInt())));
            timing.addChild(new JsonValue((double) (times == null ? original.getFloat("suggestedFrameMs") : times.getFloat(slot.asInt()))));
        }
        clip.addChild("frameIndices", selected);
        clip.addChild("frameDurationsMs", timing);
        clip.addChild("loop", new JsonValue(false));
        return clip;
    }

    private JsonValue asset(String id) {
        JsonValue base = definitions.get(id);
        if (base != null) return base;
        if (newAssets != null && newAssets.has(id)) return newAssets.require(id);
        if (extraAssets == null) throw new IllegalArgumentException("Missing asset " + id);
        return extraAssets.require(id);
    }

    public JsonValue attackBinding(String id) { return attacks == null ? null : attacks.get(id); }

    public JsonValue reviewedAttack(String id) {
        JsonValue candidate = newAttacks == null ? null : newAttacks.get(id);
        return candidate != null && "review_r53".equals(candidate.getString("mode")) ? candidate : null;
    }

    private JsonValue syncMarker(JsonValue binding) {
        String id = binding.getString("asset");
        if (sync == null || !id.startsWith("r53.")) return null;
        return sync.get(id + "/" + binding.getString("clip"));
    }

    public JsonValue suggestedEffect(JsonValue binding, String trigger) {
        if (binding == null) return null;
        JsonValue marker = syncMarker(binding);
        String id = marker == null ? null : marker.getString("suggestedVfx", null);
        JsonValue effect = id == null || newEffects == null ? null : newEffects.get(id);
        return effect != null && trigger.equals(effect.getString("trigger")) ? effect : null;
    }

    /** Warp the pose timeline around the simulation's impact tick. */
    public float attackTime(JsonValue binding, boolean active, float progress) {
        JsonValue clip = asset(binding.getString("asset")).require("clips").require(binding.getString("clip"));
        JsonValue times = clip.get("frameDurationsMs");
        JsonValue marker = syncMarker(binding);
        int slot = marker == null
            ? binding.getInt(binding.has("releasePose") ? "releasePose" : "activeFrameCandidate")
            : marker.getInt("poseIndex");
        float total = 0, before = 0;
        for (int i = 0; i < clip.require("frameIndices").size; i++) {
            float ms = times == null ? clip.getFloat("suggestedFrameMs") : times.getFloat(i);
            total += ms;
            if (i < slot) before += ms;
        }
        // Sample inside the marker at contact to avoid rounding back into the preceding frame.
        float boundary = (before + 0.001f) / total;
        progress = Math.max(0, Math.min(1, progress));
        return active ? boundary + (1 - boundary) * progress : boundary * progress;
    }

    private JsonValue extraBinding(String group, String action) {
        JsonValue bindings = extraBindings == null ? null : extraBindings.get(group);
        return bindings == null ? null : bindings.get(action);
    }

    public Texture background(String id) { return texture(definitions.require(id).getString("path")); }

    public JsonValue events() { return presentation.require("events"); }

    public JsonValue heroBinding(String hero, String family, String action) {
        String group = hero + "/" + family;
        JsonValue replacements = newHeroBindings == null ? null : newHeroBindings.get(group);
        JsonValue replacement = replacements == null ? null : replacements.get(action);
        if (replacement != null) return replacement;
        JsonValue overrides = presentation.require("heroBindings").get(group);
        JsonValue binding = overrides == null ? null : overrides.get(action);
        if (binding == null) binding = extraBinding(group, action);
        if (binding != null || "native".equals(family)) return binding;
        return manifest.require("bindings").require("sharedWeapons").require(hero + "/" + family).get(action);
    }

    public JsonValue enemyBinding(String enemy, String action) {
        JsonValue extra = extraBinding("enemy." + enemy, action);
        if (extra != null) return extra;
        return manifest.require("bindings").require("enemies").require(enemy).require(action);
    }

    public void drawClip(SpriteBatch batch, String id, String name, float time, float duration,
                         float x, float y, float height, int facing) {
        JsonValue asset = asset(id);
        drawFrame(batch, id, asset, frameIndex(asset.require("clips").require(name), time, duration), x, y, height, facing);
    }

    public int bindingFrame(JsonValue binding, float time, float duration) {
        return frameIndex(bindingClip(binding), time, duration);
    }

    public int bindingPoseFrame(JsonValue binding, int slot) {
        return bindingClip(binding).require("frameIndices").getInt(slot);
    }

    public int bindingSlot(JsonValue binding, float time) {
        return frameSlot(bindingClip(binding), time, 0);
    }

    private JsonValue bindingClip(JsonValue binding) {
        JsonValue clip = sequences.get(binding);
        return clip != null ? clip : asset(binding.getString("asset")).require("clips").require(binding.getString("clip"));
    }

    public void drawBinding(SpriteBatch batch, JsonValue binding, int index, float x, float y, float height, int facing) {
        String id = binding.getString("asset");
        drawFrame(batch, id, asset(id), index, x, y, height, facing);
    }

    public boolean hasContactMarker(JsonValue binding) { return binding.has("releasePose") || syncMarker(binding) != null; }

    public boolean flipped(JsonValue binding, int facing) {
        return "left".equals(asset(binding.getString("asset")).getString("facing")) == (facing > 0);
    }

    public Texture material(JsonValue binding) {
        String path = materials == null ? null : materials.getString(binding.getString("asset"), null);
        if (path != null && idlePage(path)) {
            return idlePages != null && idlePages.isLoaded(path, Texture.class) ? idlePages.get(path, Texture.class) : null;
        }
        return path == null ? null : texture(path);
    }

    public boolean prepareIdle(JsonValue binding, boolean detailedLighting) {
        String id = binding.getString("asset");
        if (!id.startsWith("r532.hero.")) return true;
        if (idlePages == null) idlePages = new AssetManager();
        if (!id.equals(idleAsset)) {
            if (idleAsset != null) frames.remove(idleAsset);
            unloadIdlePage(idleSprite);
            unloadIdlePage(idleMaterial);
            idleAsset = id;
            idleMaterial = null;
            idleSprite = asset(id).require("textures").getString(0);
            idlePages.load(idleSprite, Texture.class);
        }
        String nextMaterial = detailedLighting && materials != null ? materials.getString(id, null) : null;
        if (nextMaterial == null ? idleMaterial != null : !nextMaterial.equals(idleMaterial)) {
            unloadIdlePage(idleMaterial);
            idleMaterial = nextMaterial;
            if (idleMaterial != null) idlePages.load(idleMaterial, Texture.class);
        }
        if (Gdx.app.getType() == Application.ApplicationType.WebGL) idlePages.update();
        else idlePages.finishLoading();
        return idlePages.isLoaded(idleSprite, Texture.class);
    }

    private void unloadIdlePage(String path) {
        if (path != null && idlePages.contains(path)) idlePages.unload(path);
    }

    public JsonValue backgroundLight(String original, Texture background) {
        if (backgroundLights == null) return null;
        for (JsonValue layer : backgroundLights) {
            JsonValue size = layer.require("originalPixels");
            if (original.equals(layer.getString("original")) && size.getInt(0) == background.getWidth()
                && size.getInt(1) == background.getHeight()) return layer;
        }
        return null;
    }

    public Texture lightOverlay(JsonValue layer) {
        Texture result = texture(layer.getString("overlay"));
        result.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return result;
    }

    private void drawFrame(SpriteBatch batch, String id, JsonValue asset, int index, float x, float y, float height, int facing) {
        boolean flip = "left".equals(asset.getString("facing")) == (facing > 0);
        Frame frame = frame(id, asset, index);
        frame.drawAt(batch, x, y, height / asset.getFloat("standingHeight"), flip);
    }

    public static int frameIndex(JsonValue clip, float time, float duration) {
        return clip.require("frameIndices").getInt(frameSlot(clip, time, duration));
    }

    private static int frameSlot(JsonValue clip, float time, float duration) {
        JsonValue indices = clip.require("frameIndices");
        JsonValue times = clip.get("frameDurationsMs");
        float total = times == null ? indices.size * clip.getFloat("suggestedFrameMs") : 0;
        if (times != null) {
            if (times.size != indices.size) throw new IllegalArgumentException("frameDurationsMs: " + clip.name);
            for (JsonValue entry : times) {
                if (!(entry.asFloat() > 0)) throw new IllegalArgumentException("frameDurationsMs: " + clip.name);
                total += entry.asFloat();
            }
        }
        float elapsed = Math.max(0, time) * (duration > 0 ? total / duration : 1000);
        if (duration <= 0 && clip.getBoolean("loop")) elapsed %= total;
        if (times == null) {
            return Math.min(indices.size - 1, (int) (elapsed / clip.getFloat("suggestedFrameMs")));
        }
        int slot = 0;
        for (JsonValue entry : times) {
            if (elapsed < entry.asFloat() || slot + 1 == indices.size) break;
            elapsed -= entry.asFloat();
            slot++;
        }
        return slot;
    }

    public boolean socketOffset(JsonValue binding, String socket, float time, float duration,
                                float height, int facing, float[] result) {
        if (binding == null || socket == null) return false;
        String id = binding.getString("asset");
        JsonValue asset = asset(id);
        int index = bindingFrame(binding, time, duration);
        return transformPoint(asset, index, socketPoint(id, asset, index, socket), height, facing, result);
    }

    public boolean debugSocket(JsonValue binding, int index, String socket, float height, int facing, float[] result) {
        if (binding == null) return false;
        String id = binding.getString("asset");
        JsonValue definition = asset(id);
        JsonValue points = candidates == null ? null : candidates.get(id);
        JsonValue framePoints = points == null ? null : points.get(index);
        JsonValue point = framePoints == null ? null : framePoints.get(socket);
        if (point == null) point = socketPoint(id, definition, index, socket);
        return transformPoint(definition, index, point, height, facing, result);
    }

    private JsonValue socketPoint(String id, JsonValue asset, int index, String socket) {
        String frame = Integer.toString(index);
        JsonValue point = readSocket(asset.get("frameSockets"), frame, socket);
        if (point != null) return point;
        JsonValue reviewed = presentation.get("frameSockets");
        return reviewed == null ? null : readSocket(reviewed.get(id), frame, socket);
    }

    private static JsonValue readSocket(JsonValue frames, String frame, String socket) {
        JsonValue points = frames == null ? null : frames.get(frame);
        return points == null ? null : points.get(socket);
    }

    private boolean transformPoint(JsonValue asset, int index, JsonValue point, float height, int facing, float[] result) {
        if (point == null) return false;
        JsonValue frame = asset.require("frames").get(index);
        float scale = height / asset.getFloat("standingHeight");
        boolean flip = "left".equals(asset.getString("facing")) == (facing > 0);
        result[0] = (point.getFloat(0) - frame.getFloat(5)) * scale * (flip ? -1 : 1);
        result[1] = (frame.getFloat(6) - point.getFloat(1)) * scale;
        return true;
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

    public static boolean idlePage(String path) {
        return path.startsWith("characters/idle/") || path.startsWith("lighting/idle/");
    }

    private Texture texture(String path) {
        if (idlePage(path)) return idlePages.get(path, Texture.class);
        if (sharedTextures != null) return sharedTextures.texture(path);
        Texture result = textures.get(path);
        if (result == null) {
            result = new Texture(Gdx.files.internal(path));
            result.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.put(path, result);
        }
        return result;
    }

    @Override
    public void dispose() {
        if (idlePages != null) {
            unloadIdlePage(idleSprite);
            unloadIdlePage(idleMaterial);
            idlePages.dispose();
        }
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
