package gearsmith.game.scene;

import com.badlogic.gdx.utils.JsonValue;

final class BountyRun {
    final JsonValue definition, variant;
    final int experience;
    final float lootMultiplier;
    final double xpMultiplier;
    private JsonValue wave;
    int waveNumber = 1;

    BountyRun(JsonValue definition, JsonValue variant, JsonValue scaling, int level) {
        this.definition = definition;
        this.variant = variant;
        int overlevel = Math.max(0, level - definition.getInt("recommendedMaxLevel"));
        JsonValue band = scaling.require("bands").child;
        while (band.next != null && overlevel > band.getInt("maxOverlevel")) band = band.next;
        xpMultiplier = band.getDouble("xpMultiplier");
        experience = Math.max(1, (int) (variant.getInt("xpOnClear") * xpMultiplier));
        lootMultiplier = band.getFloat("materialAndCoinMultiplier");
        wave = variant.require("waves").child;
    }

    JsonValue enemies() { return wave.require("enemies"); }

    boolean nextWave() {
        wave = wave.next;
        waveNumber++;
        return wave != null;
    }

    String objective() {
        return "Đợt " + waveNumber + "/" + variant.require("waves").size + " · Dọn hết kẻ địch";
    }
}
