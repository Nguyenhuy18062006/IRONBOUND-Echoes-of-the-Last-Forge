package gearsmith.game.application;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.RuneCast;
import gearsmith.game.config.R5GameplayData;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.GearLedger;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.save.PlatformSave;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Tiến trình trang bị và giao dịch của phiên platformer, dùng danh mục R5. */
public final class PlatformRpg implements CampaignPanels.Inventory, CampaignPanels.Forge {
    private static final String SHARED_CONSUMABLE = "shared_consumable", HEALTH_CONSUMABLE = "health_consumable";
    private final JsonValue campaign, catalog, hero, stats;
    private final GearLedger gear;
    private final Map<String, Integer> items = new TreeMap<>();
    private final Map<String, Integer> inventory = Collections.unmodifiableMap(items);
    private final String nativeSchool, nativeStarter;
    private final float startingHp, startingDefense, startingStamina, startingEmber, startingSpeed;
    private PlatformSession session;
    private String school, pendingConsumable;
    private int gold, healUses;
    private float healTime, moveScale;
    private boolean visitedForge, visitedShop, saveDirty;

    public PlatformRpg(JsonValue campaign, JsonValue hero, String family) {
        this.campaign = campaign;
        catalog = campaign.require("items");
        this.hero = hero;
        stats = hero.require("stats");
        JsonValue weapon = hero.require("weapon");
        nativeSchool = weapon.getString("weaponSchool");
        nativeStarter = weapon.getString("id");
        school = "native".equals(family) ? nativeSchool : family;
        String starter = starterWeapon(school);
        gear = new GearLedger(campaign.require("startingEquipped"), starter);
        for (JsonValue item : campaign.require("startingItems")) items.put(item.name, item.asInt());
        items.put(starter, 1);
        gold = campaign.getInt("startingGold");
        startingHp = gear.statBonus("maxHp", campaign, items);
        startingDefense = gear.statBonus("defense", campaign, items);
        startingStamina = gear.statBonus("maxStamina", campaign, items);
        startingEmber = gear.statBonus("maxEmber", campaign, items);
        startingSpeed = gear.statBonus("moveSpeedPct", campaign, items);
    }

    void attach(PlatformSession session) { this.session = session; }

    void leaveRoom() {
        healUses = 0;
        healTime = 0;
        pendingConsumable = null;
    }

    public static void validateSave(JsonValue campaign, JsonValue hero, PlatformSave save) {
        if (save.economy == null) return;
        PlatformCampaign.committedEnding(campaign.require("ending"), save::hasStoryFlag);
        PlatformRpg rpg = new PlatformRpg(campaign, hero, save.family);
        rpg.load(save.economy);
        rpg.gear.validate(campaign, rpg.items, save.hero, rpg.nativeSchool,
            save::hasStoryFlag);
        if (!rpg.school.equals(rpg.equippedSchool()) || (rpg.items.containsKey(rpg.journalItem()) != save.journalCollected)) {
            throw new IllegalArgumentException("Trang bị hoặc nhật ký platformer không khớp bản lưu");
        }
    }

    void restore(PlatformSave save) {
        if (save.economy != null) load(save.economy);
        else if (save.journalCollected) grantJournal();
        applyEquipment();
    }

    public void restoreEconomy(PlatformSave save) {
        restore(save);
        session.encounter().restorePools(save.health, save.ammunition);
        session.dodge().restoreStamina(save.stamina, session.progression().current().staminaBonus);
        session.combat().skills().restore(save.skillPools);
        saveDirty = false;
    }

    private void load(PlatformSave.Economy saved) {
        gear.restore(saved.gear);
        items.clear();
        items.putAll(saved.items);
        gold = saved.gold;
        visitedForge = saved.visitedForge;
        visitedShop = saved.visitedShop;
        healUses = saved.healUses;
    }

    PlatformSave.Economy snapshot() {
        return new PlatformSave.Economy(gold, items, gear.encode(), visitedForge, visitedShop, healUses);
    }

