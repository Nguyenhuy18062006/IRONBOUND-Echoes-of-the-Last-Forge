package gearsmith.game.application;

/** Tiến độ hướng dẫn theo thao tác đã thực hiện trong mô phỏng. */
public final class PlatformTutorial {
    public enum Lesson { MOVE, JUMP, DASH, ATTACK, CHARGE, GUARD, CLIMB, DROP }

    private static final int COMPLETE = (1 << Lesson.values().length) - 1;
    private int completed;
    private float walked;

    void walk(float distance) {
        if (done(Lesson.MOVE)) return;
        walked += distance;
        if (walked >= 24) record(Lesson.MOVE);
    }

    void record(Lesson lesson) { completed |= bit(lesson); }
    public boolean done(Lesson lesson) { return (completed & bit(lesson)) != 0; }
    public boolean complete() { return completed == COMPLETE; }
    public void skip() { completed = COMPLETE; }
    public void restart() { restore(0); }
    public int snapshot() { return completed; }

    void restore(int progress) {
        if (!valid(progress)) throw new IllegalArgumentException("Tiến độ hướng dẫn không hợp lệ");
        completed = progress;
        walked = 0;
    }

    public static boolean valid(int progress) { return progress >= 0 && progress <= COMPLETE; }

    private static int bit(Lesson lesson) { return 1 << lesson.ordinal(); }
}
