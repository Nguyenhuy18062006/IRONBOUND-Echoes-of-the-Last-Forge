package gearsmith.game.progression;

import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class ForgeService {
    public enum Action { CRAFT, REFINE, REPAIR, WARD, SOCKET }

    private final JsonValue rules, catalog;
    private final Map<String, Integer> stock;
    private final GearLedger gear;
    private final Predicate<String> hasFlag;
    private final String hero;

    public ForgeService(JsonValue rules, Map<String, Integer> stock, GearLedger gear, Predicate<String> hasFlag, String hero) {
        this.rules = rules;
        catalog = rules.require("items");
        this.stock = stock;
        this.gear = gear;
        this.hasFlag = hasFlag;
        this.hero = hero;
    }

    public List<Offer> offers(Action action, int gold, int chapter) {
        List<Offer> list = new ArrayList<>();
        if (action == Action.CRAFT) {
            for (JsonValue recipe : rules.require("recipes")) list.add(recipe(recipe, gold, chapter));
        } else if (action == Action.SOCKET) {
            for (JsonValue definition : catalog) {
                if (owned(definition.name) == 0 || !"rune".equals(definition.getString("kind"))) continue;
                String weapon = gear.equipped("weapon");
                boolean remove = weapon != null && definition.name.equals(gear.rune(weapon));
                JsonValue runeRules = rules.require("runes");
                Offer offer = new Offer(action, definition, weapon, "socket/" + definition.name,
                    runeRules.getInt(remove ? "removeAndSwapCost" : "socketCost"));
                if (!bossOpen(runeRules.getString("unlockedByFlag"))) offer.error = "Cần ấn rèn Cai ngục.";
                else if (weapon == null) offer.error = "Hãy trang bị vũ khí trước.";
                else if (remove) offer.label = "Tháo Rune";
                list.add(costChecks(offer, gold));
            }
        } else {
            for (JsonValue definition : catalog) {
                if (owned(definition.name) > 0 && GearLedger.maxDurability(definition) > 0) {
                    list.add(gearOffer(action, definition, gold));
                }
            }
        }
        return list;
    }

    private Offer recipe(JsonValue recipe, int wallet, int chapter) {
        JsonValue output = recipe.require("output");
        JsonValue item = catalog.require(output.getString("itemId"));
        String predecessor = recipe.getString("upgradeFrom", null);
        Offer offer = new Offer(Action.CRAFT, item, predecessor, recipe.getString("id"), recipe.getInt("coinCost"));
        offer.quantity = output.getInt("quantity");
        for (JsonValue ingredient : recipe.require("ingredients")) {
            offer.costs.put(ingredient.getString("itemId"), ingredient.getInt("quantity"));
        }
        String required = recipe.getString("requiresHeroId", null);
        if (required != null && !required.equals(hero)) offer.error = "Dành cho lớp nhân vật khác.";
        else if (chapter < recipe.getInt("requiredChapter") || !bossOpen(recipe.getString("requiredBossFlag", null))) {
            offer.error = "Chưa mở ấn rèn hoặc chương yêu cầu.";
        } else if (owned(item.name) + gear.stored(item.name) + offer.quantity > item.getInt("maxStack")) offer.error = "Đã đạt giới hạn sở hữu.";
        else if (predecessor != null && (owned(predecessor) <= 0 || gear.item(catalog.require(predecessor)).durability <= 0)) {
            offer.error = "Cần vũ khí tiền thân còn độ bền.";
        }
        String riskId = recipe.getString("forgeRiskTableId", "guaranteed_crafting");
        for (JsonValue table : rules.require("forgeRisk").require("evolutionRiskTables")) {
            if (riskId.equals(table.getString("id"))) offer.risk = table;
        }
        return costChecks(offer, wallet);
    }

    private Offer gearOffer(Action action, JsonValue definition, int wallet) {
        GearLedger.Item state = gear.item(definition);
        int maximum = GearLedger.maxDurability(definition);
        String rarity = definition.getString("rarity");
        Offer offer;
        if (action == Action.REFINE) {
            JsonValue rule = refineRule(state.rank + 1);
            offer = new Offer(action, definition, definition.name, "refine/" + definition.name + "/" + (state.rank + 1),
                rule == null ? 0 : rule.getInt("coinCost"));
            String kind = definition.getString("kind");
            if (rule == null || state.rank >= rankCap(definition) || (!"weapon".equals(kind) && !"equipment".equals(kind))) {
                offer.error = "Đã đạt trần cường hóa hiện tại.";
            } else if (state.durability <= 0) offer.error = "Cần sửa trang bị trước khi cường hóa.";
            if (rule != null) {
                for (JsonValue ingredient : rule.require("ingredients")) offer.costs.put(ingredient.name, ingredient.asInt());
                offer.risk = rule;
            }
        } else if (action == Action.REPAIR) {
            int missing = Math.max(0, maximum - state.durability);
            int tier = "legendary".equals(rarity) ? 175 : "epic".equals(rarity) ? 150 : "rare".equals(rarity) ? 135
                : "uncommon".equals(rarity) ? 120 : 100;
            offer = new Offer(action, definition, definition.name, "repair/" + definition.name, ((missing + 9) / 10 * tier + 99) / 100);
            if (missing == 0) offer.error = "Độ bền đã đầy.";
            offer.costs.put("scrap", (missing + 29) / 30);
        } else {
            JsonValue policy = rules.require("durability").require("protection");
            offer = new Offer(action, definition, definition.name, "ward/" + definition.name, 0);
            offer.costs.put(policy.getString("itemId"), 1);
            if (!bossOpen(policy.getString("requiredBossFlag"))) offer.error = "Chưa mở công thức Ấn Bảo Hộ.";
            else if (!definition.getBoolean("acceptsDurabilityWard", false) || state.durability <= 0 || state.ward != 0) {
                offer.error = "Vật phẩm không đủ điều kiện gắn ấn.";
            }
        }
        return costChecks(offer, wallet);
    }

    private int rankCap(JsonValue item) {
        JsonValue progress = rules.require("forgeBoss");
        int global = 1;
        for (JsonValue stage : progress.require("stages")) {
            if (!bossOpen(stage.getString("requiredBossFlag", null))) break;
            global = stage.getInt("globalMaxRefinementRank", global);
        }
        return Math.min(global, progress.require("rarityRankCap").getInt(item.getString("rarity"), 0));
    }

    private JsonValue refineRule(int target) {
        for (JsonValue level : rules.require("forgeRisk").require("refinement").require("levels")) {
            if (level.getInt("targetRank") == target) return level;
        }
        return null;
    }

    private boolean bossOpen(String flag) {
        if (flag == null) return true;
        if (!hasFlag.test(flag)) return false;
        for (JsonValue stage : rules.require("forgeBoss").require("stages")) {
            if (flag.equals(stage.getString("requiredBossFlag", null))) return owned(stage.getString("rewardSealId")) > 0;
        }
        return true;
    }

    private Offer costChecks(Offer offer, int wallet) {
        if (offer.risk != null) {
            offer.success = gear.success(offer.key, offer.risk);
            offer.destruction = offer.success == 10_000 ? 0 : offer.risk.getInt("destroyBasisPoints");
        }
        if (offer.error != null) return offer;
        if (wallet < offer.coin) offer.error = "Không đủ xu.";
        for (Map.Entry<String, Integer> material : offer.costs.entrySet()) {
            if (owned(material.getKey()) < material.getValue()) offer.error = "Thiếu nguyên liệu.";
        }
        return offer;
    }

    public int execute(Offer offer) {
        if (!offer.valid()) throw new IllegalArgumentException("Công thức chưa đủ điều kiện");
        int result = offer.risk == null ? 1 : gear.roll(offer.key, offer.risk);
        if (result != 1) {
            spendFailure(offer);
            if (result < 0 && offer.predecessor != null) remove(offer.predecessor);
            return result;
        }
        boolean equipped = offer.predecessor != null && gear.isEquipped(offer.predecessor);
        GearLedger.Item predecessor = offer.predecessor == null ? null : gear.item(catalog.require(offer.predecessor));
        String carriedRune = offer.predecessor == null ? null : gear.rune(offer.predecessor);
        for (Map.Entry<String, Integer> material : offer.costs.entrySet()) spend(material.getKey(), material.getValue());
        switch (offer.action) {
            case CRAFT:
                stock.put(offer.output.name, owned(offer.output.name) + offer.quantity);
                if (predecessor != null) {
                    GearLedger.Item forged = gear.item(offer.output);
                    int previousMaximum = GearLedger.maxDurability(catalog.require(offer.predecessor));
                    forged.durability = forged.durability * predecessor.durability / previousMaximum;
                    forged.rank = Math.min(predecessor.rank, rankCap(offer.output));
                    forged.ward = Math.max(forged.ward, predecessor.ward);
                    if (equipped) gear.equip(offer.output.getString("equipSlot"), offer.output.name);
                    if (carriedRune != null) gear.socket(offer.output.name, carriedRune);
                }
                break;
            case REFINE: predecessor.rank++; break;
            case REPAIR: predecessor.durability = GearLedger.maxDurability(offer.output); break;
            case WARD: predecessor.ward = 1; break;
            case SOCKET: gear.socket(offer.predecessor, offer.output.name); break;
            default: throw new IllegalArgumentException("Thao tác rèn không hợp lệ");
        }
        return result;
    }

    private void spendFailure(Offer offer) {
        String first = null;
        int spent = 0;
        for (Map.Entry<String, Integer> entry : offer.costs.entrySet()) {
            String id = entry.getKey();
            JsonValue item = catalog.require(id);
            String tier = item.getString("rarity");
            if (!"material".equals(item.getString("kind")) || item.getBoolean("questProtected")
                || "ember_shard".equals(id) || "relay_core".equals(id) || (!"common".equals(tier) && !"uncommon".equals(tier))) continue;
            if (first == null) first = id;
            int half = entry.getValue() / 2;
            spend(id, half);
            spent += half;
        }
        if (first != null && spent == 0) spend(first, 1);
    }

    private int owned(String id) { return stock.getOrDefault(id, 0); }

    private void spend(String id, int count) {
        if (count <= 0) return;
        int remaining = owned(id) - count;
        if (remaining == 0) remove(id);
        else stock.put(id, remaining);
    }

    private void remove(String id) {
        stock.remove(id);
        gear.remove(id);
    }

    public static final class Offer {
        public final Action action;
        public final JsonValue output;
        public final String predecessor, key;
        public final int coin;
        public final Map<String, Integer> costs = new LinkedHashMap<>();
        public String error, label;
        public int quantity, success = 10_000, destruction;
        private JsonValue risk;

        Offer(Action action, JsonValue output, String predecessor, String key, int coin) {
            this.action = action;
            this.output = output;
            this.predecessor = predecessor;
            this.key = key;
            this.coin = coin;
        }

        public boolean valid() { return error == null; }
    }
}