    private String starterWeapon(String school) {
        if ("bow".equals(school)) return "ash_bow";
        if ("magic".equals(school)) return "rune_staff";
        return nativeStarter;
    }

    private String equippedSchool() {
        String id = gear.equipped("weapon");
        if (id == null || gear.item(catalog.require(id)).durability == 0) return nativeSchool;
        return catalog.require(id).getString("weaponSchool");
    }

    public String school() { return school; }
    public String family() { return nativeSchool.equals(school) ? "native" : school; }

    void applyEquipment() {
        DungeonEncounter encounter = session.encounter();
        String nextSchool = equippedSchool();
        if (!nextSchool.equals(school)) {
            school = nextSchool;
            session.combat().clearInput();
            if (nativeSchool.equals(school)) encounter.nativeWeapon();
            else R5GameplayData.configureSharedWeapon(encounter,
                campaign.require("sharedProfiles").require("shared." + school), stats);
        }
        boolean emergency = gear.equipped("weapon") == null || gear.item(catalog.require(gear.equipped("weapon"))).durability <= 0;
        LevelProgression.Level level = session.progression().current();
        // Giữ thông số chiến đấu đã nghiệm thu của từng họ ở trang bị khởi đầu.
        float starterAttack = catalog.require(starterWeapon(school)).require("stats").getFloat("attack");
        encounter.applyGear(Math.round(stat("maxHp", startingHp)),
            Math.max(1, Math.round(stat("attack", starterAttack))), Math.round(stat("defense", startingDefense)),
            level.hpBonus, level.attackBonus, level.defenseBonus, emergency);
        session.dodge().applyGearCap(stat("maxStamina", startingStamina), level.staminaBonus);
        moveScale = 1 + stat("moveSpeedPct", startingSpeed) / 100;
        session.combat().skills().capacity(emberCapacity(), false);
        session.combat().thermalResistance(Math.round(stats.getFloat("thermalResistPct") + gear.statBonus("thermalResistPct", campaign, items)));
    }

    private float stat(String name, float initialBonus) {
        return stats.getFloat(name) + gear.statBonus(name, campaign, items) - initialBonus;
    }

    float moveScale() { return moveScale; }
    float emberCapacity() { return stat("maxEmber", startingEmber) + session.progression().current().emberBonus; }

    private boolean camp() { return "camp".equals(session.currentScene()) && alive(); }
    private boolean alive() { return session.encounter().health() > 0; }
    private boolean inEncounter() { return !session.safeArea() && !session.encounter().cleared(); }

    @Override public int gold() { return gold; }
    @Override public String heroId() { return hero.getString("id"); }
    @Override public Map<String, Integer> items() { return inventory; }
    @Override public Map<String, Integer> storage() { return gear.storage(); }
    @Override public int ownedCount(String id) { return items.getOrDefault(id, 0) + gear.stored(id); }
    @Override public String equipped(String slot) { return gear.equipped(slot); }
    @Override public GearLedger.Item condition(JsonValue item) { return gear.item(item); }

    @Override public String emberEffectDescription(String itemId, String effectId) {
        JsonValue effect = campaign.require("itemEffects").require(effectId);
        if (!"restore_ember".equals(effect.getString("action")) || !effect.has("revealCondition")) return "";
        return gear.effectRevealed(itemId, effect, session::hasFlag) ? effect.getString("descriptionVi") : "Hiệu ứng ẩn: ???";
    }

    public String activeRune() {
        String weapon = equipped("weapon");
        return weapon == null ? null : gear.rune(weapon);
    }

    private JsonValue runeEffect(JsonValue definition) {
        return campaign.require("itemEffects").require(definition.require("effectIds").getString(0));
    }

    public float activeRuneCooldown() {
        String rune = activeRune();
        return rune == null ? 0 : gear.runeCooldown(runeEffect(catalog.require(rune)).name);
    }

