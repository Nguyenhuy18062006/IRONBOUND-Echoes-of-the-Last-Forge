package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.combat.DodgeAction;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/** Thích ứng dữ liệu, bàn phím, hình ảnh và âm thanh LibGDX cho gameplay khám phá. */
public final class ExplorationView {
    private static final float STEP = 1f / 120f;
    private static final Color COPPER = Color.valueOf("f5bf7d");
    private static final Color CREAM = Color.valueOf("fff1d6");
    private static final Color STAMINA = Color.valueOf("84d4a3");
    private final Map<String, Art> art = new HashMap<>();
    private final Exploration exploration;
    private final FitViewport viewport;
    private final BitmapFont font;
    private final Music music, ambience;
    private final Texture pixel;
    private final int width, height;
    private final String questTitle;
    private float accumulator, animationTime;
    private String lastAnimation = "";
    private boolean pendingDodge;

    public ExplorationView(Texture pixel) {
        this.pixel = pixel;
        JsonValue data = new JsonReader().parse(Gdx.files.internal("exploration/scenes.json"));
        JsonValue render = data.get("render");
        width = render.getInt("logicalWidth");
        height = render.getInt("logicalHeight");
        viewport = new FitViewport(width, height);
        for (JsonValue asset : data.get("assets")) art.put(asset.name, new Art(asset));

        Map<String, Exploration.Room> rooms = new HashMap<>();
        for (JsonValue scene : data.get("scenes")) {
            Exploration.Room room = readRoom(scene);
            rooms.put(room.id, room);
        }
        JsonValue mission = data.get("mission");
        JsonValue objective = mission.get("requiredObjectives").get(0);
        questTitle = mission.getString("titleVi");
        exploration = new Exploration(rooms, objective.getString("flag"), readDodge(data.get("actions")));
        font = new BitmapFont(Gdx.files.internal("exploration/vietnamese.fnt"));
        JsonValue audio = data.get("audio");
        JsonValue buses = data.get("busDefaultsDb");
        music = loadLoop(audio.getString("music"), buses.getFloat("master") + buses.getFloat("music"));
        ambience = loadLoop(audio.getString("ambience"), buses.getFloat("master") + buses.getFloat("ambience"));
    }

    private DodgeAction readDodge(JsonValue actions) {
        JsonValue stamina = actions.get("stamina");
        JsonValue dodge = actions.get("dodge");
        JsonValue clip = art.get("hero.dodge").animations.get("dodge");
        float duration = clip.get("frames").size / clip.getFloat("fps");
        return new DodgeAction(stamina.getFloat("max"), stamina.getFloat("regenPerSec"),
            stamina.getFloat("regenDelayMs") / 1000f, dodge.getFloat("staminaCost"), duration,
            actions.getFloat("explorationDodgeCooldownSeconds"), dodge.getFloat("startsAtMs") / 1000f,
            dodge.getFloat("invulnerabilityMs") / 1000f);
    }

    private static Music loadLoop(String path, float volumeDb) {
        try {
            Music track = Gdx.audio.newMusic(Gdx.files.internal(path));
            track.setLooping(true);
            track.setVolume((float) Math.pow(10, volumeDb / 20));
            return track;
        } catch (RuntimeException e) {
            Gdx.app.error("ExplorationView", "Không tải được nhạc thử nghiệm " + path, e);
            return null;
        }
    }

    private static Exploration.Room readRoom(JsonValue scene) {
        JsonValue props = scene.get("props");
        Exploration.Prop[] objects = new Exploration.Prop[props.size];
        int index = 0;
        for (JsonValue prop : props) {
            JsonValue foot = prop.get("foot");
            float x = foot.getFloat(0), y = foot.getFloat(1);
            JsonValue box = prop.get("footbox");
            Exploration.Region collision = null;
            if (box != null) {
                float w = box.getFloat(0), h = box.getFloat(1);
                collision = new Exploration.Region(x - w / 2, y - h / 2, w, h);
            }
            objects[index++] = new Exploration.Prop(prop.getString("asset"), prop.getString("cell", null),
                prop.getString("interaction", null), x, y, collision);
        }
        Arrays.sort(objects, Comparator.comparingDouble(prop -> prop.y));
        JsonValue exits = scene.get("exits");
        Exploration.Exit[] doorways = new Exploration.Exit[exits.size];
        index = 0;
        for (JsonValue exit : exits) {
            JsonValue spawn = exit.get("targetSpawn");
            doorways[index++] = new Exploration.Exit(exit.getString("target"), exit.getString("requires", null),
                region(exit.get("rect")), spawn.getFloat(0), spawn.getFloat(1));
        }
        JsonValue spawn = scene.get("playerSpawn");
        return new Exploration.Room(scene.getString("id"), scene.getString("nameVi"), scene.getString("objective"),
            scene.getString("background"), region(scene.get("walkableRect")), spawn.getFloat(0), spawn.getFloat(1),
            objects, doorways);
    }

    private static Exploration.Region region(JsonValue rect) {
        return new Exploration.Region(rect.getFloat(0), rect.getFloat(1), rect.getFloat(2), rect.getFloat(3));
    }

    public void resize(int screenWidth, int screenHeight) {
        viewport.update(screenWidth, screenHeight, true);
    }

    public void begin() {
        exploration.reset();
        accumulator = animationTime = 0;
        pendingDodge = false;
        setCampAudio(true);
    }

    public void stop() {
        setCampAudio(false);
    }

    private void setCampAudio(boolean camp) {
        if (music != null) {
            if (camp) music.play();
            else music.pause();
        }
        if (ambience != null) {
            if (camp) ambience.play();
            else ambience.pause();
        }
    }

