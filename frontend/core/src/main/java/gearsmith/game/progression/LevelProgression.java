package gearsmith.game.progression;

import java.util.HashSet;
import java.util.Set;
import java.util.Arrays;

/** EXP tích lũy và thưởng chỉ nhận một lần trong phiên chiến dịch. */
public final class LevelProgression {
    private final Level[] levels;
    private final Set<String> rewarded = new HashSet<>();
    private int levelIndex;
    private int experience;

    public LevelProgression(Level[] levels) {
        this.levels = levels;
    }

    public void reset() {
        rewarded.clear();
        levelIndex = experience = 0;
    }

    public boolean awardOnce(String sourceId, int amount) {
        if (amount <= 0 || !rewarded.add(sourceId)) return false;
        award(amount);
        return true;
    }

    public void award(int amount) {
        int cap = levels[levels.length - 1].threshold;
        experience += Math.max(0, Math.min(amount, cap - experience));
        updateLevel();
    }

    public void restore(int value, String[] ledger) {
        reset();
        experience = Math.max(0, Math.min(value, levels[levels.length - 1].threshold));
        rewarded.addAll(Arrays.asList(ledger));
        updateLevel();
    }

    private void updateLevel() {
        while (levelIndex + 1 < levels.length && experience >= levels[levelIndex + 1].threshold) levelIndex++;
    }

    public String[] rewardedSources() {
        String[] sources = rewarded.toArray(new String[rewarded.size()]);
        Arrays.sort(sources);
        return sources;
    }

    public Level current() { return levels[levelIndex]; }
    public int experience() { return experience; }
    public boolean atCap() { return levelIndex == levels.length - 1; }
    public int nextThreshold() { return atCap() ? current().threshold : levels[levelIndex + 1].threshold; }

    public static final class Level {
        public final int number, threshold, hpBonus, staminaBonus, attackBonus, defenseBonus;
        public final int emberBonus;

        public Level(int number, int threshold, int hpBonus, int staminaBonus, int attackBonus, int defenseBonus) {
            this(number, threshold, hpBonus, staminaBonus, attackBonus, defenseBonus, 0);
        }

        public Level(int number, int threshold, int hpBonus, int staminaBonus, int attackBonus, int defenseBonus, int emberBonus) {
            this.number = number;
            this.threshold = threshold;
            this.hpBonus = hpBonus;
            this.staminaBonus = staminaBonus;
            this.attackBonus = attackBonus;
            this.defenseBonus = defenseBonus;
            this.emberBonus = emberBonus;
        }
    }
}
