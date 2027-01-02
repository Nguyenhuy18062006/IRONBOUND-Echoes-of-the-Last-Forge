import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.GearLedger;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class ForgeSmoke {
    public static void main(String[] args) {
        JsonValue campaign = new JsonReader().parse(new FileHandle("frontend/assets/data/campaign.json")).require("campaign");
        Map<String, Integer> wallet = new HashMap<>();
        wallet.put("forge_hammer", 1);
        wallet.put("scrap", 40);
        wallet.put("coal", 20);
        wallet.put("ember_shard", 10);
        wallet.put("jailer_forge_seal", 1);
        wallet.put("grove_forge_seal", 1);
        wallet.put("durability_ward", 1);
        GearLedger ledger = new GearLedger(campaign.require("startingEquipped"), "forge_hammer");
        ForgeService forge = new ForgeService(campaign, wallet, ledger, flag -> true, "hero.smith");
        String unopened = ledger.encode();
        Map<String, Integer> untouched = new HashMap<>(wallet);
        for (ForgeService.Action action : ForgeService.Action.values()) forge.offers(action, 500, 5);
        require(unopened.equals(ledger.encode()) && untouched.equals(wallet), "forge preview may not change gear, RNG or inventory");
        ForgeService.Offer upgrade = find(forge, ForgeService.Action.CRAFT, "ember_hammer");
        require(upgrade.success == 7500 && upgrade.destruction == 2, "canonical evolution thresholds");
        require(upgrade.requiredChapter > 0 && "jailer_forge_seal".equals(upgrade.requiredSeal), "preview includes story requirements");

        useSeed(ledger, 9500, 10000);
        require(forge.execute(upgrade) == 0 && wallet.get("forge_hammer") == 1 && wallet.get("ember_shard") == 10,
            "safe failure retains predecessor and protected material");
        require(wallet.get("scrap") == 37 && wallet.get("coal") == 19, "failure consumes half of eligible ingredients only");
        useSeed(ledger, 7500, 7502);
        require(forge.execute(find(forge, ForgeService.Action.CRAFT, "ember_hammer")) == -1 && !wallet.containsKey("forge_hammer"),
            "destruction removes the owned predecessor");
        wallet.put("forge_hammer", 1);
        require(find(forge, ForgeService.Action.CRAFT, "ember_hammer").success == 10000, "pity persists through destruction and recraft");
        require(forge.execute(find(forge, ForgeService.Action.CRAFT, "ember_hammer")) == 1 && wallet.get("ember_hammer") == 1,
            "pity guarantees the subsequent valid upgrade");
        JsonValue hammer = campaign.require("items").require("ember_hammer");
        GearLedger.Item condition = ledger.item(hammer);
        condition.durability -= 35;
        ForgeService.Offer repair = find(forge, ForgeService.Action.REPAIR, "ember_hammer");
        require(repair.valid() && repair.coin == 6 && repair.costs.get("scrap") == 2, "canonical rarity repair cost");
        require(repair.before.durability == condition.durability && repair.after.rank == condition.rank, "repair preview keeps rank");
        forge.execute(repair);
        require(condition.durability == GearLedger.maxDurability(hammer) && condition.durability == repair.after.durability,
            "repair restores only the previewed durability");
        ForgeService.Offer ward = find(forge, ForgeService.Action.WARD, "ember_hammer");
        require(ward.valid(), "rare weapon can hold one forge ward");
        forge.execute(ward);
        require(ward.before.ward == 0 && ward.after.ward == condition.ward && condition.ward == 1 && !wallet.containsKey("durability_ward")
            && !find(forge, ForgeService.Action.WARD, "ember_hammer").valid(), "ward cannot be duplicated or stacked");
        socket(wallet, ledger, forge, hammer);
        String encoded = ledger.encode();
        ledger.restore(encoded);
        require(ledger.item(hammer).ward == 1, "ward survives a save round trip");
        checkSaves(campaign);
        refinePreviews(campaign);
        System.out.println("PASS: forge odds, safe failure, destruction, pity, repair and protection");
    }

    private static void socket(Map<String, Integer> inventory, GearLedger ledger, ForgeService forge, JsonValue hammer) {
        ledger.equip("weapon", hammer.name);
        inventory.put("fire_rune", 1);
        ForgeService.Offer socket = find(forge, ForgeService.Action.SOCKET, "fire_rune");
        require(socket.valid() && socket.before.rune == null && "fire_rune".equals(socket.after.rune)
            && socket.runeEffect.getFloat("emberCost") == 20, "preview actual rune ability and equipped target");
        forge.execute(socket);
        require(forge.recheck(socket, 500, 5) == null, "confirmation may not silently change from socket to remove");
        ForgeService.Offer remove = find(forge, ForgeService.Action.SOCKET, "fire_rune");
        require(remove.before.rune.equals("fire_rune") && remove.after.rune == null, "removal preview shows empty slot");
        forge.execute(remove);
        require(ledger.rune(hammer.name) == null && inventory.get("fire_rune") == 1, "socket and remove retain the same Rune");
    }

    private static void refinePreviews(JsonValue campaign) {
        String[] classes = {"hero.smith", "hero.runebound", "hero.rogue", "hero.gadgeteer", "hero.smith", "hero.gadgeteer"};
        String[] weapons = {"forge_hammer", "clockwork_blade", "steam_pistols", "alchemist_flask", "ash_bow", "rune_staff"};
        for (int i = 0; i < weapons.length; i++) {
            String weapon = weapons[i];
            JsonValue definition = campaign.require("items").require(weapon);
            Map<String, Integer> items = new HashMap<>();
            items.put(weapon, 1);
            items.put("scrap", 15);
            items.put("coal", 7);
            GearLedger gear = new GearLedger(campaign.require("startingEquipped"), weapon);
            if (i % 2 == 1) gear.unequip("weapon");
            GearLedger.Item condition = gear.item(definition);
            condition.durability = 15;
            ForgeService service = new ForgeService(campaign, items, gear, flag -> false, classes[i]);
            ForgeService.Offer offer = find(service, ForgeService.Action.REFINE, weapon);
            require(offer.valid() && offer.before.equipped == (i % 2 == 0), "equipped and spare items are supported");
            require(offer.before.rank == 0 && offer.after.rank == 1 && offer.after.durability == condition.durability,
                "refinement preview changes rank without repair");
            require(service.recheck(offer, 0, 0) == null, "unaffordable result cannot be confirmed");
            int coal = items.remove("coal");
            require(service.recheck(offer, 500, 0) == null, "missing material cannot be confirmed");
            items.put("coal", coal);
            useSeed(gear, 0, 9000);
            require(service.execute(service.recheck(offer, 500, 0)) == 1, "deterministic refinement success");
            GearLedger.Item result = gear.item(definition);
            float attack = GearLedger.adjustedStat("attack", definition,
                campaign.require("forgeRisk").require("refinement").require("statsPerCompletedRank"), result);
            require(result.rank == offer.after.rank && result.durability == offer.after.durability
                && attack == offer.after.stats.get("attack"), "preview uses equipment formula and predicts result");
            require(!find(service, ForgeService.Action.REFINE, weapon).valid() && service.recheck(offer, 500, 0) == null,
                "rank cap and stale confirmation");
            result.durability = 0;
            ForgeService.Offer broken = find(service, ForgeService.Action.REPAIR, weapon);
            require(broken.valid() && broken.before.durability == 0 && broken.after.durability == broken.after.maxDurability,
                "retained broken item previews valid repair");
        }
        ForgeService empty = new ForgeService(campaign, new HashMap<>(),
            new GearLedger(campaign.require("startingEquipped"), "forge_hammer"), flag -> false, "hero.smith");
        require(empty.offers(ForgeService.Action.SOCKET, 0, 0).isEmpty()
            && empty.offers(ForgeService.Action.REPAIR, 0, 0).isEmpty(), "empty bag handling");
        require(!find(empty, ForgeService.Action.CRAFT, "pressure_pistols").valid()
            && empty.offers(ForgeService.Action.CRAFT, 0, 0).size() > 5, "locked crafts and paginated list");
        System.out.println("PASS: read-only previews, confirmation recheck, six weapon profiles, socket removal and rank cap");
    }

    private static void checkSaves(JsonValue campaign) {
        Map<String, Integer> inventory = new HashMap<>();
        for (JsonValue item : campaign.require("startingItems")) inventory.put(item.name, item.asInt());
        GearLedger ledger = new GearLedger(campaign.require("startingEquipped"), "forge_hammer");
        ledger.validate(campaign, inventory, "hero.smith", "hammer", flag -> false);
        GearLedger restored = new GearLedger(campaign.require("startingEquipped"), "forge_hammer");
        restored.restore(ledger.encode());
        restored.validate(campaign, inventory, "hero.smith", "hammer", flag -> false);

        inventory.put("steam_pistols", 1);
        ledger.equip("weapon", "steam_pistols");
        rejected(() -> ledger.validate(campaign, inventory, "hero.smith", "hammer", flag -> true), "foreign school");
        ledger.equip("weapon", "forge_hammer");
        inventory.put("ember_hammer", 1);
        ledger.equip("weapon", "ember_hammer");
        rejected(() -> ledger.validate(campaign, inventory, "hero.smith", "hammer", flag -> false), "locked boss gear");
        ledger.equip("weapon", "forge_hammer");
        inventory.put("fire_rune", 1);
        JsonValue data = new JsonReader().parse(ledger.encode());
        data.require("sockets").addChild("forge_hammer", new JsonValue("fire_rune"));
        data.require("sockets").addChild("ember_hammer", new JsonValue("fire_rune"));
        restored.restore(data.toJson(JsonWriter.OutputType.json));
        rejected(() -> restored.validate(campaign, inventory, "hero.smith", "hammer", flag -> true), "duplicate rune");
        ledger.item(campaign.require("items").require("forge_hammer")).rank = 999;
        rejected(() -> ledger.validate(campaign, inventory, "hero.smith", "hammer", flag -> true), "rank above cap");
        rejected(() -> restored.restore(ledger.encode().replace("\"storage\":{}", "\"storage\":[]")), "non-object storage");
        System.out.println("PASS: save equipment validation accepts older ledgers and rejects invalid school, gates, rune and rank");
    }

    private static void rejected(Runnable check, String description) {
        try {
            check.run();
        } catch (RuntimeException expected) {
            return;
        }
        throw new AssertionError("accepted " + description);
    }

    private static ForgeService.Offer find(ForgeService forge, ForgeService.Action mode, String id) {
        for (ForgeService.Offer offer : forge.offers(mode, 500, 5)) if (offer.output.name.equals(id)) return offer;
        throw new AssertionError("missing forge offer " + id);
    }

    private static void useSeed(GearLedger ledger, int from, int to) {
        long seed = 0;
        while (true) {
            int roll = new Random(seed).nextInt(10_000);
            if (roll >= from && roll < to) break;
            seed++;
        }
        JsonValue state = new JsonReader().parse(ledger.encode());
        state.require("seed").set(Long.toString(seed));
        ledger.restore(state.toJson(JsonWriter.OutputType.json));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
