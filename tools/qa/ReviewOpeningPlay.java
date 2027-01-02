import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import gearsmith.game.GearsmithGame;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.application.PlatformTutorial.Lesson;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.scene.PlatformerView;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.ui.R5InventoryView;
import gearsmith.desktop.DesktopSaveStore;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Set;

/** Replay điều khiển với chỉ số khởi đầu qua Trại, ba tầng Hầm và cổng về Trại. */
public final class ReviewOpeningPlay extends ApplicationAdapter {
    private static final String[] HEROES = {"hero.smith", "hero.runebound", "hero.rogue", "hero.gadgeteer"};
    private static final String[] ENDINGS = {"destroy", "restore", "rebirth"};
    private final GearsmithGame game;
    private final String hero, output;
    private final int family;
    private final boolean chapter, secret;
    private final Path resumeSave;
    private final boolean mine, city, finalForge;
    private final int endingIndex;
    private final DesktopSaveStore routeSave;
    private ChapterStep chapterStep = ChapterStep.HALL_ENTRANCE;
    private ForestStep forestStep = ForestStep.REST;
    private MineStep mineStep = MineStep.REPAIR;
    private CityStep cityStep = CityStep.REPAIR;
    private ForgeStep forgeStep = ForgeStep.REPAIR;
    private final Set<Integer> held = new HashSet<>();
    private int pressed = -1, jump, stage, tick, lastHp, lastXp, ammoBeforeRest, healthBeforeRest;
    private boolean mouse, lastMouse, guard;
    private boolean capturedDamage;
    private int mineEntryXp, bountyXp, mineBounties;
    private int cityBounties;
    private int forgeBounties;

    private enum ChapterStep {
        HALL_ENTRANCE, SECRET_LEVER, HALL_GUARD, MID_LADDER, HALL_RAT, UPPER_LADDER,
        SECRET_ENTRANCE, BLUEPRINT, CREST, SECRET_EXIT, HALL_GROUND, KEY, ARENA, JAILER, EMBER,
        RETURN, REST, BOARD, CONTRACT, VARIANT, WAVES
    }

    private enum ForestStep {
        REST, GUIDE, ENTER, CLEAR_ENTRY, ROOTS, RELAY_GATE, CLEAR_RELAY, RECORD, RELAY,
        GREENHOUSE_LEVER, GREENHOUSE_GATE, CLEAR_GREENHOUSE, GREENHOUSE_RELAY, EARTH, SPRING, GREENHOUSE_EXIT,
        BOSS_GATE, SENTINEL, COORDINATES, RETURN, HUNT_REPAIR, HUNT_REST, BOARD, CONTRACT, VARIANT, WAVES
    }

    private enum MineStep {
        REPAIR, SHOP, REST, GUIDE, ENTER, ORE_CART, CLEAR_ENTRY, ORE, HALL_GATE, CLEAR_HALL, VALVE, MEMORY,
        COOLING_LEVER, COOLING_GATE, CLEAR_COOLING, COOLANT, ICE, REPAIR_KIT, COOLING_EXIT, BOSS_GATE, OVERSEER,
        ENERGY_KEY, RECORD, RETURN, HUNT_REST, BOARD, CONTRACT, VARIANT, WAVES
    }

    private enum CityStep {
        REPAIR, SHOP, REST, ARCHIVIST, ENTER, CLEAR_STREET, RECORD, WORKSHOP_GATE, CLEAR_WORKSHOP, TERMINAL,
        ARCHIVE_GATE, CLEAR_ARCHIVE, POD, CONSOLE, PROJECTOR, REVEAL, RETURN, HUNT_REST, BOARD, CONTRACT, VARIANT, WAVES
    }

    private enum ForgeStep {
        REPAIR, SHOP, REST, ARCHIVIST, ENTER, CLEAR_ENTRY, LOG, VALVE, DEFENSE_GATE, CLEAR_DEFENSE, RELAY,
        RETURN_TO_ENTRY, RETURN_TO_CAMP, BOARD, CONTRACT, VARIANT, WAVES, GUARDIAN_GATE,
        GUARDIAN, DECISION, CHOOSE, CONFIRM, EPILOGUE, CREDITS, FINISH
    }

    private ReviewOpeningPlay(String hero, String output, int family, boolean chapter, boolean secret, Path resumeSave,
                              String mode, int endingIndex) {
        this.hero = hero;
        this.output = output;
        this.family = family;
        this.chapter = chapter;
        this.secret = secret;
        this.resumeSave = resumeSave;
        mine = "--mine".equals(mode);
        city = "--city".equals(mode);
        finalForge = "--final-forge".equals(mode);
        this.endingIndex = endingIndex;
        routeSave = chapter || resumeSave != null ? new DesktopSaveStore(Paths.get(output, "route.json")) : null;
        game = routeSave == null ? GearsmithGame.platformerPreview(family != 0)
            : GearsmithGame.platformerCampaign(routeSave, new DesktopSaveStore(Paths.get(output, "unused-r5.json")));
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        int width = args.length > 2 ? Integer.parseInt(args[2]) : 960;
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(0);
        config.useVsync(false);
        config.setPreferencesConfig(args[1] + "/prefs/", Files.FileType.Local);
        int family = args.length > 3 ? Integer.parseInt(args[3]) : 0;
        if (family < 0 || family > 2) throw new IllegalArgumentException("Họ vũ khí phải từ 0 đến 2");
        boolean secret = args.length > 4 && "--chapter-lore".equals(args[4]);
        boolean chapter = secret || args.length > 4 && "--chapter".equals(args[4]);
        String mode = args.length > 4 ? args[4] : "";
        boolean resume = "--mine".equals(mode) || "--forest".equals(mode) || "--city".equals(mode) || "--final-forge".equals(mode);
        if (resume && args.length < 6) throw new IllegalArgumentException("Cần đường dẫn save để Continue");
        Path resumeSave = resume ? Paths.get(args[5]) : null;
        if ((chapter || resumeSave != null) && family != 0) {
            throw new IllegalArgumentException("Replay chiến dịch dùng họ vũ khí của lớp đã chọn");
        }
        if (!Arrays.asList(HEROES).contains(args[0])) {
            throw new IllegalArgumentException("ID lớp không hợp lệ: " + args[0]);
        }
        int endingIndex = "--final-forge".equals(mode) && args.length > 6 ? Integer.parseInt(args[6]) : 2;
        if (endingIndex < 0 || endingIndex >= ENDINGS.length) throw new IllegalArgumentException("Ending phải từ 0 đến 2");
        new Lwjgl3Application(new ReviewOpeningPlay(args[0], args[1], family, chapter, secret, resumeSave, mode, endingIndex), config);
    }

    private PlatformerView view() { return (PlatformerView) ReviewBench.get(game, "platformerRoom"); }

