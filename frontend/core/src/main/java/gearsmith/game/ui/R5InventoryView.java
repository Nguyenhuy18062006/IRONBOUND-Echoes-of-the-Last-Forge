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
import gearsmith.game.progression.GearLedger;
import gearsmith.game.application.CampaignPanels;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class R5InventoryView {
    public enum Mode { BAG, SHOP, STORAGE }
    private static final String[] GROUPS = {"", "weapon", "equipment", "consumable", "material", "quest", "rune", "tool"};
    private static final String[] GROUP_LABELS = {"Tất cả", "Vũ khí", "Trang bị", "Tiêu hao", "Vật liệu", "Vật chứng", "Rune", "Công cụ"};
    private static final int COLUMNS = 5, ROWS = 5, PAGE = COLUMNS * ROWS;
    private static final Color TEXT = Color.valueOf("f9e9cd");
    private static final Color GOLD = Color.valueOf("f6c37d");
    private final R5Assets assets;
    private final R5MenuArt menu;
    private final R5Assets.Frame backdrop, slot, selectedSlot;
    private final JsonValue catalog, icons, rarity;
    private final List<JsonValue> visible = new ArrayList<>();
    private final Rectangle back = new Rectangle(39, 36, 145, 32);
    private final Rectangle action = new Rectangle(667, 64, 240, 36);
    private final Rectangle repair = new Rectangle(667, 103, 240, 27);
    private final Rectangle tab = new Rectangle(248, 414, 339, 28);
    private int choice, group;
    private Mode mode;
    private boolean alternate;

    public R5InventoryView(R5Assets assets, R5MenuArt menu) {
        this.assets = assets;
        this.menu = menu;
        JsonValue campaign = assets.manifest().require("campaign");
        catalog = campaign.require("items");
        icons = campaign.require("itemIcons");
        rarity = campaign.require("rarities");
        backdrop = assets.cell("ui.forge.background", "cell_0");
        slot = assets.cell("ui.slots", "normal");
        selectedSlot = assets.cell("ui.slots", "selected");
    }

    public void open(CampaignPanels.Inventory state, Mode mode) {
        this.mode = mode;
        alternate = false;
        group = choice = 0;
        refresh(state);
    }

    public void refresh(CampaignPanels.Inventory state) {
        String previous = selected() == null ? "" : selected().name;
        visible.clear();
        for (JsonValue item : catalog) {
            int count = displayedCount(state, item.name);
            boolean show = mode == Mode.SHOP && !alternate ? state.acceptsPurchase(item)
                : count > 0 && (mode != Mode.SHOP || state.salePrice(item) > 0);
            if (show && (mode != Mode.BAG || group == 0 || GROUPS[group].equals(item.getString("kind")))) visible.add(item);
        }
        visible.sort(Comparator.comparing(item -> item.getString("nameVi")));
        choice = Math.max(0, Math.min(choice, visible.size() - 1));
        for (int i = 0; i < visible.size(); i++) if (visible.get(i).name.equals(previous)) choice = i;
    }

    public void tab(CampaignPanels.Inventory state) {
        if (mode == Mode.BAG) group = (group + 1) % GROUPS.length;
        else alternate = !alternate;
        choice = 0;
        refresh(state);
    }

    public void move(int delta) {
        if (!visible.isEmpty()) choice = Math.max(0, Math.min(choice + delta, visible.size() - 1));
    }

    public boolean overBack(Vector2 point) { return back.contains(point); }

    public boolean overAction(Vector2 point) { return action.contains(point); }

    public boolean overTab(Vector2 point) { return tab.contains(point); }

    public boolean overRepair(Vector2 point) { return repair.contains(point); }

    public void select(Vector2 point) {
        for (int i = 0; i < PAGE; i++) {
            float x = 251 + (i % COLUMNS) * 64, y = 344 - (i / COLUMNS) * 53;
            if (point.x < x || point.x > x + 58 || point.y < y || point.y > y + 50) continue;
            int target = (choice / PAGE) * PAGE + i;
            if (target < visible.size()) choice = target;
            return;
        }
    }

    private JsonValue selected() { return visible.isEmpty() ? null : visible.get(choice); }

    public String selectedItem() { return selected() == null ? "" : selected().name; }

    public boolean repairSelected(CampaignPanels.Inventory state) {
        return mode == Mode.BAG && selected() != null && state.fieldRepair(selected());
    }

    private int displayedCount(CampaignPanels.Inventory state, String item) {
        return (mode == Mode.STORAGE && alternate ? state.storage() : state.items()).getOrDefault(item, 0);
    }

    public boolean activate(CampaignPanels.Inventory state) {
        JsonValue item = selected();
        if (item == null) return false;
        if (mode == Mode.SHOP) return alternate ? state.sell(item) : state.buy(item);
        if (mode == Mode.STORAGE) return state.transferStorage(item, alternate);
        if (item.has("equipSlot")) return state.equip(item);
        return state.requestConsumable(item.name);
    }

    public boolean staysOpenAfterAction() {
        return mode != Mode.BAG || (selected() != null && selected().has("equipSlot"));
    }

    public Mode mode() { return mode; }

    public void draw(SpriteBatch batch, BitmapFont font, CampaignPanels.Inventory state, Vector2 pointer, String notice) {
        backdrop.fit(batch, 0, 0, 960, 540, false);
        menu.panel(batch, 32, 83, 191, 390);
        menu.panel(batch, 234, 83, 373, 390);
        menu.panel(batch, 618, 45, 310, 428);
        String title = mode == Mode.STORAGE ? "Kho của Trại" : mode == Mode.SHOP ? "Thương nhân" : "Túi đồ";
        title(batch, menu.heading(), title, 245, 459);
        String tabLabel = mode == Mode.STORAGE ? (alternate ? "Tab · Trong kho" : "Tab · Trong túi")
            : mode == Mode.SHOP ? (alternate ? "Tab · Bán" : "Tab · Mua") : "Tab · " + GROUP_LABELS[group];
        menu.button(batch, font, tab, tabLabel, true, false, overTab(pointer), false);
        drawLoadout(batch, font, state);
        int first = (choice / PAGE) * PAGE;
        for (int i = 0; i < Math.min(PAGE, visible.size() - first); i++) {
            JsonValue item = visible.get(first + i);
            float x = 251 + (i % COLUMNS) * 64, y = 344 - (i / COLUMNS) * 53;
            R5Assets.Frame frame = first + i == choice ? selectedSlot : slot;
            frame.fit(batch, x, y, 58, 50, true);
            icon(item.name).fit(batch, x + 12, y + 10, 34, 29, true);
            int count = displayedCount(state, item.name);
            label(batch, font, Integer.toString(count), x + 39, y + 15, TEXT, 0.74f);
        }
        label(batch, font, state.gold() + " xu", 258, 110, GOLD, 1f);
        label(batch, font, (first / PAGE + 1) + "/" + Math.max(1, (visible.size() + PAGE - 1) / PAGE), 550, 110, TEXT, 0.87f);
        JsonValue active = selected();
        if (active != null) details(batch, font, state, active, pointer);
        else label(batch, font, "Không có vật phẩm.", 653, 438, TEXT, 0.96f);
        if (!notice.isEmpty()) label(batch, font, notice, 663, 137, GOLD, 0.86f);
        menu.button(batch, font, back, "Quay lại", true, false, overBack(pointer), false);
        menu.frame(batch);
    }

    private R5Assets.Frame icon(String id) {
        JsonValue icon = icons.require(id);
        return assets.cell(icon.getString("assetId"), icon.getString("cell"));
    }

    private void drawLoadout(SpriteBatch batch, BitmapFont font, CampaignPanels.Inventory state) {
        title(batch, menu.heading(), "Trang bị", 49, 452);
        assets.frame(assets.action(state.heroId() + "/native", "idle"), 0).fit(batch, 62, 202, 130, 213, true);
        int index = 0;
        for (String slotId : new String[] {"weapon", "head", "body", "hands", "feet", "offhand", "accessory", "tool"}) {
            String equipped = state.equipped(slotId);
            if (equipped == null) continue;
            float x = 43 + index % 4 * 42, y = 151 - index / 4 * 42;
            slot.fit(batch, x, y, 39, 39, true);
            icon(equipped).fit(batch, x + 7, y + 8, 25, 23, true);
            index++;
        }
    }

    private void details(SpriteBatch batch, BitmapFont font, CampaignPanels.Inventory state, JsonValue item, Vector2 pointer) {
        JsonValue tier = rarity.require(item.getString("rarity"));
        icon(item.name).fit(batch, 643, 379, 71, 68, true);
        BitmapFont heading = menu.heading();
        UiFonts.size(heading, 1.06f);
        heading.setColor(GOLD);
        heading.draw(batch, item.getString("nameVi"), 723, 432, 176, Align.left, true);
        label(batch, font, tier.getString("nameVi"), 723, 389, Color.valueOf(tier.getString("color").substring(1)), 0.90f);
        UiFonts.size(font, 0.93f);
        font.setColor(TEXT);
        font.draw(batch, item.getString("descriptionVi", ""), 645, 357, 260, Align.left, true);
        float line = 273;
        for (JsonValue stat : item.require("stats")) {
            label(batch, font, statLabel(stat.name) + "  +" + stat.asString(), 647, line, TEXT, 0.88f);
            line -= 19;
        }
        JsonValue hidden = item.get("hiddenEffectIds");
        if (hidden != null) for (JsonValue effect : hidden) {
            String description = state.emberEffectDescription(item.name, effect.asString());
            if (description.isEmpty()) continue;
            UiFonts.size(font, 0.84f);
            font.setColor(GOLD);
            font.draw(batch, description, 647, line, 252, Align.left, true);
            line -= 36;
        }
        int owned = displayedCount(state, item.name);
        label(batch, font, "Số lượng " + owned + "/" + item.getInt("maxStack"), 647, 165, TEXT, 0.9f);
        if (owned > 0 && GearLedger.maxDurability(item) > 0) {
            GearLedger.Item condition = state.condition(item);
            label(batch, font, "Độ bền " + condition.durability + "/" + GearLedger.maxDurability(item) + " · Hạng +" + condition.rank
                + " · Ấn " + condition.ward, 647, 147, TEXT, 0.88f);
        }
        if (mode == Mode.SHOP) {
            int price = alternate ? state.salePrice(item) : item.getInt("baseBuyPrice");
            boolean allowed = alternate ? owned > 0 && price > 0 : state.ownedCount(item.name) < item.getInt("maxStack") && state.gold() >= price;
            menu.button(batch, font, action, (alternate ? "Bán" : "Mua") + " · " + price + " xu", allowed, true, overAction(pointer), false);
        } else if (mode == Mode.STORAGE) {
            boolean allowed = alternate ? owned > 0 : state.canStore(item);
            menu.button(batch, font, action, alternate ? "Lấy một vật phẩm" : "Cất một vật phẩm", allowed, true, overAction(pointer), false);
        } else if ("health_potion".equals(item.name) || "repair_kit".equals(item.name) || "energy_potion".equals(item.name)) {
            menu.button(batch, font, action, "energy_potion".equals(item.name) ? "Hồi Ember" : "Hồi HP",
                state.canUseConsumable(item.name), true, overAction(pointer), false);
        } else if (item.has("equipSlot")) {
            String active = state.equipped(item.getString("equipSlot"));
            menu.button(batch, font, action, item.name.equals(active) ? "Tháo trang bị" : "Trang bị", state.canEquip(item),
                true, overAction(pointer), false);
        }
        if (mode == Mode.BAG && state.canFieldRepair(item)) {
            menu.button(batch, font, repair, "T - Dùng bộ sửa chữa (+20)", true, false, overRepair(pointer), false);
        }
    }

    private static String statLabel(String key) {
        switch (key) {
            case "attack": return "Tấn công";
            case "defense": return "Phòng thủ";
            case "maxHp": return "HP tối đa";
            case "maxStamina": return "Thể lực tối đa";
            case "maxEmber": return "Ember tối đa";
            case "critChancePct": return "Tỉ lệ chí mạng";
            case "thermalResistPct": return "Kháng nhiệt";
            default: return key;
        }
    }

    private static void title(SpriteBatch batch, BitmapFont font, String text, float x, float y) {
        label(batch, font, text, x, y, GOLD, 1.25f);
    }

    private static void label(SpriteBatch batch, BitmapFont font, String text, float x, float y, Color color, float scale) {
        UiFonts.size(font, scale);
        font.setColor(color);
        font.draw(batch, text, x, y);
    }
}