    public void render(SpriteBatch batch, float dt, float dx, float dy) {
        pendingDodge |= Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        accumulator += dt;
        while (accumulator >= STEP) {
            exploration.step(STEP, dx, dy, pendingDodge);
            pendingDodge = false;
            accumulator -= STEP;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Exploration.Room previous = exploration.room;
            exploration.interact();
            if (previous != exploration.room) setCampAudio("camp".equals(exploration.room.id));
        }

        String animation = exploration.dodge.active() ? "dodge" : exploration.moving ? "run" : "idle";
        animationTime = animation.equals(lastAnimation) ? animationTime + dt : 0;
        lastAnimation = animation;
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        batch.draw(art.get(exploration.room.background).texture, 0, 0);
        boolean playerDrawn = false;
        for (Exploration.Prop prop : exploration.room.props) {
            if (!playerDrawn && exploration.y < prop.y) {
                drawPlayer(batch, animation);
                playerDrawn = true;
            }
            String cell = "enter_dungeon".equals(prop.interaction) && !exploration.questStarted()
                ? "closed" : prop.cell;
            Art sprite = art.get(prop.asset);
            sprite.draw(batch, height, prop.x, prop.y, cell == null ? null : sprite.cells.get(cell), false);
        }
        if (!playerDrawn) drawPlayer(batch, animation);
        drawHud(batch);
        batch.end();
    }

    private void drawPlayer(SpriteBatch batch, String animation) {
        Art sprite = art.get("hero." + animation);
        JsonValue clip = sprite.animations.get(animation);
        JsonValue frames = clip.get("frames");
        float clipTime = exploration.dodge.active() ? exploration.dodge.elapsed() : animationTime;
        int elapsedFrames = (int) (clipTime * clip.getInt("fps"));
        int index = clip.getBoolean("loop") ? elapsedFrames % frames.size : Math.min(elapsedFrames, frames.size - 1);
        sprite.draw(batch, height, exploration.x, exploration.y, frames.get(index), exploration.facing < 0);
    }

    private void drawHud(SpriteBatch batch) {
        boolean camp = "camp".equals(exploration.room.id);
        panel(batch, 10, height - 63, width - 20, 53);
        font.setColor(COPPER);
        font.draw(batch, exploration.room.name, 20, height - 17);
        font.draw(batch, "Thể lực", width - 205, height - 17);
        batch.setColor(0.2f, 0.18f, 0.17f, 1);
        batch.draw(pixel, width - 145, height - 28, 122, 5);
        batch.setColor(STAMINA);
        batch.draw(pixel, width - 145, height - 28, 122 * exploration.dodge.staminaFraction(), 5);
        batch.setColor(Color.WHITE);
        font.setColor(CREAM);
        String objective = camp
            ? exploration.questStarted() ? questTitle + " — Đã nhận nhiệm vụ Mảnh Tàn Lửa." : exploration.room.objective
            : "Lối vào đang thử nghiệm di chuyển. Quái và hành lang sẽ có ở giai đoạn chiến đấu.";
        font.draw(batch, objective, 20, height - 39);

        String hint = "WASD / Phím hướng: Di chuyển    Space: Né    Esc: Trở về menu";
        Exploration.Exit exit = exploration.nearbyExit();
        if (exploration.nearbyBlacksmith() != null) {
            hint = exploration.questStarted() ? "Nhiệm vụ đã nhận. Tìm Mảnh Tàn Lửa trong hầm ngục."
                : "E — Nói chuyện với thợ trưởng và nhận nhiệm vụ";
        } else if (exit != null) {
            hint = exploration.isOpen(exit) ? (camp ? "E — Vào hầm ngục" : "E — Về Trại Tro Tàn")
                : (camp ? "Hãy nhận nhiệm vụ từ thợ trưởng." : "Đường vào hành lang đang khóa.");
        }
        panel(batch, 10, 9, width - 20, 30);
        font.draw(batch, hint, 20, 32);
    }

    private void panel(SpriteBatch batch, int x, int y, int w, int h) {
        batch.setColor(0.065f, 0.052f, 0.05f, 0.94f);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(COPPER);
        batch.draw(pixel, x, y + h - 1, w, 1);
        batch.setColor(Color.WHITE);
    }

    public void dispose() {
        font.dispose();
        for (Art sprite : art.values()) sprite.texture.dispose();
        if (music != null) music.dispose();
        if (ambience != null) ambience.dispose();
    }

    private static final class Art {
        final Texture texture;
        final int width, height, anchorX, anchorY;
        final JsonValue cells, animations;

        Art(JsonValue asset) {
            texture = new Texture(Gdx.files.internal(asset.getString("path")));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            JsonValue grid = asset.get("grid");
            width = grid == null ? texture.getWidth() : grid.getInt("cellWidth");
            height = grid == null ? texture.getHeight() : grid.getInt("cellHeight");
            JsonValue anchor = asset.get("anchorPx");
            anchorX = anchor == null ? width / 2 : anchor.getInt(0);
            anchorY = anchor == null ? height : anchor.getInt(1);
            cells = asset.get("cells");
            animations = asset.get("animations");
        }

        void draw(SpriteBatch batch, int viewHeight, float x, float y, JsonValue cell, boolean flip) {
            int u = cell == null ? 0 : cell.getInt(0) * width;
            int v = cell == null ? 0 : cell.getInt(1) * height;
            int left = Math.round(x) - (flip ? width - anchorX : anchorX);
            int bottom = viewHeight - Math.round(y) + anchorY - height;
            batch.draw(texture, left, bottom, width, height, u, v, width, height, flip, false);
        }
    }
}
