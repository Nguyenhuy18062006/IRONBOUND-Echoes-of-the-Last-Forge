package gearsmith.game.scene;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import gearsmith.game.platformer.AttackPress;

public final class PlatformerBindings {
    private static final int MOUSE = 512;

    public enum Action {
        LEFT("Sang trái", Input.Keys.A, Input.Keys.LEFT),
        RIGHT("Sang phải", Input.Keys.D, Input.Keys.RIGHT),
        UP("Leo lên", Input.Keys.W, Input.Keys.UP),
        DOWN("Leo xuống / rơi", Input.Keys.S, Input.Keys.DOWN),
        JUMP("Nhảy", Input.Keys.SPACE, -1),
        DASH("Lướt", Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT),
        PRIMARY("Đánh / giữ tích lực", MOUSE + Input.Buttons.LEFT, -1),
        GUARD("Đỡ / parry", MOUSE + Input.Buttons.RIGHT, -1),
        RELOAD("Nạp đạn", Input.Keys.R, -1),
        SKILL_ONE("Kỹ năng 1", Input.Keys.Q, -1),
        SKILL_TWO("Kỹ năng 2", Input.Keys.E, -1),
        INTERACT("Tương tác", Input.Keys.F, -1),
        QUICK_ONE("Vật phẩm nhanh 1", Input.Keys.NUM_1, -1),
        QUICK_TWO("Vật phẩm nhanh 2", Input.Keys.NUM_2, -1),
        CHARACTER("Menu nhân vật", Input.Keys.TAB, -1),
        MAP("Bản đồ", Input.Keys.M, -1),
        PAUSE("Tạm dừng", Input.Keys.ESCAPE, -1),
        JOURNAL("Nhật ký", Input.Keys.J, -1),
        RUNE("Rune trang bị", Input.Keys.NUM_3, -1),
        TUTORIAL("Bỏ qua hướng dẫn", Input.Keys.BACKSPACE, -1);

        final String label;
        final int key, alternate;

        Action(String label, int key, int alternate) {
            this.label = label;
            this.key = key;
            this.alternate = alternate;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private final Preferences preferences = Gdx.app.getPreferences("ironbound-r532-controls");
    private final int[] keys = new int[ACTIONS.length];
    private final boolean[] blocked = new boolean[ACTIONS.length];
    private final AttackPress attack = new AttackPress();
    private int[] original;
    private boolean open, capture;
    private int selected;
    private String notice = "";

    public PlatformerBindings() {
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
        catchKeys();
    }

    private void defaults() {
        for (Action action : ACTIONS) keys[action.ordinal()] = action.key;
    }

    private int secondaryKey(Action action) { return keys[action.ordinal()] == action.key ? action.alternate : -1; }

    public int axis(Action negative, Action positive) {
        return (held(positive) ? 1 : 0) - (held(negative) ? 1 : 0);
    }

    public boolean held(Action action) {
        return !blocked[action.ordinal()] && physicallyHeld(action);
    }

    private boolean physicallyHeld(Action action) {
        int alternate = secondaryKey(action);
        int input = keys[action.ordinal()];
        return (input >= MOUSE ? Gdx.input.isButtonPressed(input - MOUSE) : Gdx.input.isKeyPressed(input))
            || alternate >= 0 && Gdx.input.isKeyPressed(alternate);
    }

    public boolean pressed(Action action) {
        if (blocked[action.ordinal()]) return false;
        int alternate = secondaryKey(action);
        int input = keys[action.ordinal()];
        return (input >= MOUSE ? Gdx.input.isButtonJustPressed(input - MOUSE) : Gdx.input.isKeyJustPressed(input))
            || alternate >= 0 && Gdx.input.isKeyJustPressed(alternate);
    }

    public String label(Action action) {
        int input = keys[action.ordinal()];
        if (input == MOUSE + Input.Buttons.LEFT) return "Chuột trái";
        if (input == MOUSE + Input.Buttons.RIGHT) return "Chuột phải";
        if (input >= MOUSE) return "Chuột " + (1 + input - MOUSE);
        if (input == Input.Keys.BACKSPACE) return "Backspace";
        return Input.Keys.toString(input);
    }

    public void beginFrame() {
        for (Action action : ACTIONS) {
            if (blocked[action.ordinal()] && !physicallyHeld(action)) blocked[action.ordinal()] = false;
        }
    }

    public AttackPress attack(float dt) {
        attack.update(dt, pressed(Action.PRIMARY), held(Action.PRIMARY));
        return attack;
    }

    public void suspendGameplay() {
        for (Action action : ACTIONS) blocked[action.ordinal()] = physicallyHeld(action);
        attack.cancel(physicallyHeld(Action.PRIMARY));
    }

    public boolean open() { return open; }

    public void openEditor() {
        original = new int[keys.length];
        System.arraycopy(keys, 0, original, 0, keys.length);
        open = true;
        capture = false;
        notice = "";
        suspendGameplay();
    }

    public boolean update() {
        if (!open) return false;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            System.arraycopy(original, 0, keys, 0, keys.length);
            open = false;
            capture = false;
            notice = "";
            suspendGameplay();
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) {
            for (Action action : ACTIONS) preferences.putInteger(action.name(), keys[action.ordinal()]);
            preferences.flush();
            catchKeys();
            open = capture = false;
            suspendGameplay();
        } else if (capture) {
            int key = addedInput();
            if (key >= 0) bind(ACTIONS[selected], key);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = (selected + ACTIONS.length - 1) % ACTIONS.length;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = (selected + 1) % ACTIONS.length;
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            capture = true;
            notice = "Nhấn phím mới.";
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            defaults();
            notice = "Đã khôi phục phím mặc định.";
        }
        return true;
    }

