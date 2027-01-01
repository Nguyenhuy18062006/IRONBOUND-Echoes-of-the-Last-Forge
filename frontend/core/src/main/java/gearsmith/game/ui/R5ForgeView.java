package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.application.CampaignPanels;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.presentation.UiFonts;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.ForgeService.ItemView;
import gearsmith.game.progression.ForgeService.Offer;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class R5ForgeView {
    private static final Color GOLD = Color.valueOf("f6c37d");
    private static final Color TEXT = Color.valueOf("f9e9cd");
    private static final Color MUTED = Color.valueOf("c4b29c");
    private static final Color GAIN = Color.valueOf("a2d98a");
    private static final Color RISK = Color.valueOf("ef9c82");
    private static final Color DESTROY = Color.valueOf("d9a0f0");
    private static final Color RULE = Color.valueOf("91663b");
    private static final Color BAR_BG = Color.valueOf("35241e");
    private static final Color SHADE = Color.valueOf("080609b8");
    private static final int ROWS = 5;
    private static final String[] TABS = {"Rèn mới", "Cường hóa", "Sửa chữa", "Bảo hộ", "Khảm Rune"};
    private static final ForgeService.Action[] ACTIONS = ForgeService.Action.values();
    private static final String[] STATS = {"attack", "defense", "maxHp", "maxEmber",
        "critChancePct", "thermalResistPct", "cooldownReductionPct", "moveSpeedPct"};
    private static final String[] STAT_NAMES = {"Sức công", "Phòng thủ", "HP tối đa", "Ember tối đa",
        "Chí mạng", "Kháng nhiệt", "Giảm hồi chiêu", "Tốc độ"};

    private final R5Assets assets;
    private final R5MenuArt menu;
    private final Texture pixel;
    private final R5Assets.Frame backdrop, normalSlot, litSlot;
    private final JsonValue catalog, icons, rarities;
    private final GlyphLayout text = new GlyphLayout();
    private final Map<String, R5Assets.Frame> iconCache = new HashMap<>();
    private final Map<String, Color> rarityColors = new HashMap<>();
    private final Rectangle back = new Rectangle(24, 16, 142, 34);
    private final Rectangle action = new Rectangle(638, 65, 284, 35);
    private final Rectangle list = new Rectangle(23, 75, 273, 365);
    private final Rectangle cancel = new Rectangle(307, 148, 151, 38);
    private final Rectangle accept = new Rectangle(480, 148, 171, 38);
    private final Rectangle row = new Rectangle();
    private final Rectangle[] tabs = new Rectangle[TABS.length];
    private List<Offer> offers = Collections.emptyList();
    private int mode, index, first;
    private boolean confirming, confirmReleased;
    private float confirmDelay;

    public R5ForgeView(R5Assets assets, R5MenuArt menu, Texture pixel) {
        this.assets = assets;
        this.menu = menu;
        this.pixel = pixel;
        JsonValue campaign = assets.manifest().require("campaign");
        catalog = campaign.require("items");
        icons = campaign.require("itemIcons");
        rarities = campaign.require("rarities");
        backdrop = assets.cell("ui.forge.background", "cell_0");
        normalSlot = assets.cell("ui.slots", "normal");
        litSlot = assets.cell("ui.slots", "selected");
        for (JsonValue rarity : rarities) rarityColors.put(rarity.name, Color.valueOf(rarity.getString("color")));
        for (int i = 0; i < tabs.length; i++) tabs[i] = new Rectangle(22 + i * 184, 445, 180, 38);
    }

    public void open(CampaignPanels.Forge state) {
        selectTab(state, 0);
    }

    public void refresh(CampaignPanels.Forge state) {
        Offer previous = selected();
        offers = state.forgeOffers(ACTIONS[mode]);
        if (previous != null) {
            for (int i = 0; i < offers.size(); i++) {
                Offer offer = offers.get(i);
                if (offer.key.equals(previous.key) || offer.output.name.equals(previous.output.name)) {
                    index = i;
                    break;
                }
            }
        }
        move(0);
        confirming = false;
    }

    private void selectTab(CampaignPanels.Forge state, int next) {
        mode = next;
        index = first = 0;
        offers = state.forgeOffers(ACTIONS[mode]);
        confirming = false;
    }

    public void nextTab(CampaignPanels.Forge state) { selectTab(state, (mode + 1) % TABS.length); }

    public boolean clickTab(CampaignPanels.Forge state, Vector2 p) {
        for (int i = 0; i < tabs.length; i++) {
            if (!tabs[i].contains(p)) continue;
            if (i != mode) selectTab(state, i);
            return true;
        }
        return false;
    }

    public void move(int direction) {
        index = Math.max(0, Math.min(index + direction, offers.size() - 1));
        first = Math.max(0, Math.min(first, offers.size() - ROWS));
        if (index < first) first = index;
        if (index >= first + ROWS) first = index - ROWS + 1;
    }

    public boolean overList(Vector2 p) { return list.contains(p); }
    public boolean overBack(Vector2 p) { return (confirming ? cancel : back).contains(p); }
    public boolean overAction(Vector2 p) { return (confirming ? accept : action).contains(p); }
    public boolean confirming() { return confirming; }

    public boolean cancel() {
        if (!confirming) return false;
        confirming = false;
        return true;
    }

    public void advance(float dt, boolean confirmHeld) {
        confirmDelay = Math.max(0, confirmDelay - dt);
        if (!confirmHeld) confirmReleased = true;
    }

    public void select(Vector2 p) {
        for (int i = 0; i < Math.min(ROWS, offers.size() - first); i++) {
            if (!row(i).contains(p)) continue;
            index = first + i;
            return;
        }
    }

    private Rectangle row(int offset) { return row.set(33, 350 - 52 * offset, 254, 48); }

    private Offer selected() { return offers.isEmpty() ? null : offers.get(index); }

    public Offer confirm() {
        Offer offer = selected();
        if (offer == null || !offer.valid()) return null;
        if (confirming) {
            if (!confirmReleased || confirmDelay > 0) return null;
            confirming = false;
            return offer;
        }
        confirming = true;
        confirmReleased = false;
        confirmDelay = 0.25f;
        return null;
    }

    public void draw(SpriteBatch batch, BitmapFont font, CampaignPanels.Forge state, Vector2 pointer, String notice) {
        backdrop.fit(batch, 0, 0, 960, 540, false);
        menu.panel(batch, 230, 488, 500, 42);
        line(batch, menu.heading(), "Lò Rèn Tro Tàn", 245, 523, 470, 1.52f, GOLD, Align.center);
        menu.panel(batch, 747, 492, 191, 34);
        icon("coin").fit(batch, 760, 496, 23, 25, true);
        line(batch, font, state.gold() + " xu", 791, 516, 131, 1.0f, TEXT, Align.right);

        for (int i = 0; i < tabs.length; i++) {
            menu.button(batch, font, tabs[i], TABS[i], true, i == mode, !confirming && tabs[i].contains(pointer), false);
        }

        menu.panel(batch, 22, 59, 276, 381);
        menu.panel(batch, 304, 59, 310, 381);
        menu.panel(batch, 620, 59, 318, 381);
        title(batch, mode == 0 ? "Công thức" : mode == 4 ? "Rune" : "Trang bị", 35, 428, 249);
        title(batch, "Xem trước", 319, 428, 280);
        title(batch, "Nguyên liệu", 635, 428, 288);
        Offer offer = selected();
        if (offer == null) {
            block(batch, font, mode == 4 ? "Chưa có Rune trong túi." : "Chưa có vật phẩm phù hợp trong túi.",
                39, 379, 240, 45, 0.93f, MUTED, Align.left);
        } else {
            for (int i = 0; i < Math.min(ROWS, offers.size() - first); i++) {
                drawRow(batch, font, offers.get(first + i), row(i), index == first + i, pointer);
            }
            line(batch, font, (index + 1) + " / " + offers.size(), 36, 116, 245, 0.83f, MUTED, Align.right);
            drawItem(batch, font, offer);
            drawCosts(batch, font, state, offer, pointer);
        }
        if (!notice.isEmpty() && !confirming) {
            block(batch, font, notice, 312, 42, 602, 31, 0.94f, GOLD, Align.right);
        }
        menu.button(batch, font, back, "Quay lại", true, false, !confirming && overBack(pointer), false);
        menu.frame(batch);
        if (confirming && offer != null) drawConfirmation(batch, font, offer, pointer);
        font.setColor(Color.WHITE);
    }

    private void drawRow(SpriteBatch batch, BitmapFont font, Offer offer, Rectangle box, boolean active, Vector2 pointer) {
        menu.button(batch, font, box, "", true, active, !confirming && box.contains(pointer), false);
        float x = box.x + 8, y = box.y + 5;
        (active ? litSlot : normalSlot).fit(batch, x, y, 36, 37, true);
        icon(offer.output.name).fit(batch, x + 4, y + 4, 28, 29, true);
        line(batch, menu.heading(), name(offer.output), x + 47, y + 37, 189, 0.99f, TEXT, Align.left);
        line(batch, font, rarity(offer.output), x + 47, y + 17, 108, 0.78f, rarityColor(offer.output), Align.left);
        String badge = offer.valid() ? offer.before != null && offer.before.equipped ? "Đang dùng" : "" : "Khóa";
        if (offer.before != null && rankable(offer.before.definition) && offer.action != ForgeService.Action.SOCKET) {
            badge = "+" + offer.before.rank + (badge.isEmpty() ? "" : " · " + badge);
        }
        line(batch, font, badge, x + 155, y + 17, 80, 0.76f, offer.valid() ? GOLD : RISK, Align.right);
    }

    private void drawItem(SpriteBatch batch, BitmapFont font, Offer offer) {
        ItemView previous = offer.before, next = offer.after;
        JsonValue shown = offer.output;
        menu.panel(batch, 385, 274, 148, 113);
        icon(shown.name).fit(batch, 399, 284, 120, 94, true);
        line(batch, menu.heading(), name(shown), 322, 267, 274, 1.32f, GOLD, Align.center);
        line(batch, font, rarity(shown), 322, 239, 274, 0.88f, rarityColor(shown), Align.center);
        rect(batch, RULE, 322, 222, 274, 1);

        if (offer.action == ForgeService.Action.SOCKET) {
            drawRune(batch, font, offer, previous, next);
            return;
        }
        float y = 210;
        if (offer.action == ForgeService.Action.CRAFT && previous != null) {
            line(batch, font, change(name(previous.definition), name(next.definition)), 325, y, 268, 0.88f, MUTED, Align.center);
            y -= 21;
        }
        if (rankable(next.definition)) {
            line(batch, font, "Hạng", 325, y, 94, 0.95f, TEXT, Align.left);
            line(batch, menu.heading(), change(previous == null ? "" : "+" + previous.rank, "+" + next.rank),
                419, y + 4, 174, 1.26f, GOLD, Align.right);
            y -= 23;
        }
        if (offer.rankLimit >= 0) {
            line(batch, font, "Trần cường hóa +" + offer.rankLimit, 325, y, 268, 0.86f, MUTED, Align.left);
            y -= 21;
        }
        if (next.maxDurability > 0) {
            statRow(batch, font, "Độ bền", change(previous == null ? "" : durability(previous), durability(next)), y,
                previous != null && next.durability > previous.durability);
            y -= 23;
        }
        if (offer.action == ForgeService.Action.WARD || next.ward > 0 || previous != null && previous.ward > 0) {
            statRow(batch, font, "Ấn bảo hộ", change(previous == null ? "" : Integer.toString(previous.ward), Integer.toString(next.ward)),
                y, previous != null && next.ward > previous.ward);
            y -= 23;
        }
        if (next.rune != null) {
            statRow(batch, font, "Rune", name(catalog.require(next.rune)), y, false);
            y -= 23;
        }
        for (int i = 0; i < STATS.length && y >= 82; i++) {
            float before = previous == null ? 0 : previous.stats.getOrDefault(STATS[i], 0f);
            float after = next.stats.getOrDefault(STATS[i], 0f);
            if (before == 0 && after == 0) continue;
            String suffix = STATS[i].endsWith("Pct") ? "%" : "";
            String from = previous == null ? "" : number(before) + suffix;
            statRow(batch, font, STAT_NAMES[i], change(from, number(after) + suffix), y, previous != null && after > before);
            y -= 23;
        }
    }

    private void drawRune(SpriteBatch batch, BitmapFont font, Offer offer, ItemView previous, ItemView next) {
        if (previous != null) {
            line(batch, font, name(previous.definition), 324, 209, 270, 1.05f, TEXT, Align.center);
            line(batch, font, change(runeName(previous.rune), runeName(next.rune)), 324, 180, 270, 0.99f, GOLD, Align.center);
        }
        JsonValue effect = offer.runeEffect;
        if (effect == null) return;
        block(batch, font, effect.getString("descriptionVi"), 326, 146, 267, 42, 0.9f, TEXT, Align.left);
        line(batch, font, number(effect.getFloat("emberCost", 0)) + " Ember · Hồi " + number(effect.getFloat("cooldownSec")) + " giây",
            326, 95, 267, 0.9f, MUTED, Align.left);
    }

    private void drawCosts(SpriteBatch batch, BitmapFont font, CampaignPanels.Forge state, Offer offer, Vector2 pointer) {
        float y = 397;
        boolean hasMaterials = false;
        for (Map.Entry<String, Integer> material : offer.costs.entrySet()) {
            int need = material.getValue();
            if (need <= 0) continue;
            hasMaterials = true;
            String id = material.getKey();
            int have = state.items().getOrDefault(id, 0);
            icon(id).fit(batch, 636, y - 23, 24, 24, true);
            line(batch, font, name(catalog.require(id)), 667, y - 4, 175, 0.92f, TEXT, Align.left);
            line(batch, font, have + "/" + need + (have < need ? " · Thiếu" : ""), 841, y - 4, 82, 0.88f,
                have < need ? RISK : GAIN, Align.right);
            rect(batch, RULE, 638, y - 26, 281, 0.6f);
            y -= 28;
        }
        if (!hasMaterials) {
            line(batch, font, "Không cần nguyên liệu", 639, y - 4, 280, 0.91f, MUTED, Align.left);
            y -= 28;
        }
        line(batch, font, "Chi phí", 639, y - 6, 120, 0.96f, TEXT, Align.left);
        line(batch, font, offer.coin + " xu", 766, y - 6, 155, 1.0f, state.gold() >= offer.coin ? GOLD : RISK, Align.right);
        y -= 31;
        if (offer.success < 10_000 || offer.pityThreshold > 0) y = drawOdds(batch, font, offer, y);
        else if (offer.action == ForgeService.Action.CRAFT && offer.valid()) {
            line(batch, font, "Thành công 100%", 640, y, 281, 0.9f, GAIN, Align.left);
            y -= 21;
        }

        String requirements = offer.requiredChapter > 0 ? "Chương " + offer.requiredChapter : "";
        if (offer.requiredSeal != null) {
            if (!requirements.isEmpty()) requirements += " · ";
            requirements += name(catalog.require(offer.requiredSeal));
        }
        int requiredLevel = offer.output.getInt("requiredLevel", 0);
        if (requiredLevel > 0) requirements += (requirements.isEmpty() ? "" : " · ") + "Cấp " + requiredLevel;
        if (!requirements.isEmpty()) {
            float height = Math.min(32, Math.max(15, y - 135));
            block(batch, font, requirements, 639, y, 282, height, 0.82f, MUTED, Align.left);
            y -= height + 3;
        }
        if (!offer.valid()) {
            float top = Math.min(y, 160);
            block(batch, font, offer.error, 640, top, 280, Math.max(18, top - 113), 0.91f, RISK, Align.left);
        } else if (offer.action == ForgeService.Action.WARD) {
            block(batch, font, "Tiêu hao ấn khi độ bền chạm 0.", 640, Math.min(y, 153), 280, 28, 0.89f, MUTED, Align.left);
        }
        menu.button(batch, font, action, actionLabel(offer), offer.valid(), offer.valid(), !confirming && overAction(pointer), false);
    }

    private float drawOdds(SpriteBatch batch, BitmapFont font, Offer offer, float y) {
        int failure = 10_000 - offer.success - offer.destruction;
        float x = 640, width = 282;
        rect(batch, BAR_BG, x, y - 8, width, 8);
        float successWidth = width * offer.success / 10_000f;
        float failureWidth = width * failure / 10_000f;
        rect(batch, GAIN, x, y - 8, successWidth, 8);
        rect(batch, RISK, x + successWidth, y - 8, failureWidth, 8);
        if (offer.destruction > 0) rect(batch, DESTROY, x + successWidth + failureWidth, y - 8,
            width * offer.destruction / 10_000f, 8);
        oddsRow(batch, font, "Thành công", offer.success, y - 15, GAIN);
        if (failure > 0) oddsRow(batch, font, "Thất bại", failure, y - 32, RISK);
        if (offer.destruction > 0) oddsRow(batch, font, "Phá hủy", offer.destruction, y - (failure > 0 ? 49 : 32), DESTROY);
        y -= 34 + (failure > 0 ? 17 : 0) + (offer.destruction > 0 ? 17 : 0);
        if (offer.pityThreshold > 0) {
            line(batch, font, "Bảo đảm sau " + offer.pityThreshold + " lần hụt · " + offer.pityFailures + " hiện tại",
                640, y, 281, 0.8f, MUTED, Align.left);
            y -= 18;
        }
        return y;
    }

    private void oddsRow(SpriteBatch batch, BitmapFont font, String label, int chance, float y, Color color) {
        rect(batch, color, 641, y - 11, 7, 7);
        line(batch, font, label, 655, y, 178, 0.85f, TEXT, Align.left);
        line(batch, font, percent(chance), 844, y, 77, 0.85f, color, Align.right);
    }

    private void drawConfirmation(SpriteBatch batch, BitmapFont font, Offer offer, Vector2 pointer) {
        rect(batch, SHADE, 0, 0, 960, 540);
        menu.panel(batch, 284, 127, 391, 258);
        line(batch, menu.heading(), actionLabel(offer), 304, 358, 351, 1.35f, GOLD, Align.center);
        line(batch, font, name(offer.output), 304, 316, 351, 1.0f, TEXT, Align.center);
        String payment = offer.coin > 0 ? "Chi phí " + offer.coin + " xu" : "Chi phí 0 xu";
        boolean materials = false;
        for (int count : offer.costs.values()) materials |= count > 0;
        if (materials) payment += " và nguyên liệu đã liệt kê.";
        line(batch, font, payment, 304, 286, 351, 0.92f, TEXT, Align.center);
        if (offer.destruction > 0 && offer.before != null) {
            block(batch, font, "Có " + percent(offer.destruction) + " nguy cơ mất " + name(offer.before.definition) + ".",
                309, 248, 342, 53, 0.96f, DESTROY, Align.center);
        }
        menu.button(batch, font, cancel, "Hủy", true, false, cancel.contains(pointer), false);
        boolean ready = confirmReleased && confirmDelay == 0;
        menu.button(batch, font, accept, "Xác nhận", ready, true, accept.contains(pointer), false);
    }

    private String actionLabel(Offer offer) {
        if (offer.label != null) return offer.label;
        if (offer.action == ForgeService.Action.REFINE && offer.before != null && offer.after.rank > offer.before.rank) {
            return TABS[mode] + " +" + offer.after.rank;
        }
        return TABS[mode];
    }

    private static boolean rankable(JsonValue item) {
        String kind = item.getString("kind");
        return "weapon".equals(kind) || "equipment".equals(kind);
    }

    private static String name(JsonValue item) { return item.getString("nameVi"); }
    private String runeName(String id) { return id == null ? "Ô trống" : name(catalog.require(id)); }
    private String rarity(JsonValue item) { return name(rarities.require(item.getString("rarity"))); }
    private Color rarityColor(JsonValue item) { return rarityColors.get(item.getString("rarity")); }
    private static String durability(ItemView item) { return item.durability + "/" + item.maxDurability; }
    private static String change(String before, String after) {
        return before.isEmpty() || before.equals(after) ? after : before + "  >  " + after;
    }

    private R5Assets.Frame icon(String id) {
        R5Assets.Frame image = iconCache.get(id);
        if (image == null) {
            JsonValue binding = icons.require(id);
            image = assets.cell(binding.getString("assetId"), binding.getString("cell"));
            iconCache.put(id, image);
        }
        return image;
    }

    private void title(SpriteBatch batch, String value, float x, float y, float width) {
        line(batch, menu.heading(), value, x, y, width, 1.22f, GOLD, Align.left);
        rect(batch, RULE, x, y - 25, width, 1);
    }

    private void statRow(SpriteBatch batch, BitmapFont font, String label, String value, float y, boolean gain) {
        line(batch, font, label, 326, y, 115, 0.9f, TEXT, Align.left);
        line(batch, font, value, 440, y, 152, 0.92f, gain ? GAIN : TEXT, Align.right);
        rect(batch, RULE, 325, y - 19, 267, 0.55f);
    }

    private void rect(SpriteBatch batch, Color color, float x, float y, float width, float height) {
        batch.setColor(color);
        batch.draw(pixel, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    private void line(SpriteBatch batch, BitmapFont font, String value, float x, float y, float width,
                      float scale, Color color, int alignment) {
        if (value.isEmpty()) return;
        UiFonts.size(font, scale);
        font.setColor(color);
        UiFonts.fit(font, text, value, width);
        if (alignment == Align.right) x += width - text.width;
        if (alignment == Align.center) x += (width - text.width) / 2;
        font.draw(batch, text, x, y);
    }

    private void block(SpriteBatch batch, BitmapFont font, String value, float x, float y, float width, float height,
                       float scale, Color color, int alignment) {
        UiFonts.size(font, scale);
        UiFonts.fitBlock(font, text, value, color, width, height, alignment);
        font.draw(batch, text, x, y);
    }

    private static String number(float value) {
        int hundredths = Math.round(value * 100);
        return (hundredths < 0 ? "-" : "") + decimal(Math.abs(hundredths));
    }

    private static String percent(int basisPoints) { return decimal(basisPoints) + "%"; }

    private static String decimal(int hundredths) {
        int rest = hundredths % 100;
        return hundredths / 100 + (rest == 0 ? "" : "," + (rest < 10 ? "0" : "") + rest);
    }
}
