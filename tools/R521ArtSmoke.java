import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R521Assets;
import gearsmith.game.presentation.IdleBreathing;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.TreeSet;

public final class R521ArtSmoke {
    public static void main(String[] args) throws Exception {
        FileHandle root = new FileHandle("frontend/assets/data/presentation/base");
        JsonReader reader = new JsonReader();
        if (args.length > 0 && "--audit-projectile-sockets".equals(args[0])) {
            auditProjectileSockets(root, new FileHandle("frontend/assets/data/presentation/combat"), new FileHandle("frontend/assets/data/presentation/lighting"));
            return;
        }
        JsonValue manifest = reader.parse(root.child("art.json"));
        JsonValue assets = manifest.require("assets");
        FileHandle expansion = new FileHandle("frontend/assets/data/presentation/combat");
        JsonValue expansionAssets = reader.parse(expansion.child("art.json")).require("assets");
        R521Assets runtime = new R521Assets(root, expansion);
        for (String hero : new String[] {"smith", "runebound", "rogue", "gadgeteer"}) {
            for (String family : new String[] {"bow", "magic"}) {
                for (String action : new String[] {"combo_2","combo_3","guard_enter","guard_hold","parry","counter"}) {
                    JsonValue binding = runtime.heroBinding(hero, family, action);
                    int index = runtime.bindingFrame(binding, 0.24f, 0.4f);
                    require(index >= 0);
                    if ("guard_hold".equals(action)) require(index == runtime.bindingFrame(binding, 0, 0.4f));
                }
                for (String skill : new String[] {"class.warrior.guardian", "class.gadget.mine", "class.gadget.mist"}) {
                    if (hero.equals(skill.contains("warrior") ? "runebound" : "gadgeteer"))
                        require(runtime.heroBinding(hero, family, skill).getString("asset").startsWith("r522."));
                }
            }
        }
        checkAirRangedSockets(runtime, assets);
        checkGroundReleasePoses(runtime, assets);
        for (JsonValue attack : reader.parse(expansion.child("attacks.json"))) {
            int candidate = attack.getInt("activeFrameCandidate");
            JsonValue clip = assets.require(attack.getString("asset")).require("clips").require(attack.getString("clip"));
            require(runtime.bindingFrame(attack, runtime.attackTime(attack, true, 0), 1) == clip.require("frameIndices").getInt(candidate));
        }
        runtime.dispose();
        checkR53(root, expansion, reader);
        checkR532(root, expansion, reader);
        checkIdleBreathing();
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
                    checkBinding(assets.has(effect.getString("asset")) ? assets : expansionAssets, effect);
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

    private static void checkGroundReleasePoses(R521Assets runtime, JsonValue assets) {
        float[] right = new float[2], left = new float[2];
        for (String hero : new String[] {"smith", "runebound", "rogue", "gadgeteer"}) {
            for (String family : new String[] {"bow", "magic"}) {
                int frame = "bow".equals(family) ? 10 : 26;
                for (String action : new String[] {"primary_attack", "secondary"}) {
                    JsonValue pose = runtime.heroBinding(hero, family, action);
                    require(runtime.hasContactMarker(pose));
                    float release = runtime.attackTime(pose, true, 0);
                    require(runtime.bindingFrame(pose, release, 1) == frame);
                    require(runtime.bindingFrame(pose, runtime.attackTime(pose, false, 0.99f), 1) != frame);
                    require(runtime.socketOffset(pose, "release", release, 1, 116, 1, right));
                    require(runtime.socketOffset(pose, "release", release, 1, 116, -1, left));
                    require(right[0] > 0 && right[1] > 0 && right[0] == -left[0] && right[1] == left[1]);
                    JsonValue asset = assets.require(pose.getString("asset"));
                    JsonValue rect = asset.require("frames").get(frame);
                    float scale = 116 / asset.getFloat("standingHeight");
                    float x = rect.getFloat(5) + right[0] / scale, y = rect.getFloat(6) - right[1] / scale;
                    require(x >= 0 && x < rect.getFloat(3) && y >= 0 && y < rect.getFloat(4));
                    frame += 4;
                }
            }
        }
        System.out.println("PASS 16 ground Bow/Magic release poses and mirrored VFX sockets");
    }

    private static void checkAirRangedSockets(R521Assets runtime, JsonValue assets) {
        float[] right = new float[2], left = new float[2];
        for (String hero : new String[] {"smith", "runebound", "rogue", "gadgeteer"}) {
            for (String family : new String[] {"magic", "bow"}) {
                JsonValue binding = runtime.heroBinding(hero, family, "air_attack");
                JsonValue asset = assets.require(binding.getString("asset"));
                for (int i = 0; i < 4; i++) {
                    if ("bow".equals(family) && i != 2) continue;
                    float time = (i + 0.5f) / 4;
                    int frame = runtime.bindingFrame(binding, time, 1);
                    require(frame == 16 + i);
                    require(runtime.socketOffset(binding, "release", time, 1, 116, 1, right));
                    require(runtime.socketOffset(binding, "release", time, 1, 116, -1, left));
                    require(right[0] > 0 && right[1] > 0 && right[0] == -left[0] && right[1] == left[1]);
                    JsonValue rect = asset.require("frames").get(frame);
                    float scale = 116 / asset.getFloat("standingHeight");
                    float x = rect.getFloat(5) + right[0] / scale, y = rect.getFloat(6) - right[1] / scale;
                    require(x >= 0 && x < rect.getFloat(3) && y >= 0 && y < rect.getFloat(4));
                }
            }
        }
        System.out.println("PASS air release sockets within atlas bounds and mirrored: Magic 16, Bow 4");
    }

    private static void auditProjectileSockets(FileHandle root, FileHandle expansion, FileHandle lighting) {
        R521Assets art = new R521Assets(root, expansion, lighting);
        float[] offset = new float[2];
        for (String hero : new String[] {"smith", "runebound", "rogue", "gadgeteer"}) {
            for (String family : new String[] {"native", "bow", "magic"}) {
                boolean nativeWeapon = "native".equals(family);
                if (nativeWeapon && ("smith".equals(hero) || "runebound".equals(hero))) continue;
                for (String action : new String[] {nativeWeapon ? "combo_1" : "primary_attack", "combo_2", "combo_3",
                    "air_attack", nativeWeapon ? "heavy_release" : "secondary", "class.gunner.pierce", "class.gunner.slide"}) {
                    if (action.startsWith("class.") && !(nativeWeapon && "rogue".equals(hero))) continue;
                    JsonValue binding = art.heroBinding(hero, family, action);
                    if (binding == null) {
                        System.out.printf("%s/%s %s fallback%n", hero, family, action);
                        continue;
                    }
                    Set<Integer> frames = new TreeSet<>(), withSocket = new TreeSet<>();
                    for (int sample = 0; sample < 240; sample++) {
                        float time = sample / 240f;
                        int frame = art.bindingFrame(binding, time, 1);
                        frames.add(frame);
                        if (art.socketOffset(binding, "muzzle", time, 1, 116, 1, offset)
                            || art.socketOffset(binding, "release", time, 1, 116, 1, offset)) withSocket.add(frame);
                    }
                    String contact = "-";
                    if (art.hasContactMarker(binding)) {
                        int frame = art.bindingFrame(binding, art.attackTime(binding, true, 0), 1);
                        contact = frame + (withSocket.contains(frame) ? "+socket" : "-socket");
                    }
                    System.out.printf("%s/%s %s %s/%s frames=%s sockets=%s active=%s%n", hero, family, action,
                        binding.getString("asset"), binding.getString("clip"), frames, withSocket, contact);
                }
            }
        }
        art.dispose();
    }

    private static void checkBinding(JsonValue assets, JsonValue binding) {
        assets.require(binding.getString("asset")).require("clips").require(binding.getString("clip"));
    }

    private static void checkR53(FileHandle root, FileHandle expansion, JsonReader reader) {
        FileHandle pack = new FileHandle("frontend/assets/data/presentation/lighting");
        R521Assets art = new R521Assets(root, expansion, pack);
        JsonValue sync = reader.parse(pack.child("bindings.json")).require("sync");
        for (String hero : new String[] {"smith", "runebound", "rogue", "gadgeteer"}) {
            for (String family : new String[] {"native", "bow", "magic"}) {
                if ("native".equals(family)) {
                    JsonValue dash = art.heroBinding(hero, family, "dash_ground");
                    require(dash.getString("asset").startsWith("r53."));
                    require(art.suggestedEffect(dash, "DashStarted") == null);
                    checkContact(art, sync, art.heroBinding(hero, family, "combo_1"));
                } else {
                    require(!art.heroBinding(hero, family, "dash_ground").getString("asset").startsWith("r53."));
                    require(!art.heroBinding(hero, family, "primary_attack").getString("asset").startsWith("r53."));
                }
                checkContact(art, sync, art.heroBinding(hero, family, "combo_2"));
                checkContact(art, sync, art.heroBinding(hero, family, "combo_3"));
                if (!"native".equals(family) || "rogue".equals(hero)) {
                    int first = "native".equals(family) ? 1 : 2;
                    for (int step = first; step <= 3; step++) {
                        JsonValue pose = art.heroBinding(hero, family, "combo_" + step);
                        float release = art.attackTime(pose, true, 0);
                        String socket = first == 1 ? "muzzle" : "release";
                        float[] left = new float[2], right = new float[2];
                        require(art.socketOffset(pose, socket, release, 1, 116, -1, left));
                        require(art.socketOffset(pose, socket, release, 1, 116, 1, right));
                        require(right[0] > 0 && right[1] > 0 && right[0] == -left[0] && right[1] == left[1]);
                    }
                }
            }
        }
        int reviewed = 0, retained = 0;
        for (JsonValue candidate : reader.parse(pack.child("enemy-attacks.json"))) {
            JsonValue binding = art.reviewedAttack(candidate.name);
            if (binding == null) {
                require(art.attackBinding(candidate.name) != null);
                retained++;
            } else {
                checkContact(art, sync, binding);
                reviewed++;
            }
        }
        require(reviewed == 16 && retained == 7);
        art.dispose();
        System.out.println("PASS R53 contact markers for 28 combo clips and 16 enemy attacks, 7 attack fallbacks");
    }

    private static void checkIdleBreathing() {
        for (int hero = 0; hero < 4; hero++) {
            IdleBreathing idle = new IdleBreathing();
            int slots = 0;
            for (int tick = 0; tick < 285; tick++) {
                idle.advance(1f / 120, hero, false, 1);
                slots |= 1 << idle.slot();
            }
            require(idle.mode() == IdleBreathing.Mode.NORMAL && slots == 15);
            idle.advance(1f / 120, hero, true, 1);
            require(idle.mode() == IdleBreathing.Mode.COMBAT);
            idle.advance(1f / 120, hero, true, 0.20f);
            require(idle.mode() == IdleBreathing.Mode.EXHAUSTED);
            idle.advance(1f / 120, hero, false, 0.30f);
            require(idle.mode() == IdleBreathing.Mode.EXHAUSTED);
            idle.advance(1f / 120, hero, false, 0.44f);
            require(idle.mode() == IdleBreathing.Mode.NORMAL);
        }
        System.out.println("PASS idle weighted slots and combat/exhaustion transitions");
    }

    private static void checkR532(FileHandle root, FileHandle expansion, JsonReader reader) {
        FileHandle pack = new FileHandle("frontend/assets/data/presentation/lighting");
        R521Assets art = new R521Assets(root, expansion, pack);
        JsonValue assets = reader.parse(pack.child("art.json")).require("assets");
        JsonValue materials = reader.parse(pack.child("materials.json"));
        String[] heroes = {"smith", "runebound", "rogue", "gadgeteer"};
        for (int i = 0; i < heroes.length; i++) {
            String hero = heroes[i];
            for (String family : new String[] {"native", "bow", "magic"}) {
                for (IdleBreathing.Mode mode : IdleBreathing.Mode.values()) {
                    String id = "r532.hero." + hero + "." + family;
                    JsonValue binding = art.heroBinding(hero, family, mode.action);
                    require(binding.getString("asset").equals(id));
                    JsonValue clip = assets.require(id).require("clips").require(mode.action);
                    int duration = 0;
                    for (JsonValue ms : clip.require("frameDurationsMs")) duration += ms.asInt();
                    IdleBreathing idle = new IdleBreathing();
                    boolean combat = mode == IdleBreathing.Mode.COMBAT;
                    float stamina = mode == IdleBreathing.Mode.EXHAUSTED ? 0.18f : 1f;
                    idle.advance(1f / 120, i, combat, stamina);
                    require(idle.mode() == mode && Math.abs(idle.phase() - 1000f / 120 / duration) < 0.00001f);
                    int first = art.bindingFrame(binding, 0, 1);
                    JsonValue indices = clip.require("frameIndices");
                    require(first == indices.getInt(0));
                    require(art.bindingFrame(binding, Math.nextDown(1f), 1) == indices.getInt(indices.size - 1));
                    float[] foot = new float[2];
                    for (int direction : new int[] {-1, 1}) {
                        require(art.socketOffset(binding, "ground", idle.phase(), 1, 116, direction, foot));
                        require(foot[0] == 0 && foot[1] == 0);
                    }
                    require(new FileHandle("frontend/assets/" + materials.getString(id)).exists());
                }
            }
        }
        art.dispose();
        System.out.println("PASS 36 idle R532 bindings, clip timing, mirrored ground pivots and material refs");
    }

    private static void checkContact(R521Assets art, JsonValue sync, JsonValue binding) {
        JsonValue marker = sync.require(binding.getString("asset") + "/" + binding.getString("clip"));
        float time = art.attackTime(binding, true, 0);
        require(art.bindingFrame(binding, time, 1) == marker.getInt("sourceFrame"));
        float[] left = new float[2], right = new float[2];
        require(art.socketOffset(binding, "ground", time, 1, 116, -1, left));
        require(art.socketOffset(binding, "ground", time, 1, 116, 1, right));
        require(left[0] == 0 && left[1] == 0 && right[0] == 0 && right[1] == 0);
    }

    private static void require(boolean value) { if (!value) throw new AssertionError(); }
}
