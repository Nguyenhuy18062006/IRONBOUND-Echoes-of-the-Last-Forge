package gearsmith.game.scene;

import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.scene.PlatformerBindings.Action;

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

    String hint(boolean inDungeon, String school, PlatformerBindings controls) {
        String skip = " · " + controls.label(Action.TUTORIAL) + " Bỏ qua";
        String attack = controls.label(Action.PRIMARY);
        String interact = controls.label(Action.INTERACT);
        switch (lesson) {
            case MOVE: return controls.label(Action.LEFT) + "/" + controls.label(Action.RIGHT) + " · "
                + controls.label(Action.UP) + "/" + controls.label(Action.DOWN) + " Di chuyển" + skip;
            case PRIMARY: return attack + " Đánh trúng bia ở bãi tập cạnh lối vào Trại" + skip;
            case SECONDARY: return "Giữ và nhả " + attack + ("firearm".equals(school) ? " để bắn ngắm" : " để tung đòn tích lực") + skip;
            case DODGE: return controls.label(Action.DASH) + " Lướt khỏi vòng báo trước" + skip;
            case DEFENSE: return "Giữ " + controls.label(Action.GUARD) + " để đỡ ở gần bia" + skip;
            case INVENTORY: return controls.label(Action.CHARACTER) + " Mở túi đồ và xem vũ khí khởi đầu" + skip;
            case FORGE: return interact + " Xem công thức tại lò rèn" + skip;
            case INTERACT: return interact + " Nói chuyện với thợ trưởng bên lò rèn" + skip;
            case FIELD:
                if (!inDungeon) return interact + " Vào hầm ngục tại cổng Trại";
                return attack + " Tấn công · " + ("firearm".equals(school) ? controls.label(Action.RELOAD) + " Nạp đạn"
                    : controls.label(Action.GUARD) + " Đỡ") + skip;
            case LOOT: return interact + " Thu nhật ký. Dọn hết địch để ghi điểm hồi sinh" + skip;
            default: return "";
        }
    }
}
