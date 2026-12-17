package gearsmith.game;

import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;

/** Phát lại các tình huống combat ở bước mô phỏng 120 Hz. */
public final class CombatSmoke {
    private static final float STEP = 1f / 120;
    private static final DungeonEncounter.Walkable FLOOR = (x, y) -> true;

    public static void main(String[] args) {
        checkHammer();
        checkCharge();
        checkDefense();
        checkCellar();
        System.out.println("PASS: Smith hammer, charge, guard, dodge, hit gates, and all F2 waves");
    }

    private static DungeonEncounter encounter(float... spawnXs) {
        float[][] spawns = new float[spawnXs.length][2];
        for (int i = 0; i < spawnXs.length; i++) spawns[i][0] = spawnXs[i];
        DungeonEncounter.Hammer hammer = new DungeonEncounter.Hammer(16, 3, 43, .48f, 4 / 11f, 2 / 11f, 1, 0, 1.5f);
        DungeonEncounter.Heavy heavy = new DungeonEncounter.Heavy(.3f, 1.1f, 28, 1.4f, 2.1f, 3 / 7f, 1 / 7f);
        DungeonEncounter.Guard guard = new DungeonEncounter.Guard(16, .7f, .2f, true, true);
        DungeonEncounter.Parry parry = new DungeonEncounter.Parry(.14f, 12, .65f, .4f, .2f);
        DungeonEncounter.Lunge lunge = new DungeonEncounter.Lunge(36, 0, 10, 82, .4f, 2 / 9f + .45f, 42, 20, 2 / 9f);
        return new DungeonEncounter(hammer, heavy, guard, parry, lunge, 110, 8, spawns);
    }

    private static DodgeAction dodge() {
        return new DodgeAction(100, 20, .45f, 20, 4 / 12f, .82f, .04f, .16f);
    }

    private static void checkHammer() {
        DungeonEncounter room = encounter(28, -29);
        DodgeAction dodge = dodge();
        frames(room, dodge, 21, true, false, false, 1, FLOOR);
        require(room.rats()[0].hp == 36, "wind-up causes no damage");
        frames(room, dodge, 1, true, false, false, 1, FLOOR);
        require(room.rats()[0].hp == 20 && room.rats()[1].hp == 36, "one contact, front target only");
        frames(room, dodge, 36, true, false, false, 1, FLOOR);
        require(room.rats()[0].hp == 20, "spam during cooldown and recovery causes no repeated hit");
        frames(room, dodge, 25, true, false, false, 1, FLOOR);
        require(room.rats()[0].hp == 4, "next swing contacts once");

        room = encounter(28);
        frames(room, dodge(), 24, true, false, false, 1, (x, y) -> x < 10 || x > 16);
        require(room.rats()[0].hp == 36, "prop blocks the strike");

        room = encounter(29, 29, 29, 29);
        frames(room, dodge(), 24, true, false, false, 1, FLOOR);
        int hit = 0;
        for (DungeonEncounter.Rat rat : room.rats()) if (rat.hp < 36) hit++;
        require(hit == 3, "hammer is limited to three targets");
    }

    private static void checkCharge() {
        DungeonEncounter room = encounter(30);
        DodgeAction dodge = dodge();
        room.handleInput(STEP, 1, 0, false, true, true, false, dodge);
        frames(room, dodge, 15, false, true, false, 1, FLOOR);
        frames(room, dodge, 1, false, false, false, 1, FLOOR);
        require(!room.swinging() && dodge.staminaFraction() == 1, "early release cancels without cost");
        room.handleInput(STEP, 1, 0, false, true, true, false, dodge);
        frames(room, dodge, 145, true, true, false, 1, FLOOR);
        require(room.rats()[0].hp == 36, "holding charge never lands a hit");
        frames(room, dodge, 1, false, false, false, 1, FLOOR);
        require(room.heavySwing() && Math.abs(dodge.staminaFraction() - .72f) < .001f, "release spends 28 stamina");
        frames(room, dodge, 35, true, false, false, 1, FLOOR);
        require(room.rats()[0].hp == 2, "full charge applies capped damage exactly once");
    }