    public boolean runeReady() {
        String rune = activeRune();
        if (rune == null || !items.containsKey(rune) || !session.hasFlag(campaign.require("runes").getString("unlockedByFlag"))) return false;
        JsonValue definition = catalog.require(rune), effect = runeEffect(definition);
        return condition(definition).durability > 0 && condition(catalog.require(equipped("weapon"))).durability > 0
            && gear.runeCooldown(effect.name) == 0 && skills().ember() >= effect.getFloat("emberCost");
    }

    String castRune() {
        if (!runeReady()) return null;
        JsonValue definition = catalog.require(activeRune());
        RuneCast rune = new RuneCast(runeEffect(definition));
        if (!session.combat().castRune(rune, session.motion(), session.dodge())) return null;
        gear.triggerEmberEffects(campaign, items, "on_rune_cast", session::hasFlag, skills()::restoreEmber);
        condition(definition).durability--;
        if (wear("accessory", 5, false)) applyEquipment();
        float reduction = Math.max(0, Math.min(35, stat("cooldownReductionPct", 0)));
        gear.runeCooldown(rune.id, rune.cooldown * (1 - reduction / 100));
        saveDirty = true;
        return rune.id;
    }

    @Override public boolean canEquip(JsonValue item) {
        return alive() && !inEncounter() && item.has("equipSlot") && items.containsKey(item.name)
            && (GearLedger.maxDurability(item) <= 0 || condition(item).durability > 0)
            && GearLedger.permitsEquip(item, heroId(), nativeSchool, session::hasFlag);
    }

    @Override public boolean equip(JsonValue item) {
        if (!canEquip(item)) return false;
        String slot = item.getString("equipSlot");
        if (item.name.equals(equipped(slot))) gear.unequip(slot);
        else gear.equip(slot, item.name);
        applyEquipment();
        return true;
    }

    @Override public boolean canStore(JsonValue item) {
        return camp() && items.containsKey(item.name) && !item.getBoolean("questProtected")
            && !gear.isEquipped(item.name) && !gear.isSocketed(item.name);
    }

    @Override public boolean transferStorage(JsonValue item, boolean withdraw) {
        if (!camp()) return false;
        if (withdraw) {
            if (!gear.withdraw(item.name)) return false;
            items.put(item.name, items.getOrDefault(item.name, 0) + 1);
        } else {
            if (!canStore(item)) return false;
            consume(item.name);
            gear.store(item.name);
        }
        return true;
    }

    private int chapter() {
        if (session.hasFlag("smith_identity_revealed")) return 5;
        if (session.hasFlag("furnace_overseer_defeated_and_energy_key_collected")) return 4;
        if (session.hasFlag("grove_sentinel_defeated_and_coordinates_collected")) return 3;
        if (session.hasFlag("jailer_defeated_and_ember_collected")) return 2;
        return session.questStarted() ? 1 : 0;
    }

    @Override public boolean acceptsPurchase(JsonValue item) {
        String required = item.getString("requiredBossFlag", null);
        return item.has("baseBuyPrice") && item.getInt("availableChapter") <= chapter()
            && !item.getBoolean("questProtected") && item.getBoolean("sellable", true)
            && !"weapon".equals(item.getString("kind")) && (required == null || session.hasFlag(required));
    }

    @Override public boolean buy(JsonValue item) {
        if (!camp() || !acceptsPurchase(item)) return false;
        int price = item.getInt("baseBuyPrice");
        if (gold < price || !grant(item.name, 1)) return false;
        gold -= price;
        return true;
    }

    @Override public int salePrice(JsonValue item) {
        String kind = item.getString("kind");
        if (!item.has("baseBuyPrice") || !item.getBoolean("sellable", true) || item.getBoolean("questProtected")
            || "weapon".equals(kind) || "rune".equals(kind) || gear.isEquipped(item.name)) return 0;
        return Math.max(1, item.getInt("baseBuyPrice") * 2 / 5);
    }

