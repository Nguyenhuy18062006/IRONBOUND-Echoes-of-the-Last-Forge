package gearsmith.game.application;

import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.progression.GearLedger;

import java.util.List;
import java.util.Map;

/** Dữ liệu và thao tác chiến dịch được các bảng UI sử dụng. */
public final class CampaignPanels {
    private CampaignPanels() {}

    public interface Supplies {
        Map<String, Integer> items();
        int gold();
        GearLedger.Item condition(JsonValue item);
    }

    public interface Inventory extends Supplies {
        String heroId();
        String equipped(String slot);
        String emberEffectDescription(String itemId, String effectId);
        Map<String, Integer> storage();
        int ownedCount(String item);
        boolean canEquip(JsonValue item);
        boolean equip(JsonValue item);
        boolean canStore(JsonValue item);
        boolean transferStorage(JsonValue item, boolean withdraw);
        boolean acceptsPurchase(JsonValue item);
        boolean buy(JsonValue item);
        int salePrice(JsonValue item);
        boolean sell(JsonValue item);
        boolean canUseConsumable(String item);
        boolean requestConsumable(String item);
        boolean canFieldRepair(JsonValue item);
        boolean fieldRepair(JsonValue item);
    }

    public interface Forge extends Supplies {
        List<ForgeService.Offer> forgeOffers(ForgeService.Action action);
    }

    public interface Journal {
        String currentScene();
        boolean visited(String scene);
        boolean isCheckpoint(String scene);
        boolean hasFlag(String flag);
        boolean objectiveComplete(JsonValue mission, JsonValue goal);

        default boolean missionComplete(JsonValue mission) {
            for (JsonValue goal : mission.require("requiredObjectives")) {
                if (!objectiveComplete(mission, goal)) return false;
            }
            return true;
        }
    }
}
