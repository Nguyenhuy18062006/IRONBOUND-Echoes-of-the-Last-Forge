package gearsmith.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import gearsmith.game.scene.ExplorationView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GearsmithGame extends ApplicationAdapter {
    public interface RunListener {
        void finished(boolean won, int gold, int wave, int durationMs);
    }

    private static final int WIDTH = 960, HEIGHT = 540;
    private static final float STEP = 1f / 120f;
    private static final int[][] FURNACES = {{182, 655}, {514, 655}, {816, 655}, {1110, 655}};
    private static final Color INK = Color.valueOf("17110eee");
    private static final Color CREAM = Color.valueOf("fff1d6");
    private static final Color COPPER = Color.valueOf("f5bf7d");
    private static final Color RED = Color.valueOf("db6049");
    private static final Color GREEN = Color.valueOf("84d4a3");

    private final CellarRun run = new CellarRun();
    private final RunListener listener;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, camera);
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector2 pointer = new Vector2();
    private final List<Figure> figures = new ArrayList<>();
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture backdrop, smith, light, beetle, gold, potion, props, pixel;
    private ExplorationView exploration;
    private float cameraX, cameraY, elapsed, clock, accumulator, previousX, previousY, actorX, actorY;
    private boolean pendingDodge, exploring;

    public GearsmithGame() {
        this(null);
    }

    public GearsmithGame(RunListener listener) {
        this.listener = listener;
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        backdrop = load("maps/forge-floor.png");
        smith = load("characters/smith-motion.png");
        light = load("effects/light.png");
        light.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        actorX = previousX = run.x;
        actorY = previousY = run.y;
        cameraY = cameraTargetY();
        beetle = load("enemies/beetle.png");
        gold = load("items/gold.png");
        potion = load("items/potion.png");
        props = load("props/forge-props.png");
        Pixmap dot = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel = new Texture(dot);
        dot.dispose();
        Gdx.input.setCatchKey(Input.Keys.SPACE, true);
        Gdx.input.setCatchKey(Input.Keys.UP, true);
        Gdx.input.setCatchKey(Input.Keys.DOWN, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
    }

    private Texture load(String path) {
        return new Texture(Gdx.files.internal(path));
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        if (exploration != null) exploration.resize(width, height);
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.083f);
        clock += dt;
        boolean activate = !exploring && run.state != CellarRun.State.PLAYING && activateOverlay();
        if (run.state == CellarRun.State.MENU && activate) {
            if (exploration == null) {
                exploration = new ExplorationView(pixel);
                exploration.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            }
            exploring = true;
            exploration.begin();
        }
        if (exploring) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                exploration.stop();
                exploring = false;
            } else {
                ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
                exploration.render(batch, dt,
                    axis(Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT),
                    axis(Input.Keys.W, Input.Keys.UP, Input.Keys.S, Input.Keys.DOWN));
                return;
            }
        }
        boolean startTest = run.state == CellarRun.State.MENU && Gdx.input.isKeyJustPressed(Input.Keys.F2);
        boolean replayTest = (run.state == CellarRun.State.WON || run.state == CellarRun.State.LOST) && activate;
        if (startTest || replayTest) {
            run.start();
            actorX = previousX = run.x;
            actorY = previousY = run.y;
            cameraX = elapsed = accumulator = 0;
            cameraY = cameraTargetY();
            pendingDodge = false;
        }
        if (run.state != CellarRun.State.MENU && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            run.state = CellarRun.State.MENU;
        }
        if (run.state == CellarRun.State.PLAYING) updateRun(dt);

        float follow = 1 - (float) Math.exp(-dt * 7);
        float targetX = CellarRun.clamp(actorX - WIDTH * 0.48f, 0, CellarRun.MAP_WIDTH - WIDTH);
        cameraX += (targetX - cameraX) * follow;
        cameraY += (cameraTargetY() - cameraY) * follow;
        ScreenUtils.clear(0.05f, 0.035f, 0.03f, 1);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawWorld();
        drawHud();
        batch.end();
    }

    private boolean activateOverlay() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) return true;
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return false;
        viewport.unproject(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        return pointer.x >= 365 && pointer.x <= 595 && pointer.y >= 197 && pointer.y <= 239;
    }

    private void updateRun(float dt) {
        accumulator += dt;
        pendingDodge |= Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        float dx = axis(Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT);
        float dy = axis(Input.Keys.S, Input.Keys.DOWN, Input.Keys.W, Input.Keys.UP);
        boolean attack = (Gdx.input.isButtonPressed(Input.Buttons.LEFT) || Gdx.input.isKeyPressed(Input.Keys.F));

        while (accumulator >= STEP && run.state == CellarRun.State.PLAYING) {
            previousX = run.x;
            previousY = run.y;
            run.update(STEP, dx, dy, attack, pendingDodge);
            pendingDodge = false;
            elapsed += STEP;
            accumulator -= STEP;
        }
        float mix = run.state == CellarRun.State.PLAYING ? accumulator / STEP : 1f;
        actorX = previousX + (run.x - previousX) * mix;
        actorY = previousY + (run.y - previousY) * mix;
        if (listener != null && run.state != CellarRun.State.PLAYING) {
            listener.finished(run.state == CellarRun.State.WON, run.gold, run.wave, Math.round(elapsed * 1000));
        }
    }

    private float cameraTargetY() {
        return CellarRun.clamp(actorY - HEIGHT * 0.47f, 0, CellarRun.MAP_HEIGHT - HEIGHT);
    }

    private float axis(int negative, int alternateNegative, int positive, int alternatePositive) {
        boolean right = Gdx.input.isKeyPressed(positive) || Gdx.input.isKeyPressed(alternatePositive);
        boolean left = Gdx.input.isKeyPressed(negative) || Gdx.input.isKeyPressed(alternateNegative);
        return (right ? 1 : 0) - (left ? 1 : 0);
    }

    private void drawWorld() {
        batch.draw(backdrop, -cameraX, -cameraY, CellarRun.MAP_WIDTH, CellarRun.MAP_HEIGHT);
        drawFurnaces();
        drawGate();

        for (CellarRun.Loot drop : run.loot) {
            Texture texture = drop.potion ? potion : gold;
            float bob = 2 * (float) Math.sin(clock * 5 + drop.x);
            actor(texture, drop.x, drop.y, texture.getHeight(), 1, 0.5f, bob);
        }

        figures.clear();
        for (int i = 0; i < CellarRun.OBSTACLES.length; i++) {
            float[] obstacle = CellarRun.OBSTACLES[i];
            int sprite = i % 3;
            figures.add(new Figure(obstacle[1], () -> drawProp(obstacle[0], obstacle[1], sprite)));
        }
        for (CellarRun.Beetle enemy : run.beetles) {
            figures.add(new Figure(enemy.y, () -> drawBeetle(enemy)));
        }
        figures.add(new Figure(actorY, this::drawPlayer));
        figures.sort(Comparator.comparingDouble(figure -> -figure.y));
        for (Figure figure : figures) figure.draw.run();
    }

    private void drawProp(float x, float y, int sprite) {
        shadow(x, y, 58);
        batch.draw(props, x - cameraX - 37, y - cameraY - 7, 74, 61,
            sprite * 48, 0, 48, 40, false, false);
    }

    private void drawFurnaces() {
        for (int[] furnace : FURNACES) {
            float x = furnace[0], y = furnace[1];
            float flicker = 0.78f + 0.12f * (float) Math.sin(clock * 10 + x)
                + 0.10f * (float) Math.sin(clock * 17 - x);
            glow(x, y, 180, 1f, 0.49f, 0.19f, 0.44f * flicker);
            for (int spark = 0; spark < 7; spark++) {
                float life = (clock * (0.65f + spark * 0.06f) + spark * 0.31f + x * 0.01f) % 1f;
                float px = x + (spark - 3) * 6 + 9 * (float) Math.sin(life * 5 + spark);
                rect(px - cameraX, y + life * 43 - cameraY, 2, 2, 1f, 0.67f, 0.32f, 0.8f * (1 - life));
            }
        }
    }

    private void glow(float x, float y, float size, float r, float g, float b, float alpha) {
        batch.setColor(r, g, b, alpha);
        batch.draw(light, x - cameraX - size / 2, y - cameraY - size / 2, size, size);
        batch.setColor(Color.WHITE);
    }

    private void drawGate() {
        float x = CellarRun.GATE_X - cameraX, y = CellarRun.GATE_Y - cameraY;
        Color marker = run.gateOpen ? GREEN : COPPER;
        float pulse = 0.75f + 0.25f * (float) Math.sin(clock * 3);
        glow(CellarRun.GATE_X, CellarRun.GATE_Y, 122, marker.r, marker.g, marker.b, 0.40f * pulse);
        rect(x - 5, y - 30, 2, 60, marker.r, marker.g, marker.b, 0.75f);
        label(run.gateOpen ? "EXIT" : "SEALED", x, y + 54, 0.96f, marker, true);
        if (run.gateOpen && x > WIDTH - 35) {
            label("EXIT >", WIDTH - 53, CellarRun.clamp(y, 95, HEIGHT - 95), 1.05f, GREEN, true);
        }
    }

    private void drawPlayer() {
        shadow(actorX, actorY, 47);
        int direction = Math.abs(run.aimX) >= Math.abs(run.aimY) ? 1 : run.aimY > 0 ? 2 : 0;
        int frame = (int) (clock * 3) % 2;
        if (run.roll > 0) {
            frame = 10;
            for (int i = 1; i <= 3; i++) {
                glow(actorX - run.rollX * i * 16, actorY - run.rollY * i * 16, 27,
                    0.82f, 0.67f, 0.4f, 0.37f / i);
            }
        } else if (run.swing > 0) {
            frame = run.impact ? 9 : 8;
            if (run.impact) drawHammerTrail();
        } else if (run.hurt > 0.40f) {
            frame = 11;
        } else if (run.moving && run.state == CellarRun.State.PLAYING) {
            frame = 2 + (int) (run.stride / 10) % 6;
        }
        batch.draw(smith, actorX - cameraX - 32, actorY - cameraY - 6, 64, 72,
            frame * 32, direction * 36, 32, 36, direction == 1 && run.facing < 0, false);
    }

    private void drawHammerTrail() {
        float fade = Math.min(1f, run.swing * 8);
        float x = actorX + run.aimX * 55, y = actorY + run.aimY * 55;
        glow(x, y + 12, 96, 1f, 0.54f, 0.18f, 0.50f * fade);
        float heading = (float) Math.atan2(run.aimY, run.aimX);
        for (int i = 0; i < 13; i++) {
            float angle = heading - 0.90f + i * 0.15f;
            float radius = 55 + i * 2 + (0.20f - run.swing) * 66;
            float px = actorX + radius * (float) Math.cos(angle) - cameraX;
            float py = actorY + radius * (float) Math.sin(angle) - cameraY;
            rect(px, py + 8, 3 + i % 3, 3, 1f, 0.65f + i * 0.02f, 0.30f, fade);
        }
    }

    private void drawBeetle(CellarRun.Beetle enemy) {
        shadow(enemy.x, enemy.y, 53);
        if (enemy.strike > 0) {
            glow(enemy.x + enemy.facing * 19, enemy.y, 106, 1f, 0.24f, 0.15f, 0.78f);
        }
        if (enemy.hurt > 0) batch.setColor(1, 0.66f, 0.56f, 1);
        float bob = enemy.strike > 0 ? -2 : 2 * (float) Math.sin(clock * 15 + enemy.x);
        actor(beetle, enemy.x, enemy.y, 50, -enemy.facing, 0.5f, bob);
        batch.setColor(Color.WHITE);
        float x = enemy.x - cameraX - 20, y = enemy.y - cameraY + 49;
        rect(x, y, 40, 5, INK);
        rect(x + 1, y + 1, 19 * enemy.hp, 3, enemy.strike > 0 ? RED : COPPER);
    }

    private void shadow(float x, float y, float width) {
        batch.setColor(0.025f, 0.032f, 0.04f, 0.9f);
        batch.draw(light, x - cameraX - width * 0.68f, y - cameraY - 11, width * 1.36f, 25);
        batch.setColor(Color.WHITE);
    }

    private void actor(Texture texture, float x, float y, float height, int direction, float anchor, float bob) {
        float width = height * texture.getWidth() / texture.getHeight();
        float left = x - cameraX - width * (direction > 0 ? anchor : 1 - anchor);
        batch.draw(texture, left, y - cameraY + bob, width, height, 0, 0,
            texture.getWidth(), texture.getHeight(), direction < 0, false);
    }

    private void drawHud() {
        if (run.state == CellarRun.State.MENU) {
            overlay("IRONBOUND", "Echoes of the Last Forge", "ENTER  Ashen Camp", "F2  Combat test room");
            return;
        }
        rect(20, 442, 252, 78, INK);
        rect(20, 516, 252, 3, COPPER);
        label("SMITH", 32, 505, 1.0f, CREAM, false);
        label(run.hp + " / " + CellarRun.MAX_HP + " HP", 181, 505, 0.94f, CREAM, false);
        rect(32, 473, 228, 10, 0.28f, 0.14f, 0.12f, 1);
        rect(32, 473, 228 * (run.hp / (float) CellarRun.MAX_HP), 10, RED);
        rect(32, 453, 93 * (1 - run.rollCooldown / 0.82f), 3, GREEN);
        label("DODGE", 135, 461, 0.78f, CREAM, false);

        rect(738, 461, 202, 58, INK);
        label("WAVE  " + run.wave + " / " + CellarRun.WAVES, 750, 505, 1.08f, CREAM, false);
        label("GOLD  " + run.gold, 750, 479, 1.02f, COPPER, false);

        if (run.state == CellarRun.State.WON || run.state == CellarRun.State.LOST) {
            boolean won = run.state == CellarRun.State.WON;
            overlay(won ? "DUNGEON CLEARED" : "SMITH HAS FALLEN",
                "Gold " + run.gold + "   /   Wave " + run.wave + " of " + CellarRun.WAVES,
                "ENTER  Play again", "");
        } else {
            String status = run.gateOpen ? "Gate unlocked  /  East doorway" :
                (run.beetles.isEmpty() ? "Next wave approaching" : "Beetles remaining  " + run.beetles.size());
            rect(302, 31, 356, 34, INK);
            label(status, WIDTH / 2f, 54, 1.02f, run.gateOpen ? GREEN : CREAM, true);
        }
    }

    private void overlay(String title, String details, String action, String controls) {
        rect(0, 0, WIDTH, HEIGHT, 0.06f, 0.04f, 0.03f, 0.57f);
        rect(208, 153, 544, 234, INK);
        rect(208, 384, 544, 3, COPPER);
        label(title, 480, 342, 2.48f, COPPER, true);
        label(details, 480, 283, 1.22f, CREAM, true);
        rect(365, 197, 230, 42, COPPER);
        label(action, 480, 227, 1.3f, INK, true);
        if (!controls.isEmpty()) label(controls, 480, 178, 0.94f, CREAM, true);
    }

    private void label(String value, float x, float y, float size, Color color, boolean centered) {
        font.getData().setScale(size);
        font.setColor(color);
        layout.setText(font, value);
        font.draw(batch, layout, centered ? x - layout.width / 2 : x, y);
    }

    private void rect(float x, float y, float w, float h, Color color) {
        rect(x, y, w, h, color.r, color.g, color.b, color.a);
    }

    private void rect(float x, float y, float w, float h, float r, float g, float b, float a) {
        batch.setColor(r, g, b, a);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        if (exploration != null) exploration.dispose();
        batch.dispose();
        font.dispose();
        for (Texture texture : new Texture[] {backdrop, smith, light, beetle, gold, potion, props, pixel}) {
            texture.dispose();
        }
    }

    private static final class Figure {
        final float y;
        final Runnable draw;

        Figure(float y, Runnable draw) {
            this.y = y;
            this.draw = draw;
        }
    }
}
