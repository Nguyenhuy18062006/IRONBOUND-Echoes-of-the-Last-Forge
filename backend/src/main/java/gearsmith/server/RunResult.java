package gearsmith.server;

import java.util.UUID;

record RunResult(UUID id, Boolean won, Integer gold, Integer wave, Integer durationMs) {
    boolean valid() {
        if (id == null || won == null || gold == null || wave == null || durationMs == null
            || wave < 1 || wave > 3 || durationMs <= 0 || gold < 0 || gold % 5 != 0) {
            return false;
        }
        int availableGold = 5 * wave * (wave + 3) / 2;
        return gold <= availableGold && (!won || wave == 3);
    }
}
