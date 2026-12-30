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
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;

/** Playback input thật qua adapter LWJGL3, với save và thiết lập riêng. */
public final class R521DesktopSmoke extends ApplicationAdapter {
    private final GearsmithGame game;
    private final int hero, weapon;
    private final String output;
    private final boolean record, enemyPreview, directPreview, menuPreview, campTour;
    private Process encoder;
    private java.io.OutputStream video;
    private byte[] pixels;
    private int frame, phase, phaseFrame;
    private int pressed = -1;
    private int held = -1;
    private int secondHeld = -1;
    private boolean primaryHit, observedDash;
    private float lowest = 610, dashDistance;
    private int starts, attacks;
    private DungeonEncounter.Rat wounded;

    public R521DesktopSmoke(int hero, int weapon, String output, String mode) {
        this.hero = hero;
        this.weapon = weapon;
        this.output = output;
        record = "--record".equals(mode) || "--direct-record".equals(mode);
        enemyPreview = "--enemies".equals(mode);
        campTour = "--camp-tour".equals(mode);
        directPreview = "--direct".equals(mode) || "--direct-record".equals(mode) || campTour;
        menuPreview = "--menu".equals(mode);
        game = directPreview ? GearsmithGame.platformerPreview() : new GearsmithGame(true, null);
    }

    public static void main(String[] args) {
        int width = args.length > 3 ? Integer.parseInt(args[3]) : 960;
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(width, width * 9 / 16);
        config.setForegroundFPS(60);
        config.useVsync(false);
        config.setPreferencesConfig("build/r521-qa/prefs/" + UUID.randomUUID() + "/", Files.FileType.Local);
        new Lwjgl3Application(new R521DesktopSmoke(Integer.parseInt(args[0]), Integer.parseInt(args[1]), args[2],
            args.length > 4 ? args[4] : ""), config);
    }

