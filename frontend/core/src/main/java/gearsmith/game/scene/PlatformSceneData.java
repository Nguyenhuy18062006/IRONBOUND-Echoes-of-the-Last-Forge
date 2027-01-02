package gearsmith.game.scene;

import com.badlogic.gdx.utils.JsonValue;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Bản đồ và cổng đã triển khai trong lát cắt platformer. */
public final class PlatformSceneData {
    private final JsonValue scenes;
    private final Map<String, JsonValue> canonicalRooms = new HashMap<>();

    PlatformSceneData(JsonValue layouts, JsonValue campaign) {
        scenes = layouts.require("scenes");
        for (JsonValue room : campaign.require("rooms")) {
            String id = room.getString("id");
            if (canonicalRooms.put(id, room) != null) throw new IllegalArgumentException("Trùng ID cảnh " + id);
        }
        if (scenes.size != canonicalRooms.size()) throw new IllegalArgumentException("Danh sách layout khác danh sách cảnh");
        for (JsonValue layout : scenes) {
            String id = layout.name;
            JsonValue room = canonicalRooms.get(id);
            if (room == null || !id.equals(layout.getString("sceneId"))) throw new IllegalArgumentException("Sai ID layout " + id);
            validateEntries(id, room, layout, "props", "id");
            validateEntries(id, room, layout, "enemySpawns", "asset");
            validateEntries(id, room, layout, "exits", "target");
            if (room.has("afterClear") || layout.has("afterClear")) validateEntries(id, room, layout, "afterClear", "id");
        }
    }

    private static void validateEntries(String id, JsonValue room, JsonValue layout, String group, String key) {
        JsonValue definitions = room.require(group), placements = layout.require(group);
        if (definitions.size != placements.size) throw new IllegalArgumentException("Thiếu vị trí " + id + "/" + group);
        boolean[] seen = new boolean[definitions.size];
        for (JsonValue placement : placements) {
            int index = placement.getInt("canonicalIndex");
            if (index < 0 || index >= seen.length || seen[index]) {
                throw new IllegalArgumentException("Sai chỉ số canonical " + id + "/" + group + "/" + index);
            }
            JsonValue definition = definitions.get(index);
            if (!definition.getString(key).equals(placement.getString(key)) || group.equals("exits")
                && !Objects.equals(definition.getString("requires", null), placement.getString("requires", null))) {
                throw new IllegalArgumentException("Layout khác manifest " + id + "/" + group + "/" + index);
            }
            seen[index] = true;
        }
    }

    JsonValue canonical(String id) { return canonicalRooms.get(id); }

    boolean playable(String id) { return scenes.require(id).getBoolean("previewPlayable", false); }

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
                if (gate.retry != null && scene.equals(gate.retry.scene) && spawnId.equals(gate.retry.spawnId)) return gate.retry;
            }
        }
        throw new IllegalArgumentException("Điểm đến platformer chưa khả dụng: " + scene + "/" + spawnId);
    }

    Arrival retryBefore(Arrival roomEntry) {
        for (JsonValue source : scenes) {
            if (!source.getBoolean("previewPlayable", false) || !roomEntry.spawnId.startsWith(source.name + ".exit.")) continue;
            for (Gate gate : gates(source.name)) {
                if (gate.arrival.scene.equals(roomEntry.scene) && gate.arrival.spawnId.equals(roomEntry.spawnId)) return gate.retry;
            }
        }
        return null;
    }

    Gate[] gates(String scene) {
        JsonValue exits = layout(scene).require("exits");
        JsonValue rules = canonical(scene).require("exits");
        Gate[] gates = new Gate[exits.size];
        int count = 0;
        for (JsonValue exit : exits) {
            String target = exit.getString("target");
            if (scenes.require(target).getBoolean("previewPlayable", false)) {
                JsonValue rule = rules.get(exit.getInt("canonicalIndex"));
                gates[count++] = new Gate(scene, exit, rule.getString("requires", null), scenes.require(target).getString("nameVi"));
            }
        }
        return Arrays.copyOf(gates, count);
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
        final Arrival retry;
        final String destinationName;
        final String requirement;
        private final float center, radius, floor;

        Gate(String source, JsonValue exit, String requirement, String destinationName) {
            arrival = new Arrival(exit.getString("target"), source + ".exit." + exit.getInt("canonicalIndex"),
                exit.require("targetArrival"));
            JsonValue retrySpawn = exit.get("retrySpawn");
            retry = retrySpawn == null ? null : new Arrival(source, source + ".retry." + exit.getInt("canonicalIndex"), retrySpawn);
            this.destinationName = destinationName;
            this.requirement = requirement;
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
