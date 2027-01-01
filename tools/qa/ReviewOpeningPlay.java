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
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.scene.PlatformerView;
import gearsmith.game.platformer.PlatformMotion;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

/** Replay điều khiển với chỉ số khởi đầu qua Trại, ba tầng Hầm và cổng về Trại. */
public final class ReviewOpeningPlay extends ApplicationAdapter {
    private final GearsmithGame game;
    private final String hero, output;
    private final int family;
    private final Set<Integer> held = new HashSet<>();
    private int pressed = -1, jump, stage, tick, lastHp, lastXp, ammoBeforeRest, healthBeforeRest;
    private boolean mouse, lastMouse, guard;
    private boolean capturedDamage;

    private ReviewOpeningPlay(String hero, String output, int family) {
        this.hero = hero;
        this.output = output;
        this.family = family;
        game = GearsmithGame.platformerPreview(family != 0);
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        int width = args.length > 2 ? Integer.parseInt(args[2]) : 960;
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(0);
        config.useVsync(false);
        config.setPreferencesConfig(args[1] + "/prefs/", Files.FileType.Local);
        int family = args.length > 3 ? Integer.parseInt(args[3]) : 0;
        if (family < 0 || family > 2) throw new IllegalArgumentException("Họ vũ khí phải từ 0 đến 2");
        new Lwjgl3Application(new ReviewOpeningPlay(args[0], args[1], family), config);
    }

    private PlatformerView view() { return (PlatformerView) ReviewBench.get(game, "platformerRoom"); }

    @Override public void create() {
        game.create();
        view().selectHero(hero);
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
    }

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

    @Override public void render() {
        held.clear();
        pressed = -1;
        lastMouse = mouse;
        mouse = guard = false;
        PlatformSession session = (PlatformSession) ReviewBench.get(view(), "session");
        PlatformMotion motion = session.motion();
        DungeonEncounter encounter = session.encounter();
        int oldStage = stage;
        if (family != 0 && tick < 7) {
            selectSharedWeapon();
            return;
        }
        if (family != 0 && tick == 7 && (int) ReviewBench.get(view(), "family") != family)
            throw new AssertionError("Developer Menu chưa chọn đúng họ vũ khí");
        if (encounter.health() <= 0 || tick++ > 4300) throw new AssertionError("stage=" + stage + " x=" + motion.x()
            + " y=" + motion.y() + " hp=" + encounter.health() + " xp=" + session.progression().experience());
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
