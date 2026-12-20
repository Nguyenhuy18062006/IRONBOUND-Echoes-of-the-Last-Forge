package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.progression.LevelProgression;

public final class R5Hud {
    private static final Color HP = Color.valueOf("bc4742");
    private static final Color STAMINA = Color.valueOf("4a9b67");
    private static final Color XP = Color.valueOf("6d539d");
    private static final Color GOLD = Color.valueOf("ffcf8d");
    private static final Color TEXT = Color.valueOf("fff2da");
    private final R5Assets.Frame panel, portrait, portraitFrame, meter, quest;
    private final Texture pixel;

    public R5Hud(R5Assets assets, Texture pixel, String heroId) {
        this.pixel = pixel;
        panel = assets.cell("ui.panel", "cell_0");
        portrait = assets.cell("ui.hero_portraits", heroId.substring(heroId.indexOf('.') + 1) + "_portrait");
        portraitFrame = assets.cell("ui.portrait_frame", "cell_0");
        meter = assets.cell("ui.meter", "cell_0");
        quest = assets.cell("ui.symbols", "quest");
    }

    public void draw(SpriteBatch batch, BitmapFont font, int width, int height, int hp, int maxHp,
                     float stamina, float maxStamina, LevelProgression level, String title, String objective, String hint,
                     int ammunition, int capacity) {
        portraitFrame.fit(batch, 8, height - 57, 49, 49, true);
        portrait.fit(batch, 17, height - 48, 31, 31, true);
        font.getData().setScale(0.67f);
        font.setColor(GOLD);
        font.draw(batch, "Cấp " + level.current().number, 17, height - 51);

        font.getData().setScale(0.60f);
        bar(batch, font, "HP " + hp + "/" + maxHp, hp / (float) maxHp, height - 19, HP);
        bar(batch, font, "TL " + (int) stamina + "/" + (int) maxStamina, stamina / maxStamina, height - 34, STAMINA);
        int threshold = level.current().threshold;
        boolean atCap = level.atCap();
        float fraction = atCap ? 1 : (level.experience() - threshold) / (float) (level.nextThreshold() - threshold);
        String xp = "EXP " + level.experience() + (atCap ? "" : "/" + level.nextThreshold());
        bar(batch, font, xp, fraction, height - 49, XP);
        if (capacity > 0) {
            font.setColor(TEXT);
            font.draw(batch, "Đạn " + ammunition + "/" + capacity + " · X: Nạp", 69, height - 56);
        }

        int panelX = width - 198, panelY = height - 65;
        panel.panel(batch, panelX, panelY, 190, 56, 55, 9);
        quest.fit(batch, panelX + 8, panelY + 35, 13, 13, true);
        font.getData().setScale(0.74f);
        font.setColor(GOLD);
        font.draw(batch, title, panelX + 25, panelY + 47);
        font.getData().setScale(0.70f);
        font.setColor(TEXT);
        font.draw(batch, objective, panelX + 11, panelY + 30, 168, Align.left, true);

        if (!hint.isEmpty()) {
            panel.panel(batch, (width - 368) / 2f, 8, 368, 27, 55, 6);
            font.draw(batch, hint, (width - 354) / 2f, 26, 354, Align.center, false);
        }
    }

    private void bar(SpriteBatch batch, BitmapFont font, String label, float fraction, int y, Color color) {
        meter.panel(batch, 59, y, 118, 12, 37, 4);
        batch.setColor(color);
        batch.draw(pixel, 68, y + 3, 100 * fraction, 6);
        batch.setColor(Color.WHITE);
        font.setColor(TEXT);
        font.draw(batch, label, 59, y + 9, 118, Align.center, false);
    }

    public void boss(SpriteBatch batch, BitmapFont font, int width, int height, String name, int hp, int maxHp) {
        int left = (width - 222) / 2;
        int bottom = height - 43;
        meter.panel(batch, left, bottom, 222, 15, 37, 6);
        batch.setColor(HP);
        batch.draw(pixel, left + 9, bottom + 4, 204f * hp / maxHp, 7);
        batch.setColor(Color.WHITE);
        font.getData().setScale(0.77f);
        font.setColor(GOLD);
        font.draw(batch, name, left, bottom + 27, 222, Align.center, false);
    }
}
