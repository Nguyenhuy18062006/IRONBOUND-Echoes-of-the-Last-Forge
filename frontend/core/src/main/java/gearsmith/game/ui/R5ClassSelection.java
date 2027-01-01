package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;

public final class R5ClassSelection {
    private static final Color GOLD = Color.valueOf("f6c37d");
    private static final Color TEXT = Color.valueOf("f9e9cd");
    private final R5Assets.Frame background, panel, focus;
    private final R5Assets.Frame[] lineup;
    private final Rectangle[] cards;
    private final Rectangle details, back, confirm;
    private final R5MenuArt menu;
    private final JsonValue heroes;
    private final GlyphLayout text = new GlyphLayout();
    private final int width, height;
    private int selection;

    public R5ClassSelection(R5Assets assets, R5MenuArt menu, int width, int height) {
        this.menu = menu;
        this.width = width;
        this.height = height;
        JsonValue layout = assets.manifest().require("classSelection");
        heroes = assets.manifest().require("heroes");
        background = assets.cell(layout.getString("background"), "cell_0");
        panel = assets.cell("ui.panel", "cell_0");
        focus = assets.cell("ui.buttons", "selected");
        JsonValue boxes = layout.require("lineupBoxes");
        lineup = new R5Assets.Frame[heroes.size];
        cards = new Rectangle[heroes.size];
        for (int index = 0; index < lineup.length; index++) {
            String id = heroes.get(index).getString("id");
            lineup[index] = assets.frame(assets.action(id + "/native", "idle"), 0);
            cards[index] = box(boxes.get(index));
        }
        details = box(layout.require("infoBox"));
        back = box(layout.require("backBox"));
        confirm = box(layout.require("confirmBox"));
    }

    private Rectangle box(JsonValue values) {
        float h = values.getFloat(3) * height;
        return new Rectangle(values.getFloat(0) * width, height - values.getFloat(1) * height - h,
            values.getFloat(2) * width, h);
    }

    public void move(int step) {
        selection = (selection + step + heroes.size) % heroes.size;
    }

    public void selectAt(Vector2 pointer) {
        for (int i = 0; i < cards.length; i++) {
            if (cards[i].contains(pointer)) selection = i;
        }
    }

    public boolean overBack(Vector2 pointer) { return back.contains(pointer); }

    public boolean overConfirm(Vector2 pointer) { return confirm.contains(pointer); }

    public JsonValue selected() { return heroes.get(selection); }

    public void draw(SpriteBatch batch, BitmapFont font, Vector2 pointer) {
        background.fit(batch, 0, 0, width, height, false);
        BitmapFont heading = menu.heading();
        UiFonts.size(heading, 1.7f);
        heading.setColor(GOLD);
        heading.draw(batch, "Chọn nhân vật", cards[0].x, height - 65);
        for (int i = 0; i < lineup.length; i++) {
            Rectangle card = cards[i];
            if (i == selection) focus.panel(batch, card.x + 2, card.y - 16, card.width - 4, 30, 49, 13);
            lineup[i].fit(batch, card.x + 2, card.y + 26, card.width - 4, card.height - 27, true);
            UiFonts.size(font, 0.78f);
            font.setColor(i == selection || card.contains(pointer) ? GOLD : TEXT);
            font.draw(batch, heroes.get(i).getString("name"), card.x, card.y + 3, card.width, Align.center, false);
        }
        panel.panel(batch, details.x, details.y, details.width, details.height, 55, 12);
        drawDetails(batch, font);
        menu.button(batch, font, back, "Quay lại", true, false, overBack(pointer), false);
        menu.button(batch, font, confirm, "Xác nhận", true, true, overConfirm(pointer), false);
        menu.frame(batch);
    }

    private void drawDetails(SpriteBatch batch, BitmapFont font) {
        JsonValue hero = selected();
        JsonValue stats = hero.require("stats");
        float y = details.y + details.height - 21;
        y = line(batch, menu.heading(), hero.getString("name"), y, 1.2f, GOLD) - 3;
        y = line(batch, font, hero.getString("roleVi"), y, 0.88f, TEXT) - 10;
        y = line(batch, font, "HP " + stats.getInt("maxHp") + "   Thể lực " + stats.getInt("maxStamina")
            + "   Ember " + stats.getInt("maxEmber"), y, 0.85f, TEXT) - 5;
        y = line(batch, font, "Tấn công " + stats.getInt("attack") + "   Phòng thủ " + stats.getInt("defense"), y, 0.85f, TEXT) - 8;
        y = line(batch, menu.heading(), hero.require("weapon").getString("nameVi"), y, 0.99f, GOLD) - 9;
        y = line(batch, font, hero.getString("strength"), y, 0.86f, TEXT) - 7;
        y = line(batch, font, hero.getString("weakness"), y, 0.86f, TEXT) - 14;
        for (JsonValue skill : hero.require("abilities")) {
            y = line(batch, font, "Cấp " + skill.getInt("unlockLevel") + " · " + skill.getString("nameVi"), y, 0.88f, GOLD) - 4;
            y = line(batch, font, skill.getString("descriptionVi"), y, 0.83f, TEXT) - 9;
        }
    }

    private float line(SpriteBatch batch, BitmapFont font, String value, float y, float scale, Color color) {
        UiFonts.size(font, scale);
        text.setText(font, value, color, details.width - 28, Align.left, true);
        font.draw(batch, text, details.x + 14, y);
        return y - text.height;
    }
}
