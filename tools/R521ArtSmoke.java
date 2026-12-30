import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R521Assets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class R521ArtSmoke {
    public static void main(String[] args) throws Exception {
        FileHandle root = new FileHandle("frontend/assets/r521");
        JsonReader reader = new JsonReader();
        JsonValue manifest = reader.parse(root.child("art.json"));
        JsonValue assets = manifest.require("assets");
        JsonValue presentation = reader.parse(root.child("presentation.json"));
        int frames = 0;
        for (JsonValue asset : assets) {
            if (!asset.has("frames")) continue;
            frames += asset.require("frames").size;
            for (JsonValue clip : asset.require("clips")) {
                for (JsonValue index : clip.require("frameIndices")) require(asset.require("frames").get(index.asInt()) != null);
            }
        }
        for (JsonValue family : presentation.require("heroBindings")) {
            for (JsonValue pose : family) checkBinding(assets, pose);
        }
        for (JsonValue event : presentation.require("events")) {
            for (JsonValue variant : event) {
                for (JsonValue effect : variant) {
                    checkBinding(assets, effect);
                    require(effect.getFloat("durationMs") > 0 && effect.getFloat("height") > 0);
                    require(effect.require("offset").size == 2);
                    require("front".equals(effect.getString("layer")) || "back".equals(effect.getString("layer")));
                }
            }
        }
        Path directory = Paths.get("build", "r521-checkpoint");
        Files.createDirectories(directory);
        FileHandle fixture = new FileHandle(Files.createTempDirectory(directory, "frame-metadata-").toFile());
        try {
            fixture.child("presentation.json").writeString("{schemaVersion:1,heroBindings:{},events:{}}", false, "UTF-8");
            fixture.child("art.json").writeString("{assets:{demo:{facing:right,standingHeight:10,"
                + "clips:{attack:{frameIndices:[0,1],frameDurationsMs:[20,80],loop:true}},"
                + "frames:[[0,0,0,20,20,4,10],[0,0,0,20,20,6,12]],frameSockets:{1:{muzzle:[11,5]}}}}}", false, "UTF-8");
            R521Assets fixtureArt = new R521Assets(fixture);
            JsonValue clip = reader.parse(fixture.child("art.json")).require("assets").require("demo").require("clips").require("attack");
            require(R521Assets.frameIndex(clip, 0.019f, 0) == 0 && R521Assets.frameIndex(clip, 0.021f, 0) == 1);
            require(R521Assets.frameIndex(clip, 0.105f, 0) == 0 && R521Assets.frameIndex(clip, 2, 1) == 1);
            JsonValue binding = reader.parse("{asset:demo,clip:attack}");
            float[] point = new float[2];
            require(!fixtureArt.socketOffset(binding, "muzzle", 0, 1, 20, 1, point));
            require(fixtureArt.socketOffset(binding, "muzzle", 0.25f, 1, 20, 1, point) && point[0] == 10 && point[1] == 14);
            require(fixtureArt.socketOffset(binding, "muzzle", 0.25f, 1, 20, -1, point) && point[0] == -10 && point[1] == 14);
            fixtureArt.dispose();
        } finally {
            fixture.child("art.json").delete();
            fixture.child("presentation.json").delete();
            fixture.delete();
        }
        System.out.println("PASS atlas frames=" + frames + ", hero bindings, effects, weighted timing and mirrored sockets");
    }

    private static void checkBinding(JsonValue assets, JsonValue binding) {
        assets.require(binding.getString("asset")).require("clips").require(binding.getString("clip"));
    }

    private static void require(boolean value) { if (!value) throw new AssertionError(); }
}
