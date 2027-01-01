package gearsmith.game.presentation.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.scene.PlatformerBindings;
import gearsmith.game.scene.PlatformerBindings.Action;

public final class R5Hud {
    private static final Color HP = Color.valueOf("bc4742");
    private static final Color STAMINA = Color.valueOf("4a9b67");
    private static final Color XP = Color.valueOf("6d539d");
    private static final Color GOLD = Color.valueOf("ffcf8d");
    private static final Color TEXT = Color.valueOf("fff2da");
    private final R5Assets.Frame panel, portrait, portraitFrame, meter, quest;
    private final Texture pixel;
    private final R5Assets assets;
    private final GlyphLayout text = new GlyphLayout();

    public R5Hud(R5Assets assets, Texture pixel, String heroId) {
        this.pixel = pixel;
        this.assets = assets;
        panel = assets.cell("ui.panel", "cell_0");
        portrait = assets.cell("ui.hero_portraits", heroId.substring(heroId.indexOf('.') + 1) + "_portrait");
        portraitFrame = assets.cell("ui.portrait_frame", "cell_0");
        meter = assets.cell("ui.meter", "cell_0");
        quest = assets.cell("ui.symbols", "quest");
    }

    public void draw(SpriteBatch batch, BitmapFont font, BitmapFont heading, int width, int height, int hp, int maxHp,
                     float stamina, float maxStamina, LevelProgression level, String title, String objective, String hint,
                     int ammunition, int capacity, String reloadKey) {
        portraitFrame.fit(batch, 8, height - 57, 49, 49, true);
        portrait.fit(batch, 17, height - 48, 31, 31, true);
        UiFonts.hudSize(font, 0.67f);
        font.setColor(GOLD);
        font.draw(batch, "Cấp " + level.current().number, 17, height - 51);

        UiFonts.hudSize(font, 0.60f);
        bar(batch, font, "HP " + hp + "/" + maxHp, hp / (float) maxHp, height - 19, HP);
        bar(batch, font, "TL " + (int) stamina + "/" + (int) maxStamina, stamina / maxStamina, height - 34, STAMINA);
        int threshold = level.current().threshold;
        boolean atCap = level.atCap();
        float fraction = atCap ? 1 : (level.experience() - threshold) / (float) (level.nextThreshold() - threshold);
        String xp = "EXP " + level.experience() + (atCap ? "" : "/" + level.nextThreshold());
        bar(batch, font, xp, fraction, height - 49, XP);
        if (capacity > 0) {
            font.setColor(TEXT);
            font.draw(batch, "Đạn " + ammunition + "/" + capacity + " · " + reloadKey + " Nạp", 69, height - 72);
        }

        int panelX = width - 198, panelY = height - 65;
        panel.panel(batch, panelX, panelY, 190, 56, 55, 9);
        quest.fit(batch, panelX + 8, panelY + 35, 13, 13, true);
        UiFonts.hudSize(heading, 0.74f);
        heading.setColor(GOLD);
        UiFonts.fit(heading, text, title, 155);
        heading.draw(batch, text, panelX + 25, panelY + 47);
        UiFonts.hudSize(font, 0.70f);
        font.setColor(TEXT);
        UiFonts.fitBlock(font, text, objective, TEXT, 168, 23, Align.left);
        font.draw(batch, text, panelX + 11, panelY + 30);

        if (!hint.isEmpty()) {
            panel.panel(batch, (width - 368) / 2f, 8, 368, 27, 55, 6);
            UiFonts.hudSize(font, 0.70f);
            UiFonts.fit(font, text, hint, 354);
            font.draw(batch, text, (width - text.width) / 2f, 26);
        }
    }

