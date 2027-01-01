package gearsmith.game.scene;

import com.badlogic.gdx.utils.JsonValue;

/** Bản đồ và cổng đã triển khai trong lát cắt platformer. */
public final class PlatformSceneData {
    private final JsonValue scenes;

    PlatformSceneData(JsonValue layouts) {
        scenes = layouts.require("scenes");
    }

    JsonValue layout(String id) {
        JsonValue layout = scenes.require(id);
        if (!layout.getBoolean("previewPlayable", false)) {
            throw new IllegalArgumentException("Cảnh platformer chưa khả dụng: " + id);
        }
        return layout;
    }

    Arrival start(String scene) {
        return new Arrival(scene, "playerSpawn", layout(scene).require("playerSpawn"));
    }

    Arrival arrival(String scene, String spawnId) {
        if ("playerSpawn".equals(spawnId)) return start(scene);
        for (JsonValue source : scenes) {
            if (!source.getBoolean("previewPlayable", false)) continue;
            for (Gate gate : gates(source.name)) {
                Arrival arrival = gate.arrival;
                if (scene.equals(arrival.scene) && spawnId.equals(arrival.spawnId)) return arrival;
            }
        }
        throw new IllegalArgumentException("Điểm đến platformer chưa khả dụng: " + scene + "/" + spawnId);
    }

    Gate[] gates(String scene) {
        JsonValue exits = layout(scene).require("exits");
        Gate[] gates = new Gate[exits.size];
        int count = 0;
        for (JsonValue exit : exits) {
            String target = exit.getString("target");
            if (scenes.require(target).getBoolean("previewPlayable", false)) {
                gates[count++] = new Gate(scene, exit, scenes.require(target).getString("nameVi"));
            }
        }
        return java.util.Arrays.copyOf(gates, count);
    }

    public static final class Arrival {
        public final String scene;
        final String spawnId;
        final float x, y;

        Arrival(String scene, String spawnId, JsonValue spawn) {
            this.scene = scene;
            this.spawnId = spawnId;
            JsonValue foot = spawn.require("foot");
            x = foot.getFloat(0);
            y = foot.getFloat(1);
        }
    }

    static final class Gate {
        final Arrival arrival;
        final String destinationName;
        final String requirement;
        private final float center, radius, floor;

        Gate(String source, JsonValue exit, String destinationName) {
            arrival = new Arrival(exit.getString("target"), source + ".exit." + exit.getInt("canonicalIndex"),
                exit.require("targetArrival"));
            this.destinationName = destinationName;
            requirement = exit.getString("requires", null);
            JsonValue rect = exit.require("rect");
            center = rect.getFloat(0) + rect.getFloat(2) / 2;
            radius = rect.getFloat(2) / 2 + 22;
            floor = rect.getFloat(1) + rect.getFloat(3);
        }

        boolean inRange(float x, float y) {
            return Math.abs(x - center) <= radius && Math.abs(y - floor) <= 4;
        }
    }
}