    @Override public boolean sell(JsonValue item) {
        int price = salePrice(item);
        if (!camp() || price == 0 || price > Integer.MAX_VALUE - gold || !consume(item.name)) return false;
        gold += price;
        if (ownedCount(item.name) == 0) gear.remove(item.name);
        return true;
    }

    private ForgeService forge() { return new ForgeService(campaign, items, gear, session::hasFlag, heroId()); }

    @Override public List<ForgeService.Offer> forgeOffers(ForgeService.Action action) {
        return camp() ? forge().offers(action, gold, chapter()) : Collections.emptyList();
    }

    public Integer executeForge(ForgeService.Offer selection) {
        if (!camp()) return null;
        ForgeService service = forge();
        ForgeService.Offer current = service.recheck(selection, gold, chapter());
        if (current == null) return null;
        int result = service.execute(current);
        gold -= current.coin;
        applyEquipment();
        return result;
    }

    private boolean grant(String id, int amount) {
        int remaining = catalog.require(id).getInt("maxStack") - ownedCount(id);
        if (amount > remaining) return false;
        items.put(id, items.getOrDefault(id, 0) + amount);
        return true;
    }

    boolean grantStoryItem(String id, int amount) {
        if (!grant(id, amount)) return false;
        saveDirty = true;
        return true;
    }

    void grantChapterItems(JsonValue grants) {
        grantItems(grants, 1);
    }

    void grantCoins(int amount) { gold += Math.min(Integer.MAX_VALUE - gold, amount); }

    private void grantItems(JsonValue grants, float multiplier) {
        for (JsonValue grant : grants) {
            int amount = (int) (grant.asInt() * multiplier);
            if (amount == 0) continue;
            if ("coin".equals(grant.name)) grantCoins(amount);
            else {
                int space = catalog.require(grant.name).getInt("maxStack") - ownedCount(grant.name);
                if (space > 0) grant(grant.name, Math.min(space, amount));
            }
        }
        saveDirty = true;
    }

    String grantBountyItems(BountyRun bounty) {
        int previousGold = gold;
        grantItems(bounty.definition.require("completionGrant"), bounty.lootMultiplier);
        JsonValue bonus = bounty.rollGear(campaign, gear, chapter(), heroId(), this::ownedCount, session::hasFlag);
        String coins = (gold - previousGold) + " xu";
        if (bonus == null || !grant(bonus.name, 1)) return coins;
        gear.item(bonus);
        return coins + " · " + bonus.getString("nameVi");
    }

    void storyChanged() { saveDirty = true; }

    private boolean consume(String id) {
        int count = items.getOrDefault(id, 0);
        if (count == 0) return false;
        if (count == 1) items.remove(id);
        else items.put(id, count - 1);
        return true;
    }

    private JsonValue journalReward() { return campaign.require("interactions").require("collect_journal"); }
    private String journalItem() { return journalReward().getString("itemId"); }

    void grantJournal() {
        if (grant(journalItem(), journalReward().getInt("quantity"))) saveDirty = true;
    }

    public boolean visitService(String interaction) {
        boolean firstVisit;
        if ("open_forge".equals(interaction)) {
            firstVisit = !visitedForge;
            visitedForge = true;
        } else if ("open_shop".equals(interaction) || "talk_merchant".equals(interaction)) {
            firstVisit = !visitedShop;
            visitedShop = true;
        } else return false;
        saveDirty |= firstVisit;
        return true;
    }

    boolean visitedService(String interaction) {
        return ("open_forge".equals(interaction) && visitedForge) || ("open_shop".equals(interaction) && visitedShop);
    }

    private boolean canStartConsumable(String item) {
        return alive() && pendingConsumable == null && gear.itemCooldown(SHARED_CONSUMABLE) == 0
            && gear.itemCooldown(item) == 0 && items.containsKey(item);
    }

