package gearsmith.game.scene;

final class OpeningTutorial {
    private enum Lesson { MOVE, DODGE, INTERACT, FIELD, COMPLETE }

    private Lesson lesson = Lesson.MOVE;
    private float distanceX, distanceY;

    void step(Exploration scene, float previousX, float previousY) {
        if (lesson == Lesson.MOVE && scene.moving && !scene.dodge.active()) {
            distanceX += Math.abs(scene.x - previousX);
            distanceY += Math.abs(scene.y - previousY);
            if (distanceX >= 20 && distanceY >= 10) lesson = Lesson.DODGE;
        } else if (lesson == Lesson.DODGE && scene.dodge.active()) {
            lesson = Lesson.INTERACT;
        } else if (scene.questStarted() && lesson == Lesson.INTERACT) {
            lesson = Lesson.FIELD;
        } else if (lesson == Lesson.FIELD && scene.inDungeon() && scene.combat.hammerHit()) {
            lesson = Lesson.COMPLETE;
        }
    }

    void skip() {
        lesson = Lesson.COMPLETE;
    }

    int stage() { return lesson.ordinal(); }

    void restore(int stage) {
        Lesson[] lessons = Lesson.values();
        lesson = lessons[Math.max(0, Math.min(stage, lessons.length - 1))];
        distanceX = distanceY = 0;
    }

    String hint(boolean inDungeon, String school) {
        switch (lesson) {
            case MOVE: return "WASD hoặc phím hướng: Di chuyển ngang và sâu  ·  Tab: Bỏ qua";
            case DODGE: return "Space: Né, tiêu hao thể lực  ·  Tab: Bỏ qua";
            case INTERACT: return "E: Nói chuyện với thợ trưởng bên lò rèn  ·  Tab: Bỏ qua";
            case FIELD:
                if (!inDungeon) return "Đến cổng trại và nhấn E để vào hầm ngục";
                return "firearm".equals(school) ? "F: Bắn  ·  Giữ R: Ngắm  ·  X: Nạp đạn  ·  Tab: Bỏ qua"
                    : "F: Đánh  ·  Giữ R: Tích lực  ·  Shift: Đỡ  ·  Tab: Bỏ qua";
            default: return "";
        }
    }
}