    @Override
    public void create() {
        Gdx.app.setLogLevel(com.badlogic.gdx.Application.LOG_DEBUG);
        game.create();
        if (directPreview) {
            require("PLATFORMER_ROOM".equals(get(game, "screen").toString()), "Preview mở thẳng phòng thử");
            require(get(game, "saves") == null, "Preview tách khỏi save chiến dịch");
            require((boolean) get(get(game, "platformerRoom"), "camp"), "EXE mở ngay Trại Tro Tàn nhìn ngang");
            phase = campTour ? 14 : 13;
        }
        if (menuPreview) phase = 12;
        Input original = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> {
                if ("isKeyJustPressed".equals(method.getName())) return (int) args[0] == pressed;
                if ("isKeyPressed".equals(method.getName())) return (int) args[0] == held || (int) args[0] == secondHeld;
                return method.invoke(original, args);
            });
        if (record) {
            Graphics graphics = Gdx.graphics;
            Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
                (proxy, method, args) -> {
                    if ("getDeltaTime".equals(method.getName())) return 1f / 60f;
                    return method.invoke(graphics, args);
                });
        }
    }

    @Override
    public void resize(int width, int height) { game.resize(width, height); }

    @Override
    public void render() {
        if (enemyPreview) {
            renderEnemies();
            return;
        }
        require(frame++ < 1500, "Hết thời gian tại bước " + phase);
        pressed = held = secondHeld = -1;
        if (phase == 0) pressed = Input.Keys.F3;
        if (phase == 12 && phaseFrame == 1) pressed = Input.Keys.F2;
        if (phase == 12 && (phaseFrame == 2 || phaseFrame == 4)) pressed = Input.Keys.ENTER;
        if (phase == 12 && phaseFrame == 3) pressed = Input.Keys.RIGHT;
        if (phase == 12 && phaseFrame == 6) pressed = Input.Keys.F3;
        if (phase == 13) {
            if (phaseFrame < 10) held = Input.Keys.W;
            else held = Input.Keys.SPACE;
            if (phaseFrame < hero) pressed = Input.Keys.F5;
            if (phaseFrame == 10) pressed = Input.Keys.SPACE;
        }
        if (phase == 14) held = Input.Keys.D;
        if (phase == 11) {
            int[] remap = {Input.Keys.TAB, Input.Keys.ENTER, Input.Keys.D, Input.Keys.G, Input.Keys.BACKSPACE, Input.Keys.ESCAPE};
            pressed = remap[phaseFrame];
        }
        if (phase == 1 && !directPreview && phaseFrame < hero) pressed = Input.Keys.F5;
        if (phase == 2 && phaseFrame < weapon) pressed = Input.Keys.F6;
        if (phase == 3) {
            if (phaseFrame == 0) pressed = Input.Keys.SPACE;
            held = Input.Keys.SPACE;
        }
        if (phase == 4 && phaseFrame == 0) pressed = Input.Keys.SHIFT_LEFT;
        if (phase == 5) held = Input.Keys.D;
        if (phase == 6) held = Input.Keys.W;
        if (phase == 7) {
            held = Input.Keys.S;
            secondHeld = Input.Keys.SPACE;
            if (phaseFrame == 0) pressed = Input.Keys.SPACE;
        }
        if (phase == 8) held = Input.Keys.D;
        if (phase == 9 && phaseFrame % 24 == 0) pressed = Input.Keys.F;
        if (phase == 15 || phase == 16) pressed = Input.Keys.F3;
        if (phase == 10) pressed = Input.Keys.ESCAPE;
        game.render();
        if (phase == 12) {
            if (phaseFrame == 0) capture("main-menu");
            if (phaseFrame == 1) {
                require("MENU".equals(get(game, "screen").toString()) && get(game, "developerRoom") == null,
                    "F2 không mở phòng legacy trong bản R5.2.1");
            }
            if (phaseFrame == 3) {
                require("CLASS_SELECTION".equals(get(game, "screen").toString()), "Chơi thử mở màn chọn lớp R5");
                capture("class-selection");
            }
            if (phaseFrame == 4) {
                require("PLATFORMER_ROOM".equals(get(game, "screen").toString()), "Chọn lớp mở cảnh platformer");
                require((int) get(get(game, "platformerRoom"), "hero") == 1, "Lớp được chọn đi vào phòng thử");
                require((boolean) get(get(game, "platformerRoom"), "camp"), "Chọn lớp mở Trại Tro Tàn nhìn ngang");
                require(get(game, "exploration") == null && get(game, "saves") == null, "Không khởi tạo cảnh legacy");
            }
            if (phaseFrame == 5) capture("camp");
            if (phaseFrame == 6) {
                require(!(boolean) get(get(game, "platformerRoom"), "camp"), "F3 chuyển từ trại tới Hầm");
                capture("layered-map");
                phase = 2;
                phaseFrame = -1;
            }
            phaseFrame++;
            return;
        }
        Object view = get(game, "platformerRoom");
        require(view != null, "F3 phải mở phòng thử");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
        if (phase == 13) {
            if (phaseFrame == hero) capture("camp");
            if (phaseFrame == 9) require(motion.y() == 610, "W không đổi chiều sâu ở Trại");
            if (phaseFrame == 24) {
                require(motion.y() < 565, "Space nhảy bằng tọa độ thật ở Trại");
                capture("camp-jump");
                phase = 0;
                phaseFrame = -1;
            }
            phaseFrame++;
            return;
        }
        if (phase == 14) {
            if (motion.x() >= 940 && !primaryHit) {
                capture("camp-market");
                primaryHit = true;
            }
            if (motion.x() >= 1640) {
                capture("camp-gate");
                require(motion.y() == 610 && encounter.rats().length == 0, "Đường ngang chính và vùng an toàn ở Trại");
                System.out.println("PASS khảo sát Trại Tro Tàn, camera theo trục ngang tới cổng.");
                Gdx.app.exit();
            }
            return;
        }
        if (record && (phase == 13 || phase >= 3 && phase <= 9)) writeVideoFrame();
        switch (phase) {
            case 0:
                require("PLATFORMER_ROOM".equals(get(game, "screen").toString()), "Màn phòng thử");
                if (hero == 0 && weapon == 0) {
                    phase = 11;
                    phaseFrame = -1;
                } else advance();
                break;
            case 11:
                Object bindings = get(view, "controls");
                if (phaseFrame == 2) require(get(bindings, "notice").toString().contains("Sang phải"), "Báo xung đột phím");
                if (phaseFrame == 3) {
                    require(Gdx.app.getPreferences("ironbound-r521-developer-controls").getInteger("LEFT") == Input.Keys.G,
                        "Lưu phím mới");
                    capture("controls");
                }
                if (phaseFrame == 5) {
                    require(!(boolean) get(bindings, "open"), "Đóng cửa sổ đổi phím");
                    phase = 1;
                    phaseFrame = -1;
                }
                break;
            case 1:
                if (phaseFrame >= hero) advance();
                break;
            case 2:
                if (phaseFrame >= weapon) {
                    capture("idle");
                    require(encounter.maxHealth() == new int[] {110, 122, 95, 102}[hero], "HP chuẩn của lớp");
                    advance();
                }
                break;
            case 3:
                lowest = Math.min(lowest, motion.y());
                if (phaseFrame == 12) capture("jump");
                if (phaseFrame > 15 && motion.grounded()) {
                    require(lowest < 488 && Math.abs(motion.y() - 510) < 0.1f, "Nhảy lên bục nhỏ");
                    advance();
                }
                break;
            case 4:
                DodgeAction dodge = (DodgeAction) get(view, "dodge");
                if (dodge.active()) observedDash = true;
                if (observedDash && !dodge.active() && dashDistance == 0) dashDistance = motion.dashTravel();
                if (phaseFrame == 4) capture("dash");
                if (phaseFrame >= 19) {
                    require(observedDash && Math.abs(dashDistance - 205) < 0.02f, "Dash ngang bứt tốc: " + dashDistance);
                    advance();
                }
                break;
            case 5:
                if (motion.x() >= 429) {
                    require(motion.y() == 610, "Đi tới chân thang ở sàn chính");
                    advance();
                }
                break;
            case 6:
                if (phaseFrame == 35) capture("ladder");
                if (motion.y() <= 410) advance();
                break;
            case 7:
                if (motion.y() >= 610) advance();
                break;
            case 8:
                float gap = encounter.rats()[0].x - motion.x();
                if (gap <= (weapon != 0 || hero > 1 ? 82 : 30)) advance();
                break;
            case 9:
                if (encounter.swinging()) {
                    if (starts == 0) {
                        capture("attack");
                        starts++;
                    }
                    attacks++;
                }
                if (encounter.rats()[0].hp < encounter.rats()[0].maxHealth) {
                    primaryHit = true;
                    capture("impact");
                    wounded = encounter.rats()[0];
                    phase = 15;
                    phaseFrame = -1;
                } else require(encounter.health() > 0 && phaseFrame < 280, "Đòn phải gây sát thương ở cùng tầng");
                break;
            case 15:
                require((boolean) get(view, "camp") && encounter.rats().length == 0, "Trại an toàn sau giao chiến");
                capture("return-camp");
                advance();
                break;
            case 16:
                require(encounter.rats()[0] == wounded && wounded.hp < wounded.maxHealth, "Vết thương còn khi trở lại Hầm");
                require((int) get(view, "hero") == hero && (int) get(view, "family") == weapon, "Giữ lớp và họ vũ khí");
                capture("return-dungeon");
                phase = 10;
                phaseFrame = -1;
                break;
            case 10:
                if (!directPreview) require("MENU".equals(get(game, "screen").toString()), "Esc trở lại menu");
                require(primaryHit && attacks > 0, "Đòn đánh qua input Gameplay");
                System.out.printf("PASS lớp=%d vũ khí=%d đỉnhY=%.2f dash=%.2f địchHP=%d/%d%n",
                    hero, weapon, lowest, dashDistance, encounter.rats()[0].hp, encounter.rats()[0].maxHealth);
                Gdx.app.exit();
                break;
            default: throw new IllegalStateException("Bước thử không hợp lệ");
        }
        phaseFrame++;
    }

    private void renderEnemies() {
        require(frame++ < 3200 && phaseFrame < 410, "Địch không ra đòn tại mục " + phase);
        pressed = phaseFrame == 0 ? phase == 0 ? Input.Keys.F3 : Input.Keys.F10 : -1;
        held = phaseFrame > 0 ? Input.Keys.D : -1;
        secondHeld = phaseFrame >= 26 && phaseFrame <= 55 ? Input.Keys.SPACE : -1;
        if (phaseFrame == 26) pressed = Input.Keys.SPACE;
        game.render();
        Object view = get(game, "platformerRoom");
        DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
        DungeonEncounter.Rat enemy = encounter.rats()[0];
        require((int) get(view, "enemyType") == phase, "Chuyển lựa chọn địch thử");
        if (phaseFrame == 0) capture(enemy.assetId + "-idle");
        if (enemy.windup > 0 && !primaryHit) {
            capture(enemy.assetId + "-warning");
            primaryHit = true;
        }
        if (primaryHit && enemy.recovery > 0) {
            capture(enemy.assetId + "-attack");
            require(enemy.hp == enemy.maxHealth, "Chỉ số địch thử giữ nguyên");
            System.out.println("PASS " + enemy.assetId + " " + enemy.attack.id + " HP " + enemy.hp);
            primaryHit = false;
            advance();
            if (phase == 9) Gdx.app.exit();
        }
        phaseFrame++;
    }

    private void advance() {
        phase++;
        phaseFrame = -1;
    }

    private void capture(String name) {
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local(output + "/" + name + ".png"), image, -1, true);
        image.dispose();
    }

    private void writeVideoFrame() {
        int width = Gdx.graphics.getBackBufferWidth(), height = Gdx.graphics.getBackBufferHeight();
        try {
            if (video == null) {
                encoder = new ProcessBuilder("python", "-X", "utf8", "tools/record_r521.py", width + "",
                    height + "", output + "/playback.mp4").redirectError(ProcessBuilder.Redirect.INHERIT).start();
                video = new java.io.BufferedOutputStream(encoder.getOutputStream());
                pixels = new byte[width * height * 4];
            }
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, width, height);
            image.getPixels().position(0);
            image.getPixels().get(pixels);
            image.dispose();
            video.write(pixels);
        } catch (java.io.IOException error) {
            throw new IllegalStateException("Không ghi được video", error);
        }
    }

    private static Object get(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    @Override public void dispose() {
        try {
            if (video != null) {
                video.close();
                require(encoder.waitFor() == 0, "Lỗi encoder");
            }
        } catch (java.io.IOException | InterruptedException error) {
            throw new IllegalStateException("Không hoàn tất video", error);
        } finally {
            game.dispose();
        }
    }
}