    public void skills(SpriteBatch batch, BitmapFont font, int width, int height, ClassActions state, int level,
                       String rune, float runeCooldown, PlatformerBindings controls) {
        UiFonts.hudSize(font, 0.60f);
        bar(batch, font, "Ember " + (int) state.ember() + "/" + (int) state.maximum(),
            state.ember() / Math.max(1, state.maximum()), height - 64, Color.TEAL);
        ClassSkill[] skills = state.definitions();
        for (int i = 0; i < skills.length; i++) {
            float x = width / 2f - 44 + 44 * i;
            ClassSkill skill = skills[i];
            boolean unlocked = level >= skill.unlockLevel;
            assets.cell("ui.slots", "normal").fit(batch, x, 39, 41, 35, true);
            if (!unlocked || state.ember() < skill.ember) batch.setColor(0.44f, 0.44f, 0.44f, 1);
            assets.cell("ui.class_skills", skill.id).fit(batch, x + 8, 44, 25, 23, true);
            batch.setColor(Color.WHITE);
            font.setColor(GOLD);
            float cooldown = state.cooldown(i);
            String label = !unlocked ? "Lv " + skill.unlockLevel : cooldown > 0 ? (int) Math.ceil(cooldown) + "s"
                : controls.label(i == 0 ? Action.SKILL_ONE : Action.SKILL_TWO);
            slotLabel(batch, font, x, label);
        }
        if (rune != null) {
            float x = width / 2f + 44;
            com.badlogic.gdx.utils.JsonValue icon = assets.manifest().require("campaign").require("itemIcons").require(rune);
            assets.cell("ui.slots", "normal").fit(batch, x, 39, 41, 35, true);
            assets.cell(icon.getString("assetId"), icon.getString("cell")).fit(batch, x + 8, 44, 25, 23, true);
            font.setColor(GOLD);
            slotLabel(batch, font, x, runeCooldown > 0 ? (int) Math.ceil(runeCooldown) + "s" : controls.label(Action.RUNE));
        }
    }

    public void quickItems(SpriteBatch batch, BitmapFont font, int width, int health, int energy, PlatformerBindings controls) {
        UiFonts.hudSize(font, 0.60f);
        quickItem(batch, font, width / 2f - 132, "health_potion", health, controls.label(Action.QUICK_ONE));
        quickItem(batch, font, width / 2f - 88, "energy_potion", energy, controls.label(Action.QUICK_TWO));
    }

    private void quickItem(SpriteBatch batch, BitmapFont font, float x, String item, int quantity, String key) {
        com.badlogic.gdx.utils.JsonValue icon = assets.manifest().require("campaign").require("itemIcons").get(item);
        assets.cell("ui.slots", "normal").fit(batch, x, 39, 41, 35, true);
        if (icon != null) {
            if (quantity == 0) batch.setColor(0.44f, 0.44f, 0.44f, 1);
            assets.cell(icon.getString("assetId"), icon.getString("cell")).fit(batch, x + 8, 44, 25, 23, true);
            batch.setColor(Color.WHITE);
        }
        font.setColor(GOLD);
        slotLabel(batch, font, x, key + " · " + quantity);
    }

    private void slotLabel(SpriteBatch batch, BitmapFont font, float x, String label) {
        UiFonts.hudSize(font, 0.60f);
        UiFonts.fit(font, text, label, 41);
        font.draw(batch, text, x + (41 - text.width) / 2f, 46);
    }

    private void bar(SpriteBatch batch, BitmapFont font, String label, float fraction, int y, Color color) {
        meter.panel(batch, 59, y, 118, 12, 37, 4);
        batch.setColor(color);
        batch.draw(pixel, 68, y + 3, 100 * fraction, 6);
        batch.setColor(Color.WHITE);
        font.setColor(TEXT);
        font.draw(batch, label, 59, y + 9, 118, Align.center, false);
    }

    public void boss(SpriteBatch batch, BitmapFont heading, int width, int height, String name, int hp, int maxHp) {
        int left = (width - 222) / 2;
        int bottom = height - 43;
        meter.panel(batch, left, bottom, 222, 15, 37, 6);
        batch.setColor(HP);
        batch.draw(pixel, left + 9, bottom + 4, 204f * hp / maxHp, 7);
        batch.setColor(Color.WHITE);
        UiFonts.hudSize(heading, 0.77f);
        heading.setColor(GOLD);
        UiFonts.fit(heading, text, name, 222);
        heading.draw(batch, text, left + (222 - text.width) / 2, bottom + 30);
    }
}
