package gearsmith.game.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonValue;
import java.util.HashMap;
import java.util.Map;

public final class R5Audio implements Disposable {
    public enum Bus { MASTER, MUSIC, EFFECTS, AMBIENCE, UI }

    public interface Mix {
        float gain(Bus bus);
    }

    private final Mix mix;
    private final JsonValue manifest;
    private final float fadeSeconds;
    private final Layer music = new Layer(Bus.MUSIC);
    private final Layer ambience = new Layer(Bus.AMBIENCE);
    private final Map<String, Sound> sounds = new HashMap<>();

    public R5Audio(JsonValue manifest, Mix mix) {
        this.manifest = manifest;
        this.mix = mix;
        fadeSeconds = manifest.getFloat("crossfadeSeconds");
    }

    public void scene(String id, boolean withAmbience) {
        JsonValue scene = manifest.require("scenes").require(id);
        music.change(scene.getString("music"));
        ambience.change(withAmbience ? scene.getString("ambience") : null);
    }

    public void stopScene() {
        music.change(null);
        ambience.change(null);
    }

    public void update(float dt) {
        music.update(dt);
        ambience.update(dt);
    }

    public void play(String event) {
        String id = manifest.require("events").getString(event, null);
        if (id == null) return;
        JsonValue track = track(id);
        float level = "telegraph".equals(track.getString("bus")) ? mix.gain(Bus.MASTER)
            : mix.gain(event.startsWith("ui.") ? Bus.UI : Bus.EFFECTS);
        if (level <= 0) return;
        if (!sounds.containsKey(id)) {
            Sound sound = null;
            try {
                sound = Gdx.audio.newSound(Gdx.files.internal(track.getString("path")));
            } catch (RuntimeException ex) {
                Gdx.app.error("R5Audio", "Không tải được " + id, ex);
            }
            sounds.put(id, sound);
        }
        Sound sound = sounds.get(id);
        if (sound != null) sound.play(authoredGain(track) * level);
    }

    private JsonValue track(String id) {
        return manifest.require("tracks").require(id);
    }

    private float authoredGain(JsonValue track) {
        JsonValue buses = manifest.require("buses");
        return (float) Math.pow(10, (buses.getFloat("master") + buses.getFloat(track.getString("bus"))) / 20);
    }

    @Override
    public void dispose() {
        music.dispose();
        ambience.dispose();
        for (Sound sound : sounds.values()) if (sound != null) sound.dispose();
        sounds.clear();
    }

    private final class Layer {
        private final Bus bus;
        private Loop current, outgoing;

        Layer(Bus bus) {
            this.bus = bus;
        }

        void change(String id) {
            if (id == null ? current == null : current != null && id.equals(current.id)) return;
            if (outgoing != null && outgoing.id.equals(id)) {
                Loop previous = current;
                current = outgoing;
                outgoing = previous;
                return;
            }
            if (outgoing != null) outgoing.music.dispose();
            outgoing = current;
            current = null;
            if (id == null) return;
            JsonValue track = track(id);
            try {
                Music next = Gdx.audio.newMusic(Gdx.files.internal(track.getString("path")));
                current = new Loop(id, next, authoredGain(track));
                next.setLooping(true);
                next.setVolume(0);
                next.play();
            } catch (RuntimeException ex) {
                if (current != null) current.music.dispose();
                current = null;
                Gdx.app.error("R5Audio", "Không phát được " + id, ex);
            }
        }

        void update(float dt) {
            float change = dt / fadeSeconds;
            float volume = mix.gain(bus);
            if (current != null) current.fade(Math.min(1, current.fade + change), volume);
            if (outgoing != null) {
                outgoing.fade(Math.max(0, outgoing.fade - change), volume);
                if (outgoing.fade == 0) {
                    outgoing.music.dispose();
                    outgoing = null;
                }
            }
        }

        void dispose() {
            if (current != null) current.music.dispose();
            if (outgoing != null) outgoing.music.dispose();
        }
    }

    private static final class Loop {
        final String id;
        final Music music;
        final float gain;
        float fade;

        Loop(String id, Music music, float gain) {
            this.id = id;
            this.music = music;
            this.gain = gain;
        }

        void fade(float value, float volume) {
            fade = value;
            music.setVolume(gain * fade * volume);
        }
    }
}