    private static void checkDefense() {
        DungeonEncounter room = encounter(28);
        DodgeAction dodge = dodge();
        frames(room, dodge, 51, false, false, true, 1, FLOOR);
        require(room.health() == 107 && Math.abs(dodge.staminaFraction() - .84f) < .001f, "front guard mitigates");
        room = encounter(28);
        frames(room, dodge(), 51, false, false, true, -1, FLOOR);
        require(room.health() == 101, "guard does not cover rear");

        room = encounter(28);
        dodge = dodge();
        frames(room, dodge, 37, false, false, false, 1, FLOOR);
        require(dodge.tryStart(), "start dodge before contact");
        frames(room, dodge, 16, false, false, false, 1, FLOOR);
        require(room.health() == 110, "rat strike respects dodge immunity");
        frames(room, dodge, 138, false, false, false, 1, FLOOR);
        require(room.health() < 110, "dodge grants no persistent immunity");

        room = encounter(28);
        dodge = new DodgeAction(15, 0, .45f, 20, 4 / 12f, .82f, .04f, .16f);
        frames(room, dodge, 51, false, false, true, 1, FLOOR);
        require(room.health() == 101 && !room.guarding(), "insufficient stamina breaks guard");

        room = encounter(28);
        dodge = dodge();
        frames(room, dodge, 40, false, false, false, 1, FLOOR);
        frames(room, dodge, 13, false, false, true, 1, FLOOR);
        require(room.health() == 110 && room.counterReady()
            && Math.abs(dodge.staminaFraction() - .88f) < .001f, "timed guard parries at the 12-stamina cost");
        frames(room, dodge, 26, true, false, true, 1, FLOOR);
        require(room.counterSwing() && !room.counterReady() && room.rats()[0].hp == 20,
            "successful parry grants one counter at the authored frame");
    }

    private static void frames(DungeonEncounter room, DodgeAction dodge, int count, boolean attack, boolean charge,
                               boolean guard, int facing, DungeonEncounter.Walkable walkable) {
        for (int i = 0; i < count; i++) {
            room.handleInput(STEP, facing, 0, attack, false, charge, guard, dodge);
            dodge.advance(STEP);
            room.step(STEP, 0, 0, dodge, walkable);
        }
    }

    private static void checkCellar() {
        CellarRun run = new CellarRun();
        run.start();
        int expectedGold = 0;
        for (int wave = 1; wave <= CellarRun.WAVES; wave++) {
            require(run.wave == wave && run.beetles.size() == wave + 1 && !run.gateOpen, "wave " + wave + " spawns");
            expectedGold += 5 * run.beetles.size();
            run.x = 255;
            run.y = 375;
            run.aimX = 1;
            run.aimY = 0;
            for (CellarRun.Beetle beetle : run.beetles) {
                beetle.x = run.x + 55;
                beetle.y = run.y;
            }
            tick(run, 128, true);
            require(run.beetles.isEmpty(), "wave " + wave + " cleared through real attacks");
            require(run.loot.stream().anyMatch(drop -> drop.potion), "last beetle drops potion");
            run.hp = 60;
            for (CellarRun.Loot drop : new java.util.ArrayList<>(run.loot)) {
                run.x = drop.x;
                run.y = drop.y;
                tick(run, 1, false);
            }
            require(run.gold == expectedGold && run.loot.isEmpty() && run.hp == 88, "gold and potion collected once");
            if (wave < CellarRun.WAVES) {
                for (int i = 0; i < 220 && run.wave == wave; i++) tick(run, 1, false);
            }
        }
        require(run.gateOpen && run.state == CellarRun.State.PLAYING, "gate opens only after wave three");
        run.x = CellarRun.GATE_X - 20;
        run.y = CellarRun.GATE_Y;
        for (int i = 0; i < 40; i++) run.update(STEP, 1, 0, false, false);
        require(run.state == CellarRun.State.WON && run.gold == 45, "crossing gate wins after collecting all waves");
        run.start();
        require(run.state == CellarRun.State.PLAYING && run.wave == 1 && run.gold == 0
            && run.hp == CellarRun.MAX_HP && run.loot.isEmpty() && !run.gateOpen, "replay resets full run");
        for (CellarRun.Beetle beetle : run.beetles) {
            beetle.x = run.x + 20;
            beetle.y = run.y;
        }
        tick(run, 1800, false);
        require(run.state == CellarRun.State.LOST, "idle player cannot tank forever");
    }

    private static void tick(CellarRun run, int ticks, boolean attack) {
        for (int i = 0; i < ticks; i++) run.update(STEP, 0, 0, attack, false);
    }

    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