    private int addedInput() {
        for (int button = Input.Buttons.LEFT; button <= Input.Buttons.FORWARD; button++) {
            if (Gdx.input.isButtonJustPressed(button)) return MOUSE + button;
        }
        for (int key = 1; key <= Input.Keys.MAX_KEYCODE; key++) {
            if (Gdx.input.isKeyJustPressed(key)) return key;
        }
        return -1;
    }

    private void catchKeys() {
        for (int key : keys) if (key < MOUSE) Gdx.input.setCatchKey(key, true);
    }

    private void bind(Action action, int key) {
        Action conflict = owner(key, action);
        if (!validKey(key)) notice = "Phím dành cho menu hoặc Developer Mode.";
        else if (conflict != null) notice = "Phím đang dùng cho " + conflict.label + ".";
        else {
            keys[action.ordinal()] = key;
            capture = false;
            notice = "Đã đổi. Nhấn F10 để áp dụng.";
        }
    }

    private Action owner(int key, Action except) {
        for (Action action : ACTIONS) {
            if (action != except && (key == keys[action.ordinal()] || key == secondaryKey(action))) return action;
        }
        return null;
    }

    private static boolean validKey(int key) {
        if (key >= MOUSE && key <= MOUSE + Input.Buttons.FORWARD) return true;
        return key > 0 && key <= Input.Keys.MAX_KEYCODE && Input.Keys.toString(key) != null
            && key != Input.Keys.ENTER && key != Input.Keys.UP && key != Input.Keys.DOWN
            && (key < Input.Keys.F1 || key > Input.Keys.F12);
    }

    public void draw(SpriteBatch batch, BitmapFont font, Texture pixel) {
        UiFonts.size(font, 0.92f);
        batch.setColor(0.055f, 0.045f, 0.04f, 0.98f);
        batch.draw(pixel, 188, 61, 584, 418);
        batch.setColor(0.67f, 0.46f, 0.25f, 1);
        batch.draw(pixel, 188, 61, 584, 2);
        batch.draw(pixel, 188, 477, 584, 2);
        batch.setColor(Color.WHITE);
        font.draw(batch, "Điều khiển", 213, 459);
        for (int i = 0; i < ACTIONS.length; i++) {
            if (i == selected) {
                batch.setColor(0.32f, 0.22f, 0.13f, 1);
                batch.draw(pixel, 204, 426 - i * 17, 551, 16);
                batch.setColor(Color.WHITE);
            }
            Action action = ACTIONS[i];
            font.draw(batch, action.label, 217, 440 - i * 17);
            int alternate = secondaryKey(action);
            font.draw(batch, label(action) + (alternate >= 0 ? " / " + Input.Keys.toString(alternate) : ""), 530, 440 - i * 17);
        }
        font.draw(batch, "↑/↓ Chọn   Enter Đổi   Backspace Mặc định   F10 Áp dụng   Esc Hủy", 213, 100);
        font.draw(batch, notice, 213, 78);
    }
}
