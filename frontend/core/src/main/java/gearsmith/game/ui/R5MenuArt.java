package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;

public final class R5MenuArt {
    private static final Color IVORY = Color.valueOf("ffedca");
    private static final Color DISABLED = Color.valueOf("c4b29c");
    private final R5Assets.Frame background, logo, border, normal, selected, disabled, panel;
    private final Rectangle logoBox;
    private final Rectangle[] buttons;
    private final GlyphLayout text = new GlyphLayout();
    private final int width, height;

    public R5MenuArt(R5Assets assets, int width, int height) {
        this.width = width;
        this.height = height;
        JsonValue layout = assets.manifest().require("menu");
        background = assets.cell(layout.getString("background"), "cell_0");
        logo = assets.cell(layout.getString("logo"), "cell_0");
        border = assets.cell("ui.screen_border", "cell_0");
        String skin = layout.getString("buttonSkin");
        normal = assets.cell(skin, "normal");
        selected = assets.cell(skin, "selected");
        disabled = assets.cell(skin, "disabled");
        panel = assets.cell("ui.panel", "cell_0");
        logoBox = box(layout.require("logoBox"));
        JsonValue buttonBoxes = layout.require("buttonBoxes");
        buttons = new Rectangle[buttonBoxes.size];
        for (int i = 0; i < buttons.length; i++) buttons[i] = box(buttonBoxes.get(i));
    }

    private Rectangle box(JsonValue box) {
        float w = box.getFloat(2) * width;
        float h = box.getFloat(3) * height;
        return new Rectangle(box.getFloat(0) * width, (1 - box.getFloat(1)) * height - h, w, h);
    }

    public Rectangle button(int index) {
        return buttons[index];
    }

    public Rectangle dialogButton(int index, Rectangle out) {
        return out.set(571, 376 - index * 37, 294, 30);
    }

    public void backdrop(SpriteBatch batch) {
        background.fit(batch, 0, 0, width, height, false);
        logo.fit(batch, logoBox.x, logoBox.y, logoBox.width, logoBox.height, true);
    }

    public void frame(SpriteBatch batch) {
        border.fit(batch, 0, 0, width, height, false);
    }

    public void dialog(SpriteBatch batch, BitmapFont font, String title, String notice) {
        panel.panel(batch, 542, 72, 352, 399, 55, 15);
        font.getData().setScale(1.4f);
        font.setColor(IVORY);
        text.setText(font, title);
        if (text.width > 312) {
            font.getData().setScale(1.4f * 312 / text.width);
            text.setText(font, title);
        }
        font.draw(batch, text, 718 - text.width / 2, 438);
        if (!notice.isEmpty()) {
            font.getData().setScale(0.87f);
            font.draw(batch, notice, 565, 146, 306, Align.center, true);
        }
    }

    public void panel(SpriteBatch batch, float x, float y, float width, float height) {
        panel.panel(batch, x, y, width, height, 55, 12);
    }

    public void button(SpriteBatch batch, BitmapFont font, int index, String label,
                       boolean enabled, boolean focused, boolean hovered, boolean pressed) {
        button(batch, font, buttons[index], label, enabled, focused, hovered, pressed);
    }

    public void button(SpriteBatch batch, BitmapFont font, Rectangle box, String label,
                       boolean enabled, boolean focused, boolean hovered, boolean pressed) {
        R5Assets.Frame skin = !enabled ? disabled : focused || hovered ? selected : normal;
        if (enabled && pressed) batch.setColor(0.82f, 0.74f, 0.62f, 1);
        else if (enabled && hovered && !focused) batch.setColor(1, 0.9f, 0.75f, 0.95f);
        skin.panel(batch, box.x, box.y, box.width, box.height, 49, 14);
        batch.setColor(Color.WHITE);
        font.getData().setScale(1.12f);
        font.setColor(enabled ? IVORY : DISABLED);
        text.setText(font, label);
        if (text.width > box.width - 22) {
            font.getData().setScale(1.12f * (box.width - 22) / text.width);
            text.setText(font, label);
        }
        font.draw(batch, text, box.x + (box.width - text.width) / 2,
            box.y + (box.height + text.height) / 2 - (pressed ? 1 : 0));
    }
}