    @Override public boolean canUseConsumable(String item) {
        if (!canStartConsumable(item)) return false;
        if ("energy_potion".equals(item)) return skills().ember() < skills().maximum();
        return ("health_potion".equals(item) || "repair_kit".equals(item))
            && session.encounter().health() < session.encounter().maxHealth()
            && gear.itemCooldown(HEALTH_CONSUMABLE) == 0 && (!inEncounter() || healUses < 3);
    }

    @Override public boolean requestConsumable(String item) {
        if (!canUseConsumable(item) || session.encounter().actionLocked() || session.dodge().active()
            || skills().casting() != null || session.motion().climbing()) return false;
        pendingConsumable = item;
        if (inEncounter()) healTime = 0.65f;
        else commitConsumable(false);
        return true;
    }

    @Override public boolean canFieldRepair(JsonValue item) {
        return canStartConsumable("repair_kit") && !inEncounter() && items.containsKey(item.name)
            && GearLedger.maxDurability(item) > 0 && condition(item).durability < GearLedger.maxDurability(item);
    }

    @Override public boolean fieldRepair(JsonValue item) {
        if (!canFieldRepair(item)) return false;
        consume("repair_kit");
        GearLedger.Item state = condition(item);
        state.durability = Math.min(GearLedger.maxDurability(item), state.durability + 20);
        startCooldown("repair_kit");
        applyEquipment();
        return true;
    }

    private JsonValue consumableEffect(String item) {
        return campaign.require("itemEffects").require(catalog.require(item).require("effectIds").getString(0));
    }

    private void startCooldown(String item) {
        gear.itemCooldown(SHARED_CONSUMABLE, 2);
        gear.itemCooldown(item, consumableEffect(item).getFloat("cooldownSec"));
    }

    private ClassActions skills() { return session.combat().skills(); }
    boolean healing() { return pendingConsumable != null; }

    private void commitConsumable(boolean combat) {
        String item = pendingConsumable;
        pendingConsumable = null;
        JsonValue effect = consumableEffect(item);
        JsonValue params = effect.require("params");
        if ("energy_potion".equals(item)) {
            if (skills().ember() >= skills().maximum()) return;
            skills().restoreEmber(params.getFloat("amount"));
        } else {
            if (!session.encounter().heal(params.getInt("hp"))) return;
            gear.itemCooldown(HEALTH_CONSUMABLE, 6);
            if (combat) healUses++;
        }
        consume(item);
        startCooldown(item);
        saveDirty = true;
    }

    void tick(float dt, int previousHealth) {
        gear.advance(dt);
        DungeonEncounter encounter = session.encounter();
        boolean hit = encounter.health() < previousHealth;
        if (healing()) {
            if (hit || !alive()) pendingConsumable = null;
            else if ((healTime -= dt) <= 0) commitConsumable(inEncounter());
        }
        if (session.safeArea() || previousHealth == 0) return;
        if (encounter.parryHit()) {
            saveDirty |= gear.triggerEmberEffects(campaign, items, "on_successful_parry", session::hasFlag, skills()::restoreEmber);
        }
        boolean worn = false;
        ClassSkill committed = skills().committed();
        if (committed != null && committed.school != null) worn = wear("weapon", 1, false);
        if (encounter.attackCommitted()) worn |= wear("weapon", encounter.heavySwing() ? 1 : 3, false);
        if (hit) {
            for (String slot : new String[] {"head", "body", "hands", "feet"}) worn |= wear(slot, 4, true);
            worn |= wear("accessory", 10, true);
        }
        if (encounter.blockCommitted()) worn |= wear("offhand", 3, true);
        if (worn) {
            applyEquipment();
            saveDirty |= session.inBounty();
        }
        if (!alive()) {
            int penalty = campaign.require("death").require("penalty").getInt("coinLossPercent");
            gold -= (int) ((long) gold * penalty / 100);
            saveDirty = true;
        }
    }

    private boolean wear(String slot, int interval, boolean hit) {
        return gear.wear(slot, interval, hit, catalog, items);
    }

    public boolean takeSaveDirty() {
        boolean dirty = saveDirty;
        saveDirty = false;
        return dirty;
    }
}
