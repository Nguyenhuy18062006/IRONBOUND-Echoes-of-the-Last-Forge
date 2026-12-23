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
        JsonValue campaign = new JsonReader().parse(new FileHandle("frontend/assets/r5/assets.json")).require("campaign");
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
        ForgeService.Offer upgrade = find(forge, ForgeService.Action.CRAFT, "ember_hammer");
        require(upgrade.success == 7500 && upgrade.destruction == 2, "canonical evolution thresholds");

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
        forge.execute(repair);
        require(condition.durability == GearLedger.maxDurability(hammer), "repair restores only durability");
        ForgeService.Offer ward = find(forge, ForgeService.Action.WARD, "ember_hammer");
        require(ward.valid(), "rare weapon can hold one forge ward");
        forge.execute(ward);
        require(condition.ward == 1 && !wallet.containsKey("durability_ward")
            && !find(forge, ForgeService.Action.WARD, "ember_hammer").valid(), "ward cannot be duplicated or stacked");
        String encoded = ledger.encode();
        ledger.restore(encoded);
        require(ledger.item(hammer).ward == 1, "ward survives a save round trip");
        checkSaves(campaign);
        System.out.println("PASS: forge odds, safe failure, destruction, pity, repair and protection");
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
