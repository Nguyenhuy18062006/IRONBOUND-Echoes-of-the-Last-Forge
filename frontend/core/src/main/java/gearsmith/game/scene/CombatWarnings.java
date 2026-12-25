package gearsmith.game.scene;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;

final class CombatWarnings {
    private CombatWarnings() {}

    static void draw(ShapeRenderer renderer, DungeonEncounter.Rat enemy, float worldHeight) {
        if (enemy.windup <= 0 || enemy.hp == 0) return;
        EnemyAttack attack = enemy.attack;
        float x = enemy.zoneX, y = worldHeight - enemy.zoneY;
        float angle = -(float) Math.toDegrees(Math.atan2(enemy.aimY, enemy.aimX));
        float opacity = 0.28f + 0.24f * (1 - enemy.windup / enemy.warningDuration);
        renderer.setColor(1, attack.blockable ? 0.52f : 0.17f, 0.08f, opacity);
        switch (attack.shape) {
            case LANE:
                renderer.rect(x, y - attack.width / 2, 0, attack.width / 2, attack.range, attack.width, 1, 1, angle);
                break;
            case CONE: renderer.arc(x, y, attack.range, angle - attack.spread / 2, attack.spread, 20); break;
            case CIRCLE: renderer.circle(x, y, attack.range, 32); break;
            case RING:
                for (int segment = 0; segment < 40; segment++) {
                    float degrees = segment * 9;
                    float startX = MathUtils.cosDeg(degrees);
                    float startY = MathUtils.sinDeg(degrees);
                    float endX = MathUtils.cosDeg(degrees + 9);
                    float endY = MathUtils.sinDeg(degrees + 9);
                    float ax = x + startX * attack.innerRadius, ay = y + startY * attack.innerRadius;
                    float bx = x + endX * attack.innerRadius, by = y + endY * attack.innerRadius;
                    float cx = x + endX * attack.range, cy = y + endY * attack.range;
                    renderer.triangle(ax, ay, bx, by, cx, cy);
                    renderer.triangle(ax, ay, cx, cy, x + startX * attack.range, y + startY * attack.range);
                }
                break;
            default: break;
        }
    }
}
