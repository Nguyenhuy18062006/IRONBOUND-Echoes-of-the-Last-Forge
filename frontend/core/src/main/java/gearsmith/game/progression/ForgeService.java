package gearsmith.game.progression;

import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public final class ForgeService {
    public enum Action { CRAFT, REFINE, REPAIR, WARD, SOCKET }

    private final JsonValue rules, catalog;
    private final JsonValue ranks;
    private final Map<String, Integer> stock;
    private final GearLedger gear;
    private final Predicate<String> hasFlag;
    private final String hero;

    public ForgeService(JsonValue rules, Map<String, Integer> stock, GearLedger gear, Predicate<String> hasFlag, String hero) {
        this.rules = rules;
        catalog = rules.require("items");
        ranks = rules.require("forgeRisk").require("refinement").require("statsPerCompletedRank");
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
                String flag = runeRules.getString("unlockedByFlag");
                offer.requiredSeal = sealFor(flag);
                if (!bossOpen(flag)) offer.error = "Cần ấn rèn Cai ngục.";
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
        offer.requiredChapter = recipe.getInt("requiredChapter");
        String bossFlag = recipe.getString("requiredBossFlag", null);
        offer.requiredSeal = sealFor(bossFlag);
        offer.quantity = output.getInt("quantity");
        for (JsonValue ingredient : recipe.require("ingredients")) {
            offer.costs.put(ingredient.getString("itemId"), ingredient.getInt("quantity"));
        }
        String required = recipe.getString("requiresHeroId", null);
        if (required != null && !required.equals(hero)) offer.error = "Dành cho lớp nhân vật khác.";
        else if (chapter < offer.requiredChapter || !bossOpen(bossFlag)) {
            offer.error = "Chưa mở ấn rèn hoặc chương yêu cầu.";
        } else if (owned(item.name) + gear.stored(item.name) + offer.quantity > item.getInt("maxStack")) offer.error = "Đã đạt giới hạn sở hữu.";
        else if (predecessor != null && (owned(predecessor) <= 0 || gear.copyCondition(catalog.require(predecessor)).durability <= 0)) {
            offer.error = "Cần vũ khí tiền thân còn độ bền.";
        }
        String riskId = recipe.getString("forgeRiskTableId", "guaranteed_crafting");
        for (JsonValue table : rules.require("forgeRisk").require("evolutionRiskTables")) {
            if (riskId.equals(table.getString("id"))) offer.risk = table;
        }
        return costChecks(offer, wallet);
    }

    private Offer gearOffer(Action action, JsonValue definition, int wallet) {
        GearLedger.Item state = gear.copyCondition(definition);
        int maximum = GearLedger.maxDurability(definition);
        String rarity = definition.getString("rarity");
        Offer offer;
        if (action == Action.REFINE) {
            JsonValue rule = refineRule(state.rank + 1);
            offer = new Offer(action, definition, definition.name, "refine/" + definition.name + "/" + (state.rank + 1),
                rule == null ? 0 : rule.getInt("coinCost"));
            offer.rankLimit = rankCap(definition);
            String kind = definition.getString("kind");
            if (!"weapon".equals(kind) && !"equipment".equals(kind)) {
                offer.error = "Chỉ cường hóa vũ khí và trang bị.";
            } else if (rule == null || state.rank >= offer.rankLimit) {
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
            String flag = policy.getString("requiredBossFlag");
            offer.requiredSeal = sealFor(flag);
            if (!bossOpen(flag)) offer.error = "Chưa mở công thức Ấn Bảo Hộ.";
            else if (!definition.getBoolean("acceptsDurabilityWard", false)) offer.error = "Vật phẩm này không nhận ấn.";
            else if (state.durability <= 0) offer.error = "Cần sửa trang bị trước khi gắn ấn.";
            else if (state.ward != 0) offer.error = "Trang bị đã có ấn bảo hộ.";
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
        String seal = sealFor(flag);
        return seal == null || owned(seal) > 0;
    }

    private String sealFor(String flag) {
        if (flag == null) return null;
        for (JsonValue stage : rules.require("forgeBoss").require("stages")) {
            if (flag.equals(stage.getString("requiredBossFlag", null))) return stage.getString("rewardSealId");
        }
        return null;
    }

    private Offer costChecks(Offer offer, int wallet) {
        project(offer);
        if (offer.risk != null) {
            offer.success = gear.success(offer.key, offer.risk);
            offer.destruction = offer.success == 10_000 ? 0 : offer.risk.getInt("destroyBasisPoints");
            offer.pityThreshold = offer.risk.getInt("pityAfterFailures");
            offer.pityFailures = gear.failures(offer.key);
        }
        if (offer.error != null) return offer;
        if (wallet < offer.coin) offer.error = "Không đủ xu.";
        for (Map.Entry<String, Integer> material : offer.costs.entrySet()) {
            if (owned(material.getKey()) < material.getValue()) offer.error = "Thiếu nguyên liệu.";
        }
        return offer;
    }

    private void project(Offer offer) {
        String previousId = offer.predecessor;
        JsonValue previous = previousId == null || owned(previousId) == 0 ? null : catalog.require(previousId);
        GearLedger.Item initial = previous == null ? null : gear.copyCondition(previous);
        String rune = previous == null ? null : gear.rune(previousId);
        boolean equipped = previous != null && gear.isEquipped(previousId);
        if (previous != null) offer.before = new ItemView(previous, initial, rune, equipped, ranks);
        JsonValue output = offer.action == Action.SOCKET && previous != null ? previous : offer.output;
        GearLedger.Item projected = gear.copyCondition(output);
        switch (offer.action) {
            case CRAFT:
                if (previous != null) inherit(projected, initial, previous, output);
                break;
            case REFINE:
                if (offer.error == null) projected.rank++;
                break;
            case REPAIR:
                projected.durability = GearLedger.maxDurability(output);
                break;
            case WARD:
                if (output.getBoolean("acceptsDurabilityWard", false) && projected.durability > 0) projected.ward = 1;
                break;
            case SOCKET:
                if (previous != null) rune = offer.output.name.equals(rune) ? null : offer.output.name;
                JsonValue effects = offer.output.get("effectIds");
                if (effects != null && effects.size > 0) offer.runeEffect = rules.require("itemEffects").require(effects.getString(0));
                break;
            default: throw new IllegalArgumentException("Thao tác rèn không hợp lệ");
        }
        offer.after = new ItemView(output, projected, rune, equipped, ranks);
    }

    private void inherit(GearLedger.Item forged, GearLedger.Item previous, JsonValue from, JsonValue to) {
        forged.durability = forged.durability * previous.durability / GearLedger.maxDurability(from);
        forged.rank = Math.min(previous.rank, rankCap(to));
        forged.ward = Math.max(forged.ward, previous.ward);
    }

    public Offer recheck(Offer chosen, int wallet, int chapter) {
        for (Offer current : offers(chosen.action, wallet, chapter)) {
            if (current.valid() && current.key.equals(chosen.key) && current.coin == chosen.coin
                && current.success == chosen.success && current.destruction == chosen.destruction
                && current.pityFailures == chosen.pityFailures && current.costs.equals(chosen.costs)
                && ItemView.sameState(current.before, chosen.before) && ItemView.sameState(current.after, chosen.after)) return current;
        }
        return null;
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
                    inherit(forged, predecessor, catalog.require(offer.predecessor), offer.output);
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
        public int rankLimit = -1, requiredChapter, pityFailures, pityThreshold;
        public String requiredSeal;
        public JsonValue runeEffect;
        public ItemView before, after;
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

    public static final class ItemView {
        public final JsonValue definition;
        public final int durability, maxDurability, rank, ward;
        public final String rune;
        public final boolean equipped;
        public final Map<String, Float> stats;

        private ItemView(JsonValue definition, GearLedger.Item item, String rune, boolean equipped, JsonValue ranks) {
            this.definition = definition;
            this.durability = item.durability;
            this.maxDurability = GearLedger.maxDurability(definition);
            this.rank = item.rank;
            this.ward = item.ward;
            this.rune = rune;
            this.equipped = equipped;
            Map<String, Float> values = new LinkedHashMap<>();
            for (JsonValue entry : definition.require("stats")) values.put(entry.name, GearLedger.adjustedStat(entry.name, definition, ranks, item));
            JsonValue perRank = ranks.get(definition.getString("kind"));
            if (perRank != null) for (JsonValue entry : perRank) {
                values.put(entry.name, GearLedger.adjustedStat(entry.name, definition, ranks, item));
            }
            stats = Collections.unmodifiableMap(values);
        }

        private static boolean sameState(ItemView left, ItemView right) {
            if (left == null || right == null) return left == right;
            return left.definition.name.equals(right.definition.name) && left.durability == right.durability
                && left.rank == right.rank && left.ward == right.ward && left.equipped == right.equipped
                && Objects.equals(left.rune, right.rune);
        }
    }
}
