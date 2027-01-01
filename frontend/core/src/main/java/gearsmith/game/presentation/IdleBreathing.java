package gearsmith.game.presentation;

/** Nhịp idle giữ liên tục khi thể lực hoặc khoảng cách giao chiến đổi. */
public final class IdleBreathing {
    public enum Mode {
        NORMAL("idle_normal"), COMBAT("idle_combat"), EXHAUSTED("idle_exhausted");

        public final String action;

        Mode(String action) { this.action = action; }
    }

    private static final float[] NORMAL_SECONDS = {2.30f, 2.08f, 1.92f, 2.18f};
    private static final float[] COMBAT_SECONDS = {1.48f, 1.26f, 1.24f, 1.40f};
    private static final float[] EXHAUSTED_SECONDS = {1.21f, 1.09f, 0.98f, 1.12f};
    private float phase;
    private Mode mode = Mode.NORMAL;

    public void restart() { phase = 0; }

    public void advance(float step, int hero, boolean nearbyThreat, float stamina) {
        boolean exhausted = stamina < (mode == Mode.EXHAUSTED ? 0.40f : 0.24f);
        mode = exhausted ? Mode.EXHAUSTED : nearbyThreat ? Mode.COMBAT : Mode.NORMAL;
        float[] periods = exhausted ? EXHAUSTED_SECONDS : nearbyThreat ? COMBAT_SECONDS : NORMAL_SECONDS;
        phase = (phase + step / periods[hero]) % 1;
    }

    public Mode mode() { return mode; }
    public float phase() { return phase; }

    public int slot() {
        // Pose nghỉ, hít vào, giữ hơi ngắn và thở ra.
        if (phase < 0.27f) return 0;
        if (phase < 0.49f) return 1;
        return phase < 0.70f ? 2 : 3;
    }
}
