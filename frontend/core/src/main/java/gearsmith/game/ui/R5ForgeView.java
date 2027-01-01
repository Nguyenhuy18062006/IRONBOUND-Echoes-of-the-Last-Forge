package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.application.CampaignPanels;
import java.util.List;
import java.util.Map;

public final class R5ForgeView {
    private static final Color GOLD = Color.valueOf("f6c37d");
    private static final Color TEXT = Color.valueOf("f9e9cd");
    private static final Color RISK = Color.valueOf("ef9c82");
    private static final int PAGE = 9;
    private static final String[] TABS = {"Rèn", "Cường hóa", "Sửa chữa", "Bảo hộ", "Khảm Rune"};
    private final R5Assets assets;
    private final R5MenuArt menu;
    private final R5Assets.Frame backdrop, slot;
    private final JsonValue catalog, icons;
    private final Rectangle back = new Rectangle(42, 31, 148, 31);
    private final Rectangle action = new Rectangle(595, 64, 313, 36);
    private final Rectangle tab = new Rectangle(49, 420, 424, 35);
    private final Rectangle row = new Rectangle();
    private final Rectangle check = new Rectangle(595, 109, 313, 31);
    private List<ForgeService.Offer> offers;
    private int mode, index;
    private boolean confirming;

    public R5ForgeView(R5Assets assets, R5MenuArt menu) {
        this.assets = assets;
        this.menu = menu;
        JsonValue campaign = assets.manifest().require("campaign");
        catalog = campaign.require("items");
        icons = campaign.require("itemIcons");
        backdrop = assets.cell("ui.forge.background", "cell_0");
        slot = assets.cell("ui.slots", "selected");
    }

    public void open(CampaignPanels.Forge state) {
        mode = index = 0;
        refresh(state);
    }

    public void refresh(CampaignPanels.Forge state) {
        offers = state.forgeOffers(ForgeService.Action.values()[mode]);
        index = Math.max(0, Math.min(index, offers.size() - 1));
        confirming = false;
    }

    public void nextTab(CampaignPanels.Forge state) {
        mode = (mode + 1) % TABS.length;
        index = 0;
        refresh(state);
    }

    public void move(int direction) {
        index = Math.max(0, Math.min(index + direction, offers.size() - 1));
        confirming = false;
    }

    public boolean overBack(Vector2 p) { return back.contains(p); }
    public boolean overAction(Vector2 p) { return action.contains(p); }
    public boolean overTab(Vector2 p) { return tab.contains(p); }
    public boolean cancel() {
        if (!confirming) return false;
        confirming = false;
        return true;
    }

    public void select(Vector2 p) {
        int first = index / PAGE * PAGE;
        for (int i = 0; i < Math.min(PAGE, offers.size() - first); i++) {
            if (row(i).contains(p)) {
                index = first + i;
                confirming = false;
                return;
            }
        }
    }

    private Rectangle row(int offset) {
        return row.set(54, 379 - 35 * offset, 412, 29);
    }

    public ForgeService.Offer confirm() {
        if (offers.isEmpty() || !offers.get(index).valid()) return null;
        if (confirming) return offers.get(index);
        confirming = true;
        return null;
    }

    public void draw(SpriteBatch batch, BitmapFont font, CampaignPanels.Forge state, Vector2 pointer, String notice) {
        backdrop.fit(batch, 0, 0, 960, 540, false);
        menu.panel(batch, 34, 74, 452, 410);
        menu.panel(batch, 502, 45, 427, 439);
        text(batch, menu.heading(), "Lò rèn", 54, 479, 1.35f, GOLD);
        menu.button(batch, font, tab, "Tab: " + TABS[mode], true, false, overTab(pointer), false);
        int start = index / PAGE * PAGE;
        for (int i = 0; i < Math.min(PAGE, offers.size() - start); i++) {
            ForgeService.Offer offer = offers.get(start + i);
            String item = offer.output.getString("nameVi");
            Rectangle target = row(i);
            menu.button(batch, font, target, item, offer.valid(), start + i == index, target.contains(pointer), false);
        }
        if (!offers.isEmpty()) drawOffer(batch, font, state, offers.get(index), pointer);
        text(batch, font, state.gold() + " xu", 62, 102, 0.95f, GOLD);
        text(batch, font, (start / PAGE + 1) + "/" + Math.max(1, (offers.size() + PAGE - 1) / PAGE), 419, 102, 0.88f, TEXT);
        if (!notice.isEmpty()) text(batch, font, notice, 527, 177, 0.92f, GOLD);
        menu.button(batch, font, back, "Quay lại", true, false, overBack(pointer), false);
        menu.frame(batch);
    }

    private void drawOffer(SpriteBatch batch, BitmapFont font, CampaignPanels.Forge state, ForgeService.Offer offer, Vector2 pointer) {
        JsonValue icon = icons.require(offer.output.name);
        slot.fit(batch, 524, 386, 70, 67, true);
        assets.cell(icon.getString("assetId"), icon.getString("cell")).fit(batch, 536, 398, 46, 43, true);
        text(batch, menu.heading(), offer.output.getString("nameVi"), 610, 438, 1.21f, GOLD);
        if (offer.predecessor != null && state.items().containsKey(offer.predecessor)) {
            JsonValue previous = catalog.require(offer.predecessor);
            GearLedger.Item gear = state.condition(previous);
            text(batch, font, "Độ bền " + gear.durability + "/" + GearLedger.maxDurability(previous)
                + " · Hạng +" + gear.rank + " · Ấn " + gear.ward, 610, 408, 0.9f, TEXT);
        }
        text(batch, menu.heading(), "Nguyên liệu", 526, 367, 1.13f, GOLD);
        float y = 342;
        for (Map.Entry<String, Integer> ingredient : offer.costs.entrySet()) {
            JsonValue entry = catalog.require(ingredient.getKey());
            int owned = state.items().getOrDefault(entry.name, 0);
            text(batch, font, entry.getString("nameVi") + "  " + owned + "/" + ingredient.getValue(), 535, y, 0.93f,
                owned >= ingredient.getValue() ? TEXT : RISK);
            y -= 21;
        }
        text(batch, font, "Chi phí " + offer.coin + " xu", 535, y - 2, 0.93f, TEXT);
        text(batch, font, "Thành công " + percent(offer.success) + " · Hỏng " + percent(10_000 - offer.success - offer.destruction)
            + " · Phá hủy " + percent(offer.destruction), 526, 201, 0.88f, offer.destruction > 0 ? RISK : GOLD);
        UiFonts.size(font, 0.87f);
        font.setColor(confirming ? RISK : TEXT);
        String explanation = confirming ? (offer.destruction > 0 ? "Xác nhận rèn và chấp nhận rủi ro mất trang bị." : "Xác nhận dùng nguyên liệu và xu.")
            : offer.error == null ? "" : offer.error;
        font.draw(batch, explanation, check.x, check.y + 20, check.width, Align.center, true);
        menu.button(batch, font, action, confirming ? "Xác nhận" : offer.label == null ? TABS[mode] : offer.label,
            offer.valid(), true, overAction(pointer), false);
    }

    private static String percent(int basisPoints) {
        int decimals = basisPoints % 100;
        return basisPoints / 100 + (decimals == 0 ? "" : "," + (decimals < 10 ? "0" : "") + decimals) + "%";
    }

    private static void text(SpriteBatch batch, BitmapFont font, String value, float x, float y, float scale, Color color) {
        UiFonts.size(font, scale);
        font.setColor(color);
        font.draw(batch, value, x, y);
    }
}
