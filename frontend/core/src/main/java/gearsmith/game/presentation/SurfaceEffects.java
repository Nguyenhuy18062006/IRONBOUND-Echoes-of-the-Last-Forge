package gearsmith.game.presentation;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import gearsmith.game.platformer.PlatformWorld.Material;

/** Các hạt nhỏ chỉ bắt đầu từ sự kiện bàn chân chạm một mặt sàn. */
public final class SurfaceEffects {
    private static final float LIFETIME = 0.17f;
    private final Burst[] bursts = {new Burst(), new Burst(), new Burst(), new Burst()};
    private int next;

    public static boolean leavesFootprintEffect(Material material) {
        return material == Material.DIRT || material == Material.SAND || material == Material.WATER;
    }

    public void step(Material material, float x, float y, int facing) {
        if (leavesFootprintEffect(material)) spawn(material, x, y, facing, 2, 0.30f);
    }

    public void land(Material material, float x, float y, int facing, float speed) {
        float strength = Math.max(0, Math.min(1, (speed - 180) / 620));
        float threshold = leavesFootprintEffect(material) ? 0.12f : 0.63f;
        if (strength > threshold) spawn(material, x, y, facing, 2 + (int) (3 * strength), strength);
    }

    public void dash(Material material, float x, float y, int facing, int hero) {
        if (leavesFootprintEffect(material)) spawn(material, x, y, facing, hero == 0 ? 5 : 3, 0.53f);
        else if (hero == 0 || material == Material.METAL && hero != 2) spawn(material, x, y, facing, 2, 0.46f);
    }

    private void spawn(Material material, float x, float y, int facing, int count, float strength) {
        Burst burst = bursts[next];
        next = (next + 1) % bursts.length;
        burst.material = material;
        burst.x = x;
        burst.y = y;
        burst.facing = facing;
        burst.age = 0;
        burst.count = count;
        burst.strength = strength;
    }

    public void clear() {
        for (Burst burst : bursts) burst.age = LIFETIME;
    }

    public void advance(float step) {
        for (Burst burst : bursts) burst.age += step;
    }

    public int activeParticles() {
        int total = 0;
        for (Burst burst : bursts) if (burst.age < LIFETIME) total += burst.count;
        return total;
    }

    public void draw(SpriteBatch batch, Texture pixel, boolean reduced) {
        float previous = batch.getPackedColor();
        for (Burst burst : bursts) {
            if (burst.age >= LIFETIME) continue;
            float fade = 1 - burst.age / LIFETIME;
            float alpha = burst.strength * fade * (reduced ? 0.38f : 0.82f);
            boolean water = burst.material == Material.WATER;
            boolean dust = burst.material == Material.SAND || burst.material == Material.DIRT;
            if (water) batch.setColor(0.59f, 0.80f, 0.91f, alpha);
            else if (dust) batch.setColor(0.75f, 0.62f, 0.45f, alpha * 0.67f);
            else if (burst.material == Material.METAL) batch.setColor(0.99f, 0.67f, 0.32f, alpha);
            else batch.setColor(0.78f, 0.72f, 0.62f, alpha);
            for (int i = 0; i < burst.count; i++) {
                float x = burst.x - burst.facing * burst.age * (36 + i * 17);
                float y = burst.y + 1 + burst.age * fade * (water ? 76 + i * 15 : 27 + i * 13);
                float size = 1 + burst.strength + (dust ? burst.age * 4 : 0);
                batch.draw(pixel, x, y, size, water ? size + 0.5f : 1);
            }
        }
        batch.setPackedColor(previous);
    }

    private static final class Burst {
        Material material;
        int facing, count;
        float age = LIFETIME, x, y, strength;
    }
}