    @Override public void create() {
        if (resumeSave != null) {
            if (routeSave.read() != null) throw new IllegalArgumentException("Chọn thư mục QA mới cho lượt Continue");
            try { routeSave.write(java.nio.file.Files.readString(resumeSave)); }
            catch (IOException error) { throw new IllegalArgumentException("Không đọc được save từ lượt trước", error); }
        }
        game.create();
        if (routeSave == null) view().selectHero(hero);
        Input input = Gdx.input;
        Graphics graphics = Gdx.graphics;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed" -> pressed == (int) args[0];
                case "isKeyPressed" -> held.contains((int) args[0]) || pressed == (int) args[0];
                case "isButtonJustPressed" -> (int) args[0] == Input.Buttons.LEFT && mouse && !lastMouse;
                case "isButtonPressed" -> (int) args[0] == Input.Buttons.LEFT ? mouse
                    : (int) args[0] == Input.Buttons.RIGHT && guard;
                default -> method.invoke(input, args);
            });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
            (proxy, method, args) -> method.getName().equals("getDeltaTime") ? PlatformMotion.STEP
                : method.invoke(graphics, args));
        if (chapter) startChapter();
        if (resumeSave != null) {
            tap(Input.Keys.DOWN);
            tap(Input.Keys.ENTER);
            if (!hero.equals(view().heroId()) || !"PLATFORMER_ROOM".equals(screen())) {
                throw new AssertionError("Continue phải dùng save của " + hero);
            }
            PlatformSession resumed = (PlatformSession) ReviewBench.get(view(), "session");
            if (resumed.encounter().health() == 0) {
                int experience = resumed.progression().experience();
                for (int i = 0; i < 120 && !view().canRespawn(); i++) game.render();
                if (!view().canRespawn()) throw new AssertionError("Không hiện thao tác hồi sinh");
                tap(Input.Keys.F);
                resumed = (PlatformSession) ReviewBench.get(view(), "session");
                if (!"camp".equals(resumed.currentScene()) || resumed.encounter().health() == 0
                    || resumed.progression().experience() != experience) {
                    throw new AssertionError("Hồi sinh từ save tử trận phải giữ EXP và trở về Trại");
                }
                System.out.printf("PASS Continue từ save tử trận về Trại, HP=%d XP=%d%n", resumed.encounter().health(), experience);
            }
            if (mine) {
                mineEntryXp = resumed.progression().experience();
                if (!"camp".equals(resumed.currentScene()) || !resumed.meetsGateRequirement("mine_entry", null)
                    || resumed.meetsGateRequirement("city_street", null)) {
                    throw new AssertionError("Cần save đã mở Mỏ Tro Đỏ và còn mục tiêu Chương III");
                }
            } else if (city) {
                if (!"camp".equals(resumed.currentScene()) || !resumed.meetsGateRequirement("city_street", null)
                    || resumed.meetsGateRequirement("last_forge_entry", null)) {
                    throw new AssertionError("Cần save đã mở Chương IV và còn mục tiêu Thành phố");
                }
            } else if (finalForge) {
                if (!"camp".equals(resumed.currentScene()) || !resumed.meetsGateRequirement("last_forge_entry", null)
                    || resumed.hasFlag("final_guardian_defeated")) throw new AssertionError("Cần save tại Trại đã mở Chương V");
            } else if ("forest_boss".equals(resumed.currentScene())) {
                forestStep = resumed.hasFlag("grove_sentinel_defeated_and_coordinates_collected")
                    ? ForestStep.RETURN : ForestStep.SENTINEL;
            } else if (!"camp".equals(resumed.currentScene())) {
                throw new AssertionError("Cần ô lưu tại Trại hoặc trước Sentinel");
            } else if (resumed.hasFlag("grove_sentinel_defeated_and_coordinates_collected")) {
                forestStep = ForestStep.HUNT_REPAIR;
            }
        }
    }

    private void startChapter() {
        tap(Input.Keys.ENTER);
        tap(Input.Keys.SPACE);
        for (int i = 0; i < Arrays.asList(HEROES).indexOf(hero); i++) tap(Input.Keys.RIGHT);
        tap(Input.Keys.ENTER);
        tap(Input.Keys.SPACE);
        if (!hero.equals(view().heroId()) || !"PLATFORMER_ROOM".equals(screen())) {
            throw new AssertionError("Phải chọn " + hero + " qua menu Chơi mới");
        }
        tap(Input.Keys.BACKSPACE);
    }

    private void tap(int key) {
        pressed = key;
        game.render();
        pressed = -1;
        game.render();
    }

    private String screen() { return ReviewBench.get(game, "screen").toString(); }

    @Override public void resize(int w, int h) { game.resize(w, h); }
    @Override public void dispose() { game.dispose(); }

    private void walk(PlatformMotion motion, float target) {
        float distance = target - motion.x();
        if (Math.abs(distance) > 7) held.add(distance > 0 ? Input.Keys.D : Input.Keys.A);
        if (jump > 0) { held.add(Input.Keys.SPACE); jump--; }
        if (Math.abs(distance) > 30 && motion.grounded() && Math.abs(motion.velocityX()) < 0.01f && tick % 18 == 0) {
            pressed = Input.Keys.SPACE;
            jump = 28;
        }
    }

    private void fight(PlatformSession session, int slot) {
        DungeonEncounter encounter = session.encounter();
        DungeonEncounter.Rat enemy = encounter.rats()[slot];
        PlatformMotion motion = session.motion();
        float delta = enemy.x - motion.x();
        float distance = Math.abs(delta);
        int face = delta >= 0 ? 1 : -1;
        boolean gun = family == 0 && hero.equals("hero.rogue");
        boolean ranged = family != 0 || gun || hero.equals("hero.gadgeteer");
        if (gun && encounter.ammunition() < 2 && !encounter.actionLocked() && !encounter.reloading()) {
            pressed = Input.Keys.R;
            return;
        }
        if (motion.grounded() && Math.abs(enemy.y - motion.y()) <= 28 && motion.facing() == face
            && distance <= (ranged ? 92 : 34)) {
            guard = enemy.windup > 0 && enemy.windup < 0.13f && distance < 44 && !encounter.actionLocked();
            if (!guard && !lastMouse && encounter.primaryCooldownRemaining() <= 0.067f && !encounter.counterReady())
                mouse = true;
            else if (!guard && !lastMouse && encounter.counterReady() && distance < 35) mouse = true;
        } else if (motion.grounded() && Math.abs(enemy.y - motion.y()) <= 10 && distance <= 20) {
            held.add(face > 0 ? Input.Keys.D : Input.Keys.A);
        } else walk(motion, enemy.x);
    }

    private boolean reloadBetweenFights(DungeonEncounter encounter) {
        if (family != 0 || !hero.equals("hero.rogue") || encounter.ammunition() == encounter.magazineCapacity()) return false;
        if (!encounter.reloading() && !encounter.actionLocked()) pressed = Input.Keys.R;
        return true;
    }

    private void goTo(PlatformMotion motion, float x, float reach) {
        if (motion.grounded() && Math.abs(motion.x() - x) <= reach) pressed = Input.Keys.F;
        else walk(motion, x);
    }

    private void climbTo(PlatformMotion motion, float x) {
        if (Math.abs(motion.x() - x) < 14) held.add(Input.Keys.W);
        else walk(motion, x);
    }

    private void dropToGround(PlatformMotion motion) {
        if (motion.grounded()) {
            held.add(Input.Keys.S);
            pressed = Input.Keys.SPACE;
        }
    }

    private void fightChapter(PlatformSession session, int slot) {
        if (!"hero.rogue".equals(hero)) {
            fightNative(session, slot);
            return;
        }
        DungeonEncounter encounter = session.encounter();
        DungeonEncounter.Rat enemy = encounter.rats()[slot];
        PlatformMotion motion = session.motion();
        float delta = enemy.x - motion.x();
        int facing = delta >= 0 ? 1 : -1;
        if (enemy.windup > 0 && !enemy.attack.blockable && enemy.windup < (enemy.boss() ? 0.43f : 0.6f)) {
            if (enemy.attack.hits(motion.x() - enemy.zoneX, motion.y() - enemy.zoneY, enemy.aimX, enemy.aimY)) {
                held.add(facing > 0 ? Input.Keys.A : Input.Keys.D);
                if (enemy.windup < 0.13f) pressed = Input.Keys.SHIFT_LEFT;
            }
            return;
        }
        if (encounter.ammunition() < 2) {
            if (!encounter.reloading() && !encounter.actionLocked()) {
                if (Math.abs(delta) < 85 && motion.x() > 130 && motion.x() < 1400) {
                    held.add(facing > 0 ? Input.Keys.A : Input.Keys.D);
                    if (enemy.windup > 0 && enemy.windup < 0.12f) pressed = Input.Keys.SHIFT_LEFT;
                } else pressed = Input.Keys.R;
            }
            return;
        }
        if (enemy.windup > 0 && enemy.attack.hits(motion.x() - enemy.zoneX, motion.y() - enemy.zoneY, enemy.aimX, enemy.aimY)) {
            if (enemy.attack.blockable && enemy.windup < 0.12f && motion.facing() == facing && !encounter.actionLocked()) {
                guard = true;
                return;
            }
        }
        if (encounter.health() * 2 < encounter.maxHealth() && (enemy.recovery > 0.38f || Math.abs(delta) > 100)
            && session.rpg().canUseConsumable("health_potion") && !encounter.actionLocked()) {
            pressed = Input.Keys.NUM_1;
            return;
        }
        if (encounter.ammunition() >= 2 && Math.abs(delta) < 131 && motion.facing() == facing && motion.grounded()) {
            if (!lastMouse && !encounter.reloading() && encounter.primaryCooldownRemaining() <= 0.06f) mouse = true;
        } else fight(session, slot);
    }

    private void fightNative(PlatformSession session, int slot) {
        DungeonEncounter encounter = session.encounter();
        DungeonEncounter.Rat enemy = encounter.rats()[slot];
        PlatformMotion motion = session.motion();
        float delta = enemy.x - motion.x(), distance = Math.abs(delta);
        int forward = delta >= 0 ? Input.Keys.D : Input.Keys.A;
        boolean facing = motion.facing() == (delta >= 0 ? 1 : -1);
        boolean ranged = "hero.gadgeteer".equals(hero);
        ClassActions skills = session.combat().skills();
        boolean ready = !encounter.actionLocked() && skills.casting() == null && !session.dodge().active();
        DungeonEncounter.Rat threat = imminentAttack(encounter, motion);
        if (threat != null) {
            if (!threat.attack.blockable && threat.attack.shape == EnemyAttack.Shape.LANE
                && motion.grounded() && !session.dodge().active() && threat.windup >= 0.09f) {
                pressed = Input.Keys.SPACE;
                return;
            }
            if (ready && "earth_rune".equals(session.rpg().activeRune()) && session.rpg().runeReady()) {
                pressed = Input.Keys.NUM_3;
                return;
            }
            int side = threat.zoneX >= motion.x() ? 1 : -1;
            if (threat.attack.blockable && motion.facing() == side) {
                guard = ready && threat.windup < 0.125f;
            } else {
                held.add(side > 0 ? Input.Keys.A : Input.Keys.D);
                if (threat.windup < 0.13f) pressed = Input.Keys.SHIFT_LEFT;
            }
            return;
        }
        if (ready && encounter.health() + 35 <= encounter.maxHealth() && session.rpg().canUseConsumable("health_potion")) {
            pressed = Input.Keys.NUM_1;
            return;
        }
        // Chừa khoảng cho quái tiến/lùi giữa lúc nhấn và lúc bình chạm mục tiêu.
        float range = ranged && !encounter.counterReady() ? 78 : 37;
        if (!motion.grounded() || !facing || distance > range) {
            if (!facing && distance <= range) held.add(forward);
            else walk(motion, enemy.x);
            return;
        }
        if (!ready || enemy.windup > 0 && enemy.windup < 0.34f) return;
        ClassSkill[] actions = skills.definitions();
        for (int i = actions.length - 1; i >= 0; i--) {
            ClassSkill skill = actions[i];
            if (skill.action == ClassSkill.Action.MIST && !session.currentScene().startsWith("mine_")
                && !session.currentScene().startsWith("last_forge_")
                && !"ember_core_arena".equals(session.currentScene())) continue;
            if (skill.action == ClassSkill.Action.MINE && distance > 52) continue;
            if (skill.unlockLevel <= session.progression().current().number && skills.cooldown(i) <= 0
                && skills.ember() >= skill.ember && session.dodge().stamina() >= skill.stamina && encounter.canUse(skill)) {
                pressed = i == 0 ? Input.Keys.Q : Input.Keys.E;
                return;
            }
        }
        if (!lastMouse && encounter.primaryCooldownRemaining() <= 0.06f) mouse = true;
    }

    private DungeonEncounter.Rat imminentAttack(DungeonEncounter encounter, PlatformMotion motion) {
        DungeonEncounter.Rat threat = null;
        float remaining = 0.24f;
        for (DungeonEncounter.Rat enemy : encounter.rats()) {
            if (enemy.hp > 0 && enemy.windup > 0 && enemy.windup < remaining && enemy.attack != null
                && enemy.attack.hits(motion.x() - enemy.zoneX, motion.y() - enemy.zoneY, enemy.aimX, enemy.aimY)) {
                threat = enemy;
                remaining = enemy.windup;
            }
        }
        return threat;
    }

    private void playChapter(PlatformSession session) {
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        ChapterStep previous = chapterStep;
        switch (chapterStep) {
            case HALL_ENTRANCE -> {
                if ("holding_hall".equals(session.currentScene())) chapterStep = secret ? ChapterStep.SECRET_LEVER : ChapterStep.HALL_GUARD;
                else goTo(motion, 1168, 20);
            }
            case SECRET_LEVER -> {
                if (session.hasFlag("secret_lever_active")) chapterStep = ChapterStep.HALL_GUARD;
                else goTo(motion, 499, 37);
            }
            case HALL_GUARD -> {
                if (encounter.rats()[0].hp == 0) chapterStep = ChapterStep.MID_LADDER;
                else fightChapter(session, 0);
            }
            case MID_LADDER -> {
                if (motion.y() == 410 && motion.grounded()) chapterStep = ChapterStep.HALL_RAT;
                else if (!reloadBetweenFights(encounter)) climbTo(motion, 490);
            }
            case HALL_RAT -> {
                if (encounter.rats()[1].hp == 0) chapterStep = secret ? ChapterStep.UPPER_LADDER : ChapterStep.HALL_GROUND;
                else fightChapter(session, 1);
            }
            case UPPER_LADDER -> {
                if (motion.y() == 210 && motion.grounded()) chapterStep = ChapterStep.SECRET_ENTRANCE;
                else climbTo(motion, 720);
            }
            case SECRET_ENTRANCE -> {
                if ("secret_vault".equals(session.currentScene())) chapterStep = ChapterStep.BLUEPRINT;
                else goTo(motion, 832, 20);
            }
            case BLUEPRINT -> {
                if (session.hasFlag("blueprint_collected")) chapterStep = ChapterStep.CREST;
                else goTo(motion, 640, 42);
            }
            case CREST -> {
                if (session.hasFlag("crest_collected")) chapterStep = ChapterStep.SECRET_EXIT;
                else goTo(motion, 781, 42);
            }
            case SECRET_EXIT -> {
                if ("holding_hall".equals(session.currentScene())) chapterStep = ChapterStep.HALL_GROUND;
                else if (Math.abs(motion.x() - 65) <= 22 && motion.y() < 610) dropToGround(motion);
                else goTo(motion, 65, 20);
            }
            case HALL_GROUND -> {
                if (motion.y() == 610 && motion.grounded()) chapterStep = ChapterStep.KEY;
                else dropToGround(motion);
            }
            case KEY -> {
                if (session.hasFlag("hall_clear_and_key")) chapterStep = ChapterStep.ARENA;
                else goTo(motion, 1336, 46);
            }
            case ARENA -> {
                if ("jailer_arena".equals(session.currentScene())) {
                    if (encounter.rats()[0].hp != 330) throw new AssertionError("Cai Ngục phải bắt đầu đủ 330 HP");
                    chapterStep = ChapterStep.JAILER;
                } else if (!reloadBetweenFights(encounter)) goTo(motion, 1596, 20);
            }
            case JAILER -> {
                if (encounter.cleared()) chapterStep = ChapterStep.EMBER;
                else fightChapter(session, 0);
            }
            case EMBER -> {
                if (session.hasFlag("jailer_defeated_and_ember_collected")) chapterStep = ChapterStep.RETURN;
                else goTo(motion, 1120, 44);
            }
            case RETURN -> {
                if ("MEMORY".equals(screen())) pressed = Input.Keys.SPACE;
                else if ("camp".equals(session.currentScene())) {
                    if (session.progression().experience() != (secret ? 382 : 337)) throw new AssertionError("XP Chương I không khớp");
                    chapterStep = ChapterStep.REST;
                } else goTo(motion, 1471, 22);
            }
            case REST -> {
                if (encounter.health() == encounter.maxHealth()) chapterStep = ChapterStep.BOARD;
                else goTo(motion, 949, 18);
            }
            case BOARD -> {
                if ("BOUNTIES".equals(screen())) chapterStep = ChapterStep.CONTRACT;
                else goTo(motion, 1008, 16);
            }
            case CONTRACT -> {
                if ("BOUNTY_VARIANTS".equals(screen())) chapterStep = ChapterStep.VARIANT;
                else pressed = Input.Keys.ENTER;
            }
            case VARIANT -> {
                if ("holding_hall".equals(session.currentScene())) chapterStep = ChapterStep.WAVES;
                else pressed = Input.Keys.ENTER;
            }
            case WAVES -> {
                if ("BOUNTY_RESULT".equals(screen())) {
                    int expected = secret ? 594 : 549;
                    if (session.progression().experience() != expected || !session.meetsGateRequirement("forest_entry", null)
                        || session.hasFlag("blueprint_collected") != secret) throw new AssertionError("Kiểm tra cổng cấp 5");
                    capture("bounty-result");
                    System.out.printf("PASS Chương I và hợp đồng bằng input, secret=%s, HP=%d, XP=%d%n",
                        secret, encounter.health(), expected);
                    Gdx.app.exit();
                } else {
                    for (int i = 0; i < encounter.rats().length; i++) {
                        if (encounter.rats()[i].hp == 0) continue;
                        fightChapter(session, i);
                        break;
                    }
                }
            }
        }
        if (previous != chapterStep || tick % 240 == 0 || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            System.out.printf("CHAPTER %d %s %s x=%.1f y=%.1f HP=%d XP=%d%n", tick, chapterStep, session.currentScene(),
                motion.x(), motion.y(), encounter.health(), session.progression().experience());
            for (DungeonEncounter.Rat opponent : encounter.rats()) {
                if (opponent.hp <= 0) continue;
                System.out.printf("CHAPTER_TARGET %s x=%.1f y=%.1f HP=%d windup=%.2f ammo=%d/%d reload=%s%n",
                    opponent.assetId, opponent.x, opponent.y, opponent.hp, opponent.windup, encounter.ammunition(),
                    encounter.magazineCapacity(), encounter.reloading());
            }
        }
        lastHp = encounter.health();
        lastXp = session.progression().experience();
    }

    private void floorAction(PlatformMotion motion, float targetX, float targetY) {
        if (motion.y() == targetY && motion.grounded()) {
            goTo(motion, targetX, 25);
        } else moveToFloor(motion, targetY);
    }

    private void moveToFloor(PlatformMotion motion, float targetY) {
        if (motion.y() < targetY) {
            dropToGround(motion);
        } else if (motion.climbing()) {
            held.add(Input.Keys.W);
        } else if (motion.grounded()) {
            PlatformWorld.Ladder[] ladders = (PlatformWorld.Ladder[]) ReviewBench.get(view(), "ladders");
            for (PlatformWorld.Ladder ladder : ladders) {
                if (ladder.bottom == motion.y() && ladder.top >= targetY) {
                    climbTo(motion, ladder.x);
                    return;
                }
            }
            throw new AssertionError("Không có thang từ " + motion.y() + " đến " + targetY);
        }
    }

    private void clearRoom(PlatformSession session) {
        DungeonEncounter.Rat[] enemies = session.encounter().rats();
        for (int i = 0; i < enemies.length; i++) {
            if (enemies[i].hp <= 0) continue;
            PlatformMotion motion = session.motion();
            if (motion.y() != enemies[i].y || !motion.grounded()) moveToFloor(motion, enemies[i].y);
            else fightChapter(session, i);
            break;
        }
    }

    private void playForest(PlatformSession session) {
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        ForestStep previous = forestStep;
        switch (forestStep) {
            case REST, HUNT_REST -> {
                if (encounter.health() == encounter.maxHealth()) forestStep = forestStep == ForestStep.REST ? ForestStep.GUIDE : ForestStep.BOARD;
                else goTo(motion, 949, 18);
            }
            case GUIDE -> {
                if ("ROUTES".equals(screen())) forestStep = ForestStep.ENTER;
                else goTo(motion, 1578, 25);
            }
            case ENTER -> {
                if ("forest_entry".equals(session.currentScene())) forestStep = ForestStep.CLEAR_ENTRY;
                else pressed = Input.Keys.ENTER;
            }
            case CLEAR_ENTRY, CLEAR_RELAY, CLEAR_GREENHOUSE, SENTINEL -> {
                if (encounter.cleared()) forestStep = ForestStep.values()[forestStep.ordinal() + 1];
                else clearRoom(session);
            }
            case ROOTS -> {
                if (session.hasFlag("forest_entry_clear_and_roots_cleared")) forestStep = ForestStep.RELAY_GATE;
                else floorAction(motion, 1540, 610);
            }
            case RELAY_GATE -> {
                if ("forest_relay_path".equals(session.currentScene())) forestStep = ForestStep.CLEAR_RELAY;
                else floorAction(motion, 1719, 610);
            }
            case RECORD -> {
                if (session.hasFlag("relay_record_collected")) forestStep = ForestStep.RELAY;
                else floorAction(motion, 1009, 610);
            }
            case RELAY -> {
                if (session.hasFlag("relay_activated_and_path_clear")) forestStep = ForestStep.GREENHOUSE_LEVER;
                else floorAction(motion, 1269, 610);
            }
            case GREENHOUSE_LEVER -> {
                if (session.hasFlag("greenhouse_route_open")) forestStep = ForestStep.GREENHOUSE_GATE;
                else floorAction(motion, 832, 610);
            }
            case GREENHOUSE_GATE -> {
                if ("forest_glasshouse".equals(session.currentScene())) forestStep = ForestStep.CLEAR_GREENHOUSE;
                else floorAction(motion, 832, 210);
            }
            case GREENHOUSE_RELAY -> {
                if (session.hasFlag("glasshouse_relay_active")) forestStep = ForestStep.EARTH;
                else floorAction(motion, 948, 610);
            }
            case EARTH -> {
                if (session.hasFlag("glasshouse_rune_collected")) forestStep = ForestStep.SPRING;
                else floorAction(motion, 1006, 610);
            }
            case SPRING -> {
                if (session.hasFlag("glasshouse_spring_collected")) forestStep = ForestStep.GREENHOUSE_EXIT;
                else floorAction(motion, 740, 410);
            }
            case GREENHOUSE_EXIT -> {
                if ("forest_relay_path".equals(session.currentScene())) forestStep = ForestStep.BOSS_GATE;
                else floorAction(motion, 65, 610);
            }
            case BOSS_GATE -> {
                if ("forest_boss".equals(session.currentScene())) {
                    if (encounter.rats()[0].hp != encounter.rats()[0].maxHealth) throw new AssertionError("Grove Sentinel phải bắt đầu đủ HP");
                    forestStep = ForestStep.SENTINEL;
                } else if (!reloadBetweenFights(encounter)) floorAction(motion, 1498, 210);
            }
            case COORDINATES -> {
                if (session.hasFlag("grove_sentinel_defeated_and_coordinates_collected")) forestStep = ForestStep.RETURN;
                else goTo(motion, 1120, 36);
            }
            case RETURN -> {
                if ("MEMORY".equals(screen())) pressed = Input.Keys.SPACE;
                else if ("camp".equals(session.currentScene())) forestStep = ForestStep.HUNT_REPAIR;
                else goTo(motion, 1471, 22);
            }
            case HUNT_REPAIR -> {
                if (repairWeapon(session)) forestStep = ForestStep.HUNT_REST;
            }
            case BOARD -> {
                if ("BOUNTIES".equals(screen())) {
                    pressed = Input.Keys.DOWN;
                    forestStep = ForestStep.CONTRACT;
                } else goTo(motion, 1008, 16);
            }
            case CONTRACT -> {
                if ("BOUNTY_VARIANTS".equals(screen())) forestStep = ForestStep.VARIANT;
                else pressed = Input.Keys.ENTER;
            }
            case VARIANT -> {
                if ("forest_relay_path".equals(session.currentScene())) forestStep = ForestStep.WAVES;
                else pressed = Input.Keys.ENTER;
            }
            case WAVES -> {
                if ("BOUNTY_RESULT".equals(screen())) {
                    if (session.meetsGateRequirement("mine_entry", null)) {
                        if (!session.hasFlag("memory_2_seen") || !session.hasFlag("relay_record_collected")
                            || session.rpg().ownedCount("earth_rune") != 1) throw new AssertionError("Thiếu vật chứng Chương II");
                        capture("forest-bounty-result");
                        System.out.printf("PASS Chương II, Nhà kính và hợp đồng bằng input. HP=%d, XP=%d%n", encounter.health(),
                            session.progression().experience());
                        Gdx.app.exit();
                    } else {
                        pressed = Input.Keys.ENTER;
                        forestStep = ForestStep.HUNT_REPAIR;
                    }
                } else clearRoom(session);
            }
        }
        if (previous != forestStep || tick % 240 == 0 || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            System.out.printf("FOREST %d %s %s x=%.1f y=%.1f HP=%d XP=%d%n", tick, forestStep, session.currentScene(),
                motion.x(), motion.y(), encounter.health(), session.progression().experience());
            if (forestStep == ForestStep.SENTINEL) {
                DungeonEncounter.Rat boss = encounter.rats()[0];
                System.out.printf("SENTINEL x=%.1f HP=%d ammo=%d/%d%n", boss.x, boss.hp, encounter.ammunition(), encounter.magazineCapacity());
            }
            if (forestStep == ForestStep.WAVES) {
                for (DungeonEncounter.Rat enemy : encounter.rats()) {
                    if (enemy.hp > 0) System.out.printf("WAVE enemy x=%.1f y=%.1f HP=%d/%d%n", enemy.x, enemy.y,
                        enemy.hp, enemy.maxHealth);
                }
            }
        }
        lastHp = encounter.health();
        lastXp = session.progression().experience();
    }

    private boolean repairWeapon(PlatformSession session) {
        if (!"FORGE".equals(screen())) {
            goTo(session.motion(), 234, 22);
            return false;
        }
        if (tick % 2 != 0) return false;
        Object forge = ReviewBench.get(game, "forge");
        if ((int) ReviewBench.get(forge, "mode") != 2) {
            pressed = Input.Keys.TAB;
            return false;
        }
        String weapon = session.rpg().equipped("weapon");
        var offers = session.rpg().forgeOffers(ForgeService.Action.REPAIR);
        int target = 0;
        while (target < offers.size() && !weapon.equals(offers.get(target).output.name)) target++;
        if (target == offers.size() || offers.get(target).before.durability == offers.get(target).before.maxDurability) {
            pressed = Input.Keys.ESCAPE;
            return true;
        }
        if (!offers.get(target).valid()) throw new AssertionError("Không thể sửa " + weapon + ": " + offers.get(target).error);
        int selected = (int) ReviewBench.get(forge, "index");
        pressed = selected == target ? Input.Keys.ENTER : selected < target ? Input.Keys.DOWN : Input.Keys.UP;
        return false;
    }

    private boolean prepareForExpedition(PlatformSession session, int count) {
        if (!"hero.rogue".equals(hero) && session.rpg().activeRune() == null && session.rpg().ownedCount("earth_rune") > 0) {
            if (!"FORGE".equals(screen())) {
                goTo(session.motion(), 234, 22);
            } else if (tick % 2 == 0) {
                Object forge = ReviewBench.get(game, "forge");
                if ((int) ReviewBench.get(forge, "mode") != 4) {
                    pressed = Input.Keys.TAB;
                } else {
                    var offers = session.rpg().forgeOffers(ForgeService.Action.SOCKET);
                    int target = 0;
                    while (target < offers.size() && !"earth_rune".equals(offers.get(target).output.name)) target++;
                    if (target == offers.size() || !offers.get(target).valid()) {
                        throw new AssertionError("Rune Đất không khảm được qua Forge");
                    }
                    int selected = (int) ReviewBench.get(forge, "index");
                    pressed = selected == target ? Input.Keys.ENTER : selected < target ? Input.Keys.DOWN : Input.Keys.UP;
                }
            }
            return false;
        }
        if ("FORGE".equals(screen())) {
            pressed = Input.Keys.ESCAPE;
            return false;
        }
        if (!"INVENTORY".equals(screen())) {
            goTo(session.motion(), 621, 22);
            return false;
        }
        if (session.rpg().ownedCount("health_potion") >= count || session.rpg().gold() < 15) {
            pressed = Input.Keys.ESCAPE;
            return true;
        }
        if (tick % 2 == 0) {
            R5InventoryView shop = (R5InventoryView) ReviewBench.get(game, "inventory");
            pressed = "health_potion".equals(shop.selectedItem()) ? Input.Keys.ENTER : Input.Keys.RIGHT;
        }
        return false;
    }

    private void playMine(PlatformSession session) {
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        MineStep previous = mineStep;
        switch (mineStep) {
            case REPAIR -> {
                if (repairWeapon(session)) mineStep = MineStep.SHOP;
            }
            case SHOP -> {
                if (prepareForExpedition(session, 6)) mineStep = session.hasFlag("furnace_overseer_defeated_and_energy_key_collected")
                    ? MineStep.HUNT_REST : MineStep.REST;
            }
            case REST, HUNT_REST -> {
                if (encounter.health() == encounter.maxHealth()) mineStep = mineStep == MineStep.REST ? MineStep.GUIDE : MineStep.BOARD;
                else goTo(motion, 949, 18);
            }
            case GUIDE -> {
                if ("ROUTES".equals(screen())) {
                    pressed = Input.Keys.DOWN;
                    mineStep = MineStep.ENTER;
                } else goTo(motion, 1578, 25);
            }
            case ENTER -> {
                if ("mine_entry".equals(session.currentScene())) mineStep = MineStep.ORE_CART;
                else pressed = Input.Keys.ENTER;
            }
            case ORE_CART -> {
                if (session.claimed("ore_cart")) mineStep = MineStep.CLEAR_ENTRY;
                else floorAction(motion, 447, 610);
            }
            case CLEAR_ENTRY, CLEAR_HALL, CLEAR_COOLING, OVERSEER -> {
                if (encounter.cleared()) mineStep = MineStep.values()[mineStep.ordinal() + 1];
                else clearRoom(session);
            }
            case ORE -> {
                if (session.claimed("ore")) mineStep = MineStep.HALL_GATE;
                else floorAction(motion, 1248, 610);
            }
            case HALL_GATE -> {
                if ("mine_pressure_hall".equals(session.currentScene())) mineStep = MineStep.CLEAR_HALL;
                else floorAction(motion, 1596, 610);
            }
            case VALVE -> {
                if (session.hasFlag("pressure_regulated_and_hall_clear")) mineStep = MineStep.MEMORY;
                else floorAction(motion, 825, 610);
            }
            case MEMORY -> {
                if (session.hasFlag("mine_memory_collected")) mineStep = MineStep.COOLING_LEVER;
                else floorAction(motion, 1060, 410);
            }
            case COOLING_LEVER -> {
                if (session.hasFlag("cooling_route_open")) mineStep = MineStep.COOLING_GATE;
                else floorAction(motion, 1011, 610);
            }
            case COOLING_GATE -> {
                if ("mine_cooling_station".equals(session.currentScene())) mineStep = MineStep.CLEAR_COOLING;
                else floorAction(motion, 1014, 210);
            }
            case COOLANT -> {
                if (session.hasFlag("coolant_flow_restored")) mineStep = MineStep.ICE;
                else floorAction(motion, 980, 610);
            }
            case ICE -> {
                if (session.claimed("ice_rune_reward")) mineStep = MineStep.REPAIR_KIT;
                else floorAction(motion, 1030, 610);
            }
            case REPAIR_KIT -> {
                if (session.claimed("repair_reward")) mineStep = MineStep.COOLING_EXIT;
                else floorAction(motion, 680, 410);
            }
            case COOLING_EXIT -> {
                if ("mine_pressure_hall".equals(session.currentScene())) mineStep = MineStep.BOSS_GATE;
                else floorAction(motion, 65, 610);
            }
            case BOSS_GATE -> {
                if ("mine_boss".equals(session.currentScene())) {
                    if (encounter.rats()[0].hp != 700) throw new AssertionError("Giám quản phải bắt đầu với 700 HP");
                    mineStep = MineStep.OVERSEER;
                } else if (!reloadBetweenFights(encounter)) floorAction(motion, 1718, 210);
            }
            case ENERGY_KEY -> {
                if (session.hasFlag("furnace_overseer_defeated_and_energy_key_collected")) mineStep = MineStep.RECORD;
                else goTo(motion, 1110, 23);
            }
            case RECORD -> {
                if ("MEMORY".equals(screen())) pressed = Input.Keys.SPACE;
                else if (session.claimed("mine_record")) mineStep = MineStep.RETURN;
                else goTo(motion, 1240, 24);
            }
            case RETURN -> {
                if ("camp".equals(session.currentScene())) {
                    if (!session.hasFlag("memory_3_seen") || !session.hasFlag("mine_memory_collected")
                        || session.rpg().ownedCount("furnace_forge_seal") != 1 || session.rpg().ownedCount("ice_rune") != 1
                        || session.rpg().ownedCount("mine_record") != 1) throw new AssertionError("Thiếu thưởng hoặc vật chứng Chương III");
                    mineStep = MineStep.REPAIR;
                } else goTo(motion, 1471, 22);
            }
            case BOARD -> {
                if ("BOUNTIES".equals(screen())) mineStep = MineStep.CONTRACT;
                else goTo(motion, 1008, 16);
            }
            case CONTRACT -> {
                if ("BOUNTY_VARIANTS".equals(screen())) mineStep = MineStep.VARIANT;
                else if (tick % 2 == 0) pressed = (int) ReviewBench.get(game, "selection") < 2 ? Input.Keys.DOWN : Input.Keys.ENTER;
            }
            case VARIANT -> {
                if ("mine_pressure_hall".equals(session.currentScene())) {
                    bountyXp = session.progression().experience();
                    mineStep = MineStep.WAVES;
                } else pressed = Input.Keys.ENTER;
            }
            case WAVES -> {
                if ("BOUNTY_RESULT".equals(screen())) {
                    int xp = session.progression().experience();
                    if (xp - bountyXp != 427) throw new AssertionError("Sai thưởng EXP hợp đồng Mỏ Tro Đỏ: " + (xp - bountyXp));
                    mineBounties++;
                    if (session.meetsGateRequirement("city_street", null)) {
                        capture("mine-bounty-result");
                        System.out.printf("PASS Chương III theo input. XP=%d→%d, hợp đồng=%d, trước lượt cuối=%d, cấp=%d%n",
                            mineEntryXp, xp, mineBounties, bountyXp, session.progression().current().number);
                        Gdx.app.exit();
                    } else {
                        pressed = Input.Keys.ENTER;
                        mineStep = MineStep.REPAIR;
                    }
                } else clearRoom(session);
            }
        }
        if (previous != mineStep || tick % 240 == 0 || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            System.out.printf("MINE %d %s %s x=%.1f y=%.1f HP=%d XP=%d%n", tick, mineStep, session.currentScene(),
                motion.x(), motion.y(), encounter.health(), session.progression().experience());
            if (mineStep == MineStep.OVERSEER) {
                DungeonEncounter.Rat boss = encounter.rats()[0];
                System.out.printf("OVERSEER x=%.1f HP=%d ammo=%d/%d%n", boss.x, boss.hp, encounter.ammunition(), encounter.magazineCapacity());
            }
        }
        lastHp = encounter.health();
        lastXp = session.progression().experience();
    }

    private void playCity(PlatformSession session) {
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        CityStep previous = cityStep;
        switch (cityStep) {
            case REPAIR -> {
                if (repairWeapon(session)) cityStep = CityStep.SHOP;
            }
            case SHOP -> {
                if (prepareForExpedition(session, 6)) cityStep = session.hasFlag("smith_identity_revealed")
                    ? CityStep.HUNT_REST : CityStep.REST;
            }
            case REST, HUNT_REST -> {
                if (encounter.health() == encounter.maxHealth()) cityStep = cityStep == CityStep.REST ? CityStep.ARCHIVIST : CityStep.BOARD;
                else goTo(motion, 949, 18);
            }
            case ARCHIVIST -> {
                if ("ROUTES".equals(screen())) cityStep = CityStep.ENTER;
                else goTo(motion, 1164, 24);
            }
            case ENTER -> {
                if ("city_street".equals(session.currentScene())) cityStep = CityStep.CLEAR_STREET;
                else pressed = Input.Keys.ENTER;
            }
            case CLEAR_STREET, CLEAR_WORKSHOP, CLEAR_ARCHIVE -> {
                if (encounter.cleared()) cityStep = CityStep.values()[cityStep.ordinal() + 1];
                else clearRoom(session);
            }
            case RECORD -> {
                if (session.hasFlag("city_record_collected")) cityStep = CityStep.WORKSHOP_GATE;
                else floorAction(motion, 870, 610);
            }
            case WORKSHOP_GATE -> {
                if ("city_workshop".equals(session.currentScene())) cityStep = CityStep.CLEAR_WORKSHOP;
                else floorAction(motion, 1781, 610);
            }
            case TERMINAL -> {
                if (session.hasFlag("city_workshop_clear_and_console_active")) cityStep = CityStep.ARCHIVE_GATE;
                else floorAction(motion, 664, 410);
            }
            case ARCHIVE_GATE -> {
                if ("memory_archive".equals(session.currentScene())) cityStep = CityStep.CLEAR_ARCHIVE;
                else floorAction(motion, 1258, 210);
            }
            case POD -> {
                if (session.hasFlag("memory_pod_active")) cityStep = CityStep.CONSOLE;
                else floorAction(motion, 319, 610);
            }
            case CONSOLE -> {
                if (session.hasFlag("memory_console_decoded")) cityStep = CityStep.PROJECTOR;
                else floorAction(motion, 704, 410);
            }
            case PROJECTOR -> {
                if (session.hasFlag("memory_projector_active")) cityStep = CityStep.REVEAL;
                else floorAction(motion, 1109, 610);
            }
            case REVEAL -> {
                if ("MEMORY".equals(screen())) {
                    capture("city-revelation");
                    pressed = Input.Keys.SPACE;
                } else if (session.hasFlag("smith_identity_revealed")) cityStep = CityStep.RETURN;
            }
            case RETURN -> {
                if ("camp".equals(session.currentScene())) cityStep = CityStep.REPAIR;
                else floorAction(motion, 1343, 610);
            }
            case BOARD -> {
                if ("BOUNTIES".equals(screen())) cityStep = CityStep.CONTRACT;
                else goTo(motion, 1008, 16);
            }
            case CONTRACT -> {
                if ("BOUNTY_VARIANTS".equals(screen())) cityStep = CityStep.VARIANT;
                else if (tick % 2 == 0) pressed = (int) ReviewBench.get(game, "selection") < 3 ? Input.Keys.DOWN : Input.Keys.ENTER;
            }
            case VARIANT -> {
                if ("city_workshop".equals(session.currentScene())) {
                    bountyXp = session.progression().experience();
                    cityStep = CityStep.WAVES;
                } else if (tick % 2 == 0) {
                    pressed = (int) ReviewBench.get(game, "selection") < cityBounties % 2 ? Input.Keys.DOWN : Input.Keys.ENTER;
                }
            }
            case WAVES -> {
                if ("BOUNTY_RESULT".equals(screen())) {
                    int xp = session.progression().experience();
                    if (xp - bountyXp != 540) throw new AssertionError("Sai thưởng EXP hợp đồng Kho Lưu Trữ: " + (xp - bountyXp));
                    cityBounties++;
                    if (session.meetsGateRequirement("last_forge_entry", null)) {
                        if (!session.hasFlag("city_record_collected") || session.rpg().ownedCount("memory_crystal") != 1) {
                            throw new AssertionError("Thiếu vật chứng hoặc thưởng Chương IV");
                        }
                        capture("city-bounty-result");
                        System.out.printf("PASS Chương IV theo input. XP=%d, hợp đồng=%d, trước lượt cuối=%d, cấp=%d%n",
                            xp, cityBounties, bountyXp, session.progression().current().number);
                        Gdx.app.exit();
                    } else {
                        pressed = Input.Keys.ENTER;
                        cityStep = CityStep.REPAIR;
                    }
                } else clearRoom(session);
            }
        }
        if (previous != cityStep || tick % 240 == 0 || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            System.out.printf("CITY %d %s %s x=%.1f y=%.1f HP=%d XP=%d%n", tick, cityStep, session.currentScene(),
                motion.x(), motion.y(), encounter.health(), session.progression().experience());
        }
        lastHp = encounter.health();
        lastXp = session.progression().experience();
    }

    private void playFinalForge(PlatformSession session) {
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        ForgeStep previous = forgeStep;
        switch (forgeStep) {
            case REPAIR -> { if (repairWeapon(session)) forgeStep = ForgeStep.SHOP; }
            case SHOP -> {
                if (prepareForExpedition(session, 6)) forgeStep = ForgeStep.REST;
            }
            case REST -> {
                if (encounter.health() == encounter.maxHealth()) {
                    forgeStep = session.hasFlag("defense_clear_and_relay_disabled") && !session.meetsGateRequirement("ember_core_arena", null)
                        ? ForgeStep.BOARD : ForgeStep.ARCHIVIST;
                } else goTo(motion, 949, 18);
            }
            case ARCHIVIST -> {
                if ("ROUTES".equals(screen())) {
                    pressed = Input.Keys.DOWN;
                    forgeStep = ForgeStep.ENTER;
                } else goTo(motion, 1164, 24);
            }
            case ENTER -> {
                if ("last_forge_entry".equals(session.currentScene())) {
                    forgeStep = session.hasFlag("defense_clear_and_relay_disabled") ? ForgeStep.DEFENSE_GATE : ForgeStep.CLEAR_ENTRY;
                } else pressed = Input.Keys.ENTER;
            }
            case CLEAR_ENTRY, CLEAR_DEFENSE -> {
                if (encounter.cleared()) forgeStep = ForgeStep.values()[forgeStep.ordinal() + 1];
                else clearRoom(session);
            }
            case LOG -> {
                if (session.claimed("final_log")) forgeStep = ForgeStep.VALVE;
                else floorAction(motion, 837, 410);
            }
            case VALVE -> {
                if (session.hasFlag("last_forge_entry_clear_and_approach_unlocked")) forgeStep = ForgeStep.DEFENSE_GATE;
                else floorAction(motion, 1300, 610);
            }
            case DEFENSE_GATE -> {
                if ("last_forge_defense".equals(session.currentScene())) {
                    forgeStep = session.hasFlag("defense_clear_and_relay_disabled") ? ForgeStep.GUARDIAN_GATE : ForgeStep.CLEAR_DEFENSE;
                } else floorAction(motion, 1596, 610);
            }
            case RELAY -> {
                if (session.hasFlag("defense_clear_and_relay_disabled")) {
                    forgeStep = session.meetsGateRequirement("ember_core_arena", null) ? ForgeStep.GUARDIAN_GATE : ForgeStep.RETURN_TO_ENTRY;
                } else floorAction(motion, 1620, 610);
            }
            case RETURN_TO_ENTRY -> {
                if ("last_forge_entry".equals(session.currentScene())) forgeStep = ForgeStep.RETURN_TO_CAMP;
                else floorAction(motion, 78, 610);
            }
            case RETURN_TO_CAMP -> {
                if ("camp".equals(session.currentScene())) forgeStep = ForgeStep.REPAIR;
                else floorAction(motion, 68, 610);
            }
            case BOARD -> {
                if ("BOUNTIES".equals(screen())) forgeStep = ForgeStep.CONTRACT;
                else goTo(motion, 1008, 16);
            }
            case CONTRACT -> {
                if ("BOUNTY_VARIANTS".equals(screen())) forgeStep = ForgeStep.VARIANT;
                else if (tick % 2 == 0) pressed = (int) ReviewBench.get(game, "selection") < 4 ? Input.Keys.DOWN : Input.Keys.ENTER;
            }
            case VARIANT -> {
                if ("last_forge_defense".equals(session.currentScene())) {
                    bountyXp = session.progression().experience();
                    forgeStep = ForgeStep.WAVES;
                } else if (tick % 2 == 0) {
                    pressed = (int) ReviewBench.get(game, "selection") < forgeBounties % 2 ? Input.Keys.DOWN : Input.Keys.ENTER;
                }
            }
            case WAVES -> {
                if ("BOUNTY_RESULT".equals(screen())) {
                    int xp = session.progression().experience();
                    if (xp - bountyXp != 635) throw new AssertionError("Sai thưởng EXP hợp đồng Lò Rèn: " + (xp - bountyXp));
                    forgeBounties++;
                    pressed = Input.Keys.ENTER;
                    forgeStep = ForgeStep.REPAIR;
                } else clearRoom(session);
            }
            case GUARDIAN_GATE -> {
                if ("ember_core_arena".equals(session.currentScene())) {
                    if (encounter.rats()[0].hp != 1050) throw new AssertionError("Người Gác phải đủ 1.050 HP");
                    forgeStep = ForgeStep.GUARDIAN;
                } else if (!reloadBetweenFights(encounter)) floorAction(motion, 1738, 210);
            }
            case GUARDIAN -> {
                if ("MEMORY".equals(screen())) pressed = Input.Keys.SPACE;
                else if (encounter.cleared()) forgeStep = ForgeStep.DECISION;
                else fightChapter(session, 0);
            }
            case DECISION -> {
                if ("ENDINGS".equals(screen())) {
                    new DesktopSaveStore(Paths.get(output, "before-ending.json")).write(routeSave.read());
                    forgeStep = ForgeStep.CHOOSE;
                } else goTo(motion, 768, 22);
            }
            case CHOOSE -> {
                if ("CONFIRM_ENDING".equals(screen())) forgeStep = ForgeStep.CONFIRM;
                else if (tick % 2 == 0) pressed = (int) ReviewBench.get(game, "selection") < endingIndex
                    ? Input.Keys.DOWN : Input.Keys.ENTER;
            }
            case CONFIRM -> {
                if ("EPILOGUE".equals(screen())) forgeStep = ForgeStep.EPILOGUE;
                else if (tick % 2 == 0) pressed = (int) ReviewBench.get(game, "selection") == 0 ? Input.Keys.DOWN : Input.Keys.ENTER;
            }
            case EPILOGUE -> {
                capture(ENDINGS[endingIndex]);
                pressed = Input.Keys.SPACE;
                forgeStep = ForgeStep.CREDITS;
            }
            case CREDITS -> {
                if ("CREDITS".equals(screen())) {
                    pressed = Input.Keys.ENTER;
                    forgeStep = ForgeStep.FINISH;
                }
            }
            case FINISH -> {
                String ending = ENDINGS[endingIndex];
                if (!"MENU".equals(screen()) || !"camp".equals(session.currentScene()) || !session.hasFlag("ending_" + ending)) {
                    throw new AssertionError("Chưa hoàn thành " + ending + " và lưu ở Trại");
                }
                System.out.printf("PASS Chương V theo input. XP=%d, hợp đồng=%d, Người Gác 1050 HP, ending=%s%n",
                    session.progression().experience(), forgeBounties, ending);
                Gdx.app.exit();
            }
        }
        if (previous != forgeStep || tick % 240 == 0 || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            System.out.printf("FORGE %d %s %s x=%.1f y=%.1f HP=%d XP=%d%n", tick, forgeStep, session.currentScene(),
                motion.x(), motion.y(), encounter.health(), session.progression().experience());
            if (forgeStep == ForgeStep.GUARDIAN) {
                DungeonEncounter.Rat boss = encounter.rats()[0];
                System.out.printf("GUARDIAN x=%.1f HP=%d phase=%s ammo=%d/%d%n", boss.x, boss.hp, ReviewBench.get(boss, "phase"),
                    encounter.ammunition(), encounter.magazineCapacity());
            }
        }
        lastHp = encounter.health();
        lastXp = session.progression().experience();
    }

    @Override public void render() {
        held.clear();
        pressed = -1;
        lastMouse = mouse;
        mouse = guard = false;
        PlatformSession session = (PlatformSession) ReviewBench.get(view(), "session");
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        int oldStage = stage;
        if ("COMPANION".equals(screen())) {
            int ordinaryInteraction = ((com.badlogic.gdx.utils.JsonValue) ReviewBench.get(game, "companion")).require("choices").size;
            pressed = (int) ReviewBench.get(game, "selection") < ordinaryInteraction ? Input.Keys.DOWN : Input.Keys.ENTER;
            game.render();
            return;
        }
        if (family != 0 && tick < 7) {
            selectSharedWeapon();
            return;
        }
        if (family != 0 && tick == 7 && (int) ReviewBench.get(view(), "family") != family)
            throw new AssertionError("Developer Menu chưa chọn đúng họ vũ khí");
        if (mine) {
            if (encounter.health() <= 0 || tick++ > 36_000) throw new AssertionError("Mỏ Tro Đỏ dừng tại " + mineStep);
            playMine(session);
            game.render();
            return;
        }
        if (city) {
            if (encounter.health() <= 0 || tick++ > 54_000) throw new AssertionError("Thành phố dừng tại " + cityStep);
            playCity(session);
            game.render();
            return;
        }
        if (finalForge) {
            if (encounter.health() <= 0 || tick++ > 72_000) throw new AssertionError("Lò Rèn Cuối dừng tại " + forgeStep);
            playFinalForge(session);
            game.render();
            return;
        }
        if (resumeSave != null) {
            if (encounter.health() <= 0 || tick++ > 27_000) throw new AssertionError("Rừng dừng tại " + forestStep);
            playForest(session);
            game.render();
            return;
        }
        if (encounter.health() <= 0 || tick++ > (chapter ? 22_000 : 4300)) throw new AssertionError("stage=" + stage + "/" + chapterStep + " x=" + motion.x()
            + " y=" + motion.y() + " hp=" + encounter.health() + " xp=" + session.progression().experience());
        if (chapter && stage == 8) {
            playChapter(session);
            game.render();
            return;
        }
        switch (stage) {
            case 0 -> {
                if (session.questStarted()) stage++;
                else if (Math.abs(motion.x() - 387) < 53 && motion.grounded()) pressed = Input.Keys.F;
                else walk(motion, 387);
            }
            case 1 -> {
                if (session.currentScene().equals("dungeon_entry")) stage++;
                else if (Math.abs(motion.x() - 1734) < 20 && motion.grounded()) pressed = Input.Keys.F;
                else walk(motion, 1734);
            }
            case 2 -> {
                if (encounter.rats()[0].hp == 0) stage++;
                else fight(session, 0);
            }
            case 3 -> {
                if (reloadBetweenFights(encounter)) break;
                if (session.journalCollected()) stage++;
                else if (Math.abs(motion.x() - 817) < 50 && motion.grounded()) pressed = Input.Keys.F;
                else walk(motion, 817);
            }
            case 4 -> {
                if (motion.y() == 410 && motion.grounded()) stage++;
                else if (Math.abs(motion.x() - 445) < 14) held.add(Input.Keys.W);
                else walk(motion, 445);
            }
            case 5 -> {
                if (encounter.rats()[1].hp == 0) stage++;
                else fight(session, 1);
            }
            case 6 -> {
                if (reloadBetweenFights(encounter)) break;
                if (motion.y() == 210 && motion.grounded()) stage++;
                else if (Math.abs(motion.x() - 590) < 14) held.add(Input.Keys.W);
                else walk(motion, 590);
            }
            case 7 -> {
                if (encounter.rats()[2].hp == 0) stage++;
                else fight(session, 2);
            }
            case 8 -> {
                if (session.currentScene().equals("camp")) stage++;
                else if (Math.abs(motion.x() - 65) < 22 && motion.grounded() && motion.y() == 610) pressed = Input.Keys.F;
                else walk(motion, 65);
            }
            case 9 -> {
                if (Math.abs(motion.x() - 960) > 38) {
                    walk(motion, 960);
                    break;
                }
                ammoBeforeRest = encounter.ammunition();
                healthBeforeRest = encounter.health();
                pressed = Input.Keys.F;
                stage++;
            }
            case 10 -> {
                if (!session.hasFlag("entry_clear") || session.progression().experience() != 54
                    || session.progression().rewardedSources().length != 3 || !session.journalCollected())
                    throw new AssertionError("Progression after returning to camp");
                if (!session.tutorial().done(Lesson.MOVE) || !session.tutorial().done(Lesson.ATTACK)
                    || !session.tutorial().done(Lesson.CLIMB))
                    throw new AssertionError("Route should record movement, attack and climbing");
                if (encounter.health() != encounter.maxHealth() || encounter.ammunition() != ammoBeforeRest)
                    throw new AssertionError("Campfire should restore HP and keep ammunition");
                capture("campfire");
                System.out.printf("PASS %s family=%d complete slice HP=%d->%d XP=%d tutorial=%d%n", hero, family, healthBeforeRest, encounter.health(),
                    session.progression().experience(), session.tutorial().snapshot());
                Gdx.app.exit();
                return;
            }
        }
        if (tick % 180 == 0 || oldStage != stage || encounter.health() != lastHp || session.progression().experience() != lastXp) {
            if (stage == 2 || stage == 5 || stage == 7) System.out.printf("FIGHT targetX=%.2f targetHP=%d face=%d ammo=%d reload=%s%n",
                encounter.rats()[stage == 2 ? 0 : stage == 5 ? 1 : 2].x, encounter.rats()[stage == 2 ? 0 : stage == 5 ? 1 : 2].hp, motion.facing(), encounter.ammunition(), encounter.reloading());
            lastHp = encounter.health();
            lastXp = session.progression().experience();
            System.out.printf("STATE %d stage=%d x=%.2f y=%.2f hp=%d xp=%d%n", tick, stage, motion.x(), motion.y(), lastHp, lastXp);
        }
        if (tick == (family == 0 ? 1 : 8)) capture("camp-hud");
        if (oldStage == 7 && stage == 8) capture("clear");
        game.render();
        if (!capturedDamage && stage == 2 && ((PlatformSession) ReviewBench.get(view(), "session")).enemyDamage(0) > 0) {
            capturedDamage = true;
            capture("damage");
        }
    }

    private void selectSharedWeapon() {
        if (tick == 0 || tick == 6) pressed = Input.Keys.F8;
        else if (tick == 1) pressed = Input.Keys.DOWN;
        else if (tick == 2 || tick == 4 && family == 2) pressed = Input.Keys.ENTER;
        game.render();
        tick++;
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.local(output + "/" + name + ".png"), image, -1, true); }
        finally { image.dispose(); }
    }
}
