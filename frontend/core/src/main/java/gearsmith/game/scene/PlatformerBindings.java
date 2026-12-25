package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

final class PlatformerBindings {
    enum Action {
        LEFT("Sang trái", Input.Keys.A, Input.Keys.LEFT),
        RIGHT("Sang phải", Input.Keys.D, Input.Keys.RIGHT),
        UP("Leo lên", Input.Keys.W, Input.Keys.UP),
        DOWN("Leo xuống / rơi", Input.Keys.S, Input.Keys.DOWN),
        JUMP("Nhảy", Input.Keys.SPACE, -1),
        DASH("Lướt", Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT),
        PRIMARY("Đòn thường", Input.Keys.F, -1),
        SECONDARY("Đòn mạnh / tích lực", Input.Keys.R, -1),
        GUARD("Đỡ / parry", Input.Keys.CONTROL_LEFT, Input.Keys.CONTROL_RIGHT),
        RELOAD("Nạp đạn", Input.Keys.X, -1),
        SKILL_ONE("Kỹ năng 1", Input.Keys.NUM_1, -1),
        SKILL_TWO("Kỹ năng 2", Input.Keys.NUM_2, -1);

        final String label;
        final int key, alternate;

        Action(String label, int key, int alternate) {
            this.label = label;
            this.key = key;
            this.alternate = alternate;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private final Preferences preferences = Gdx.app.getPreferences("ironbound-r521-developer-controls");
    private final int[] keys = new int[ACTIONS.length];
    private boolean open, capture;
    private int selected;
    private String notice = "";

    PlatformerBindings() {
        defaults();
        for (Action action : ACTIONS) {
            int key = preferences.getInteger(action.name(), action.key);
            if (validKey(key)) keys[action.ordinal()] = key;
        }
        for (Action action : ACTIONS) {
            if (owner(keys[action.ordinal()], action) != null) {
                defaults();
                break;
            }
        }
        for (int key : keys) Gdx.input.setCatchKey(key, true);
    }

    private void defaults() {
        for (Action action : ACTIONS) keys[action.ordinal()] = action.key;
    }

    private int secondaryKey(Action action) { return keys[action.ordinal()] == action.key ? action.alternate : -1; }

    int axis(Action negative, Action positive) {
        return (held(positive) ? 1 : 0) - (held(negative) ? 1 : 0);
    }

    boolean held(Action action) {
        int alternate = secondaryKey(action);
        return Gdx.input.isKeyPressed(keys[action.ordinal()]) || alternate >= 0 && Gdx.input.isKeyPressed(alternate);
    }

    boolean pressed(Action action) {
        int alternate = secondaryKey(action);
        return Gdx.input.isKeyJustPressed(keys[action.ordinal()]) || alternate >= 0 && Gdx.input.isKeyJustPressed(alternate);
    }

    String label(Action action) { return Input.Keys.toString(keys[action.ordinal()]); }
    boolean open() { return open; }

    boolean update() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || open && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            open = !open;
            capture = false;
            notice = "";
            return true;
        }
        if (!open) return false;
        if (capture) {
            for (int key = 1; key <= Input.Keys.MAX_KEYCODE; key++) {
                if (!Gdx.input.isKeyJustPressed(key)) continue;
                bind(ACTIONS[selected], key);
                break;
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = (selected + ACTIONS.length - 1) % ACTIONS.length;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = (selected + 1) % ACTIONS.length;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            capture = true;
            notice = "Nhấn phím mới.";
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            defaults();
            preferences.clear();
            preferences.flush();
            notice = "Đã khôi phục phím mặc định.";
        }
        return true;
    }

    private void bind(Action action, int key) {
        Action conflict = owner(key, action);
        if (!validKey(key)) notice = "Phím dành cho menu hoặc Developer Mode.";
        else if (conflict != null) notice = "Phím đang dùng cho " + conflict.label + ".";
        else {
            keys[action.ordinal()] = key;
            Gdx.input.setCatchKey(key, true);
            preferences.putInteger(action.name(), key);
            preferences.flush();
            capture = false;
            notice = "Đã lưu phím.";
        }
    }

    private Action owner(int key, Action except) {
        for (Action action : ACTIONS) {
            if (action != except && (key == keys[action.ordinal()] || key == secondaryKey(action))) return action;
        }
        return null;
    }

    private static boolean validKey(int key) {
        return key > 0 && key <= Input.Keys.MAX_KEYCODE && Input.Keys.toString(key) != null
            && key != Input.Keys.ENTER && key != Input.Keys.ESCAPE && key != Input.Keys.TAB && key != Input.Keys.BACKSPACE
            && key != Input.Keys.L && key != Input.Keys.UP && key != Input.Keys.DOWN
            && (key < Input.Keys.F1 || key > Input.Keys.F12);
    }

    void draw(SpriteBatch batch, BitmapFont font, Texture pixel) {
        batch.setColor(0.055f, 0.045f, 0.04f, 0.98f);
        batch.draw(pixel, 188, 61, 584, 418);
        batch.setColor(0.67f, 0.46f, 0.25f, 1);
        batch.draw(pixel, 188, 61, 584, 2);
        batch.draw(pixel, 188, 477, 584, 2);
        batch.setColor(Color.WHITE);
        font.draw(batch, "Điều khiển phòng thử", 213, 450);
        for (int i = 0; i < ACTIONS.length; i++) {
            if (i == selected) {
                batch.setColor(0.32f, 0.22f, 0.13f, 1);
                batch.draw(pixel, 204, 404 - i * 24, 551, 22);
                batch.setColor(Color.WHITE);
            }
            Action action = ACTIONS[i];
            font.draw(batch, action.label, 217, 422 - i * 24);
            int alternate = secondaryKey(action);
            font.draw(batch, label(action) + (alternate >= 0 ? " / " + Input.Keys.toString(alternate) : ""), 530, 422 - i * 24);
        }
        font.draw(batch, "↑/↓ Chọn   Enter Đổi   Backspace Mặc định   Esc Đóng", 213, 111);
        font.draw(batch, notice, 213, 87);
    }
}
