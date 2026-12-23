package gearsmith.game.scene;

import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;

final class OpeningTutorial {
    // Keep the first five values in save order for campaigns started before the range was added.
    private enum Lesson { MOVE, DODGE, INTERACT, FIELD, COMPLETE, PRIMARY, SECONDARY, DEFENSE, INVENTORY, FORGE, LOOT }

    static final String TARGET_ID = "prop.training_target";
    private static final float TARGET_X = 168, TARGET_Y = 324;
    static final float WARNING_RADIUS = 27;
    private final DungeonEncounter.Rat dummy = new DungeonEncounter.Rat(TARGET_ID, TARGET_X, TARGET_Y,
        100_000, 0, 0, new EnemyAttack[0], 0);
    private final DungeonEncounter.Rat[] targets = {dummy};
    private Lesson lesson = Lesson.MOVE;
    private float distanceX, distanceY;
    private float warning, warningX, warningY;
    private float retry;
    private boolean dodged;

    void prepare(Exploration scene) {
        if (scene.inDungeon()) return;
        boolean nearTarget = Math.abs(scene.x - TARGET_X) <= 90 && Math.abs(scene.y - TARGET_Y) <= 48;
        boolean resolvingDodge = lesson == Lesson.DODGE && warning > 0;
        boolean atRange = practiceLesson() && (nearTarget || resolvingDodge);
        if (atRange && !scene.combat.practicing()) {
            dummy.reset();
            scene.combat.activateEnemies(targets);
        } else if (!atRange && scene.combat.practicing()) {
            scene.combat.activateEnemies(scene.room.enemies);
            warning = retry = 0;
        }
    }

    void step(Exploration scene, float previousX, float previousY, float dt) {
        if (lesson == Lesson.MOVE && scene.moving && !scene.dodge.active()) {
            distanceX += Math.abs(scene.x - previousX);
            distanceY += Math.abs(scene.y - previousY);
            if (distanceX >= 20 && distanceY >= 10) lesson = scene.inDungeon() ? Lesson.FIELD : Lesson.PRIMARY;
        } else if (scene.combat.practicing()) {
            if (lesson == Lesson.PRIMARY && scene.combat.hammerHit()) lesson = Lesson.SECONDARY;
            else if (lesson == Lesson.SECONDARY && scene.combat.attackCommitted() && scene.combat.heavySwing()) lesson = Lesson.DODGE;
            else if (lesson == Lesson.DODGE || lesson == Lesson.DEFENSE) practiceDefense(scene, dt);
        } else if (practiceLesson() && scene.inDungeon()) {
            lesson = Lesson.FIELD;
        } else if (scene.questStarted() && lesson == Lesson.INTERACT) {
            lesson = Lesson.FIELD;
        } else if (lesson == Lesson.FIELD && scene.inDungeon() && scene.combat.hammerHit()) {
            lesson = "dungeon_entry".equals(scene.room.id) ? Lesson.LOOT : Lesson.COMPLETE;
        } else if (lesson == Lesson.LOOT && (!"dungeon_entry".equals(scene.room.id) || scene.claimed("dungeon_entry/journal_1"))) {
            lesson = Lesson.COMPLETE;
        }
    }

    private boolean practiceLesson() {
        return lesson == Lesson.PRIMARY || lesson == Lesson.SECONDARY || lesson == Lesson.DODGE || lesson == Lesson.DEFENSE;
    }

    private void practiceDefense(Exploration scene, float dt) {
        if (warning <= 0) {
            retry -= dt;
            if (retry > 0 || Math.abs(scene.x - TARGET_X) > 49 || Math.abs(scene.y - TARGET_Y) > 32) return;
            warning = 0.72f;
            warningX = scene.x;
            warningY = scene.y;
            dodged = false;
        }
        dodged |= scene.dodge.invulnerable();
        warning -= dt;
        if (warning > 0) return;
        float dx = scene.x - warningX, dy = scene.y - warningY;
        boolean inside = dx * dx + dy * dy <= WARNING_RADIUS * WARNING_RADIUS;
        if (lesson == Lesson.DODGE && dodged && (!inside || scene.dodge.invulnerable())) lesson = Lesson.DEFENSE;
        else if (lesson == Lesson.DEFENSE && inside && scene.combat.guarding()) lesson = Lesson.INVENTORY;
        retry = 0.8f;
    }

    void inspectedStarterWeapon() {
        if (lesson == Lesson.INVENTORY) lesson = Lesson.FORGE;
    }

    void openedForge() {
        if (lesson == Lesson.FORGE) lesson = Lesson.INTERACT;
    }

    boolean warning() { return warning > 0; }
    float warningX() { return warningX; }
    float warningY() { return warningY; }

    void skip() {
        lesson = Lesson.COMPLETE;
        warning = retry = 0;
    }

    void restart() { restore(Lesson.MOVE.ordinal()); }

    int stage() { return lesson.ordinal(); }

    void restore(int stage) {
        Lesson[] lessons = Lesson.values();
        lesson = lessons[Math.max(0, Math.min(stage, lessons.length - 1))];
        distanceX = distanceY = 0;
        warning = retry = 0;
    }

    String hint(boolean inDungeon, String school) {
        switch (lesson) {
            case MOVE: return "WASD hoặc phím hướng: Di chuyển ngang và sâu  ·  Tab: Bỏ qua";
            case PRIMARY: return "Bãi tập cạnh lối vào Trại · F hoặc chuột trái: Đánh trúng bia · Tab: Bỏ qua";
            case SECONDARY: return ("firearm".equals(school) ? "Giữ và nhả R: Bắn ngắm" : "Giữ và nhả R: Đòn phụ")
                + " · Tab: Bỏ qua";
            case DODGE: return "Space: Lướt khỏi vòng báo trước. Giữ hướng để chọn đường lướt · Tab: Bỏ qua";
            case DEFENSE: return "Trở lại gần bia và giữ Shift để đỡ · Tab: Bỏ qua";
            case INVENTORY: return "I: Mở túi đồ và xem vũ khí khởi đầu · Tab: Bỏ qua";
            case FORGE: return "E tại lò rèn: Xem chi phí, độ bền và xác suất · Tab: Bỏ qua";
            case INTERACT: return "E: Nói chuyện với thợ trưởng bên lò rèn  ·  Tab: Bỏ qua";
            case FIELD:
                if (!inDungeon) return "Đến cổng trại và nhấn E để vào hầm ngục";
                return "firearm".equals(school) ? "F: Bắn  ·  Giữ R: Ngắm  ·  X: Nạp đạn  ·  Tab: Bỏ qua"
                    : "F: Đánh  ·  Giữ R: Tích lực  ·  Shift: Đỡ  ·  Tab: Bỏ qua";
            case LOOT: return "E: Thu nhật ký. Dọn hết địch để ghi điểm hồi sinh · Tab: Bỏ qua";
            default: return "";
        }
    }
}
