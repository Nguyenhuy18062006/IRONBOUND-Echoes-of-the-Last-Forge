import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import gearsmith.game.GearsmithGame;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.presentation.IdleBreathing;
import gearsmith.game.presentation.SurfaceEffects;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.UUID;

/** Playback input thật qua adapter LWJGL3, với save và thiết lập riêng. */
public final class R521DesktopSmoke extends ApplicationAdapter {
    private final GearsmithGame game;
    private final int hero, weapon;
    private final String output;
    private final boolean expansionReplay, record, enemyPreview, directPreview, menuPreview, campTour;
    private final boolean dashReview, motionReview, idleReview;
    private final int lightPresses;
    private final long[] renderTimes;
    private int renderSamples, spriteCalls;
    private Process encoder;
    private java.io.OutputStream video;
    private byte[] pixels;
    private int frame, phase, phaseFrame;
    private int pressed = -1;
    private int held = -1;
    private int secondHeld = -1;
    private boolean primaryHit, observedDash;
    private float lowest = 610, dashDistance;
    private int starts, attacks, observedCombo, observedSkills;
    private DungeonEncounter.Rat wounded;
    private int dashCase, dashFrame, videoFrame;
    private int idleCase, idleFrame, idleSlots, combatIdleFrames;
    private float idleX, idleY;
    private int motionSkills;
    private boolean exhaustedSeen, recoveredSeen, parryFixture;
    private boolean chargeSeen, heavySeen;

    public R521DesktopSmoke(int hero, int weapon, String output, String mode) {
        this.hero = hero;
        this.weapon = weapon;
        this.output = output;
        dashReview = "--r53-dash-review".equals(mode);
        motionReview = "--r53-motion-off".equals(mode);
        idleReview = "--r531-idle-review".equals(mode);
        renderTimes = mode.startsWith("--r53-perf-") ? new long[1500] : null;
        expansionReplay = mode.startsWith("--rc1") || mode.startsWith("--r53");
        record = dashReview || motionReview || idleReview || "--rc1-record".equals(mode) || "--r53-record".equals(mode) || "--record".equals(mode)
            || "--direct-record".equals(mode);
        lightPresses = "--r53-lit".equals(mode) || "--r53-perf-lit".equals(mode) ? 1
            : "--r53-off".equals(mode) || "--r53-perf-off".equals(mode) ? 2 : 0;
        enemyPreview = "--enemies".equals(mode);
        campTour = "--camp-tour".equals(mode);
        directPreview = expansionReplay || "--direct".equals(mode) || "--direct-record".equals(mode) || campTour;
        menuPreview = "--menu".equals(mode);
        game = directPreview ? GearsmithGame.platformerPreview() : GearsmithGame.developerPlatformer();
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
        if (record || expansionReplay) {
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
        if (dashReview) {
            renderDashReview();
            return;
        }
        if (idleReview) {
            renderIdleReview();
            return;
        }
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
            if (phaseFrame >= 6 && phaseFrame < 6 + lightPresses) pressed = Input.Keys.F2;
            if (motionReview && phaseFrame == 8) {
                pressed = Input.Keys.F2;
                secondHeld = Input.Keys.ALT_LEFT;
            }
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
        if (phase == 17 && phaseFrame == 0) pressed = Input.Keys.X;
        if (phase == 18 && phaseFrame % 5 == 0) pressed = Input.Keys.F;
        if (phase == 19) {
            if (phaseFrame == 0 || phaseFrame == 2) pressed = Input.Keys.L;
            if (motionReview) {
                if (phaseFrame == 36) pressed = Input.Keys.R;
                if (phaseFrame >= 36 && phaseFrame < 88) held = Input.Keys.R;
                if (phaseFrame >= 132 && motionSkills != 3) driveSkillReview();
            } else {
                if (phaseFrame == 62 && hero == 3) pressed = Input.Keys.NUM_1;
                if (phaseFrame == 99) pressed = Input.Keys.NUM_2;
            }
        }
        if (phase == 10) pressed = Input.Keys.ESCAPE;
        if (renderTimes == null) game.render();
        else measureRender();
        if (record && directPreview) writeVideoFrame();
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
                System.out.println("PASS menu, chọn lớp, Trại Tro Tàn và Hầm platformer");
                Gdx.app.exit();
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
        if (record && !directPreview && phase >= 3 && phase <= 9) writeVideoFrame();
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
                phase = expansionReplay ? 17 : 10;
                phaseFrame = -1;
                break;
            case 17:
                if (phaseFrame > 4 && !encounter.reloading() && encounter.primaryCooldownRemaining() == 0) advance();
                break;
            case 18: {
                PlatformCombat input = (PlatformCombat) get(view, "combatInputs");
                int combo = input.combo();
                if (encounter.swinging() && combo > observedCombo) {
                    require(combo == observedCombo + 1, "Combo nối thiếu bước");
                    JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
                    require(binding != null, "Có pose combo");
                    String id = binding.getString("asset");
                    if (weapon == 0 || combo > 1) require(id.startsWith("r53.hero.") && binding.getString("clip").equals("combo_" + combo),
                        "Binding combo R5.3 " + id);
                    observedCombo = combo;
                    capture("combo-" + combo);
                    System.out.println("POSE combo=" + combo + " " + id + "/" + binding.getString("clip"));
                }
                require(phaseFrame < 240, "Không nối được ba đòn");
                if (observedCombo == 3) advance();
                break;
            }
            case 19: {
                PlatformCombat input = (PlatformCombat) get(view, "combatInputs");
                if (motionReview) {
                    require(!(boolean) get(view, "showEffects"), "VFX phải tắt hết trong lượt xem pose");
                    if (encounter.charging() && !chargeSeen) {
                        chargeSeen = true;
                        System.out.println("MOTION charge " + frame);
                    }
                    if (encounter.heavySwing() && encounter.swinging() && !heavySeen) {
                        heavySeen = true;
                        System.out.println("MOTION heavy " + frame);
                    }
                    for (int slot = 0; slot < 2; slot++) {
                        if (input.skills().cooldown(slot) > 0 && (motionSkills & (1 << slot)) == 0) {
                            motionSkills |= 1 << slot;
                            System.out.println("MOTION skill " + input.skills().definitions()[slot].id + " " + frame);
                        }
                    }
                }
                if (weapon > 0 && (hero == 1 || hero == 3) && input.skills().casting() != null) {
                    String id = input.skills().casting().id;
                    JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
                    require(binding != null && binding.getString("asset").startsWith("r522.pose.")
                        && id.equals(binding.getString("clip")), "Kỹ năng giữ vũ khí chung " + id);
                    int slot = id.equals("class.gadget.mine") ? 0 : 1;
                    if (input.skills().cooldown(slot) > 0 && (observedSkills & (1 << slot)) == 0) {
                        observedSkills |= 1 << slot;
                        capture(id + "-release");
                        System.out.println("SKILL " + id + " frame=" + get(view, "drawnHeroFrame"));
                    }
                }
                if (motionReview ? phaseFrame > 520 || motionSkills == 3 && input.skills().casting() == null : phaseFrame > 132) {
                    if (motionReview) {
                        require(chargeSeen && heavySeen, "Ghi được cả tích lực và nhả đòn");
                        require(motionSkills == 3, "Ghi được cả hai kỹ năng " + motionSkills);
                    }
                    if (weapon > 0 && (hero == 1 || hero == 3)) require(observedSkills == (hero == 1 ? 2 : 3), "Thiếu release kỹ năng");
                    phase = 10;
                    phaseFrame = -1;
                }
                break;
            }
            case 10:
                if (!directPreview) require("MENU".equals(get(game, "screen").toString()), "Esc trở lại menu");
                require(primaryHit && attacks > 0, "Đòn đánh qua input Gameplay");
                System.out.printf("PASS lớp=%d vũ khí=%d đỉnhY=%.2f dash=%.2f địchHP=%d/%d%n",
                    hero, weapon, lowest, dashDistance, encounter.rats()[0].hp, encounter.rats()[0].maxHealth);
                if (renderTimes != null) printRenderStats();
                Gdx.app.exit();
                break;
            default: throw new IllegalStateException("Bước thử không hợp lệ");
        }
        phaseFrame++;
    }

    private void measureRender() {
        SpriteBatch batch = (SpriteBatch) get(game, "batch");
        int calls = batch.totalRenderCalls;
        long start = System.nanoTime();
        game.render();
        if (frame > 40) {
            renderTimes[renderSamples++] = System.nanoTime() - start;
            spriteCalls += batch.totalRenderCalls - calls;
        }
    }

    private void printRenderStats() {
        java.util.Arrays.sort(renderTimes, 0, renderSamples);
        Runtime heap = Runtime.getRuntime();
        System.out.printf(java.util.Locale.ROOT, "PERF mode=%d frames=%d ms_p50=%.3f ms_p95=%.3f ms_p99=%.3f sprite_draws=%.2f heap_mib=%.2f gpu=%s%n",
            lightPresses, renderSamples, renderPercentile(0.50), renderPercentile(0.95), renderPercentile(0.99),
            spriteCalls / (double) renderSamples, (heap.totalMemory() - heap.freeMemory()) / 1048576d,
            Gdx.gl.glGetString(GL20.GL_RENDERER));
    }

    private double renderPercentile(double ratio) {
        return renderTimes[(int) Math.ceil(ratio * renderSamples) - 1] / 1_000_000d;
    }

    private void renderDashReview() {
        require(frame++ < 2200, "Hết thời gian replay A/B");
        pressed = held = secondHeld = -1;
        Object view = get(game, "platformerRoom");
        if (frame <= hero) {
            pressed = Input.Keys.F5;
            game.render();
            return;
        }
        boolean air = (dashCase & 1) != 0;
        int direction = (dashCase & 2) == 0 ? 1 : -1;
        boolean variant = (dashCase & 4) != 0;
        boolean showEffects = (dashCase & 8) == 0;
        boolean frontLoaded = ((PlatformMotion) get(view, "motion")).dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED;
        if (dashFrame == 0) pressed = Input.Keys.F7;
        if (dashFrame == 1 && variant != frontLoaded) {
            held = Input.Keys.ALT_LEFT;
            pressed = Input.Keys.F8;
        }
        if (dashFrame == 2 && showEffects != (boolean) get(view, "showEffects")) {
            held = Input.Keys.ALT_LEFT;
            pressed = Input.Keys.F2;
        }
        if (dashFrame >= 3 && dashFrame < 60) held = Input.Keys.D;
        if (air && dashFrame >= 68 && dashFrame < 80) held = Input.Keys.SPACE;
        if (air && dashFrame == 68) pressed = Input.Keys.SPACE;
        if (dashFrame == 80) {
            held = direction > 0 ? Input.Keys.D : Input.Keys.A;
            pressed = Input.Keys.SHIFT_LEFT;
        }
        game.render();
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        DodgeAction dodge = (DodgeAction) get(view, "dodge");
        if (dashFrame >= 3 && dashFrame < 60) {
            SurfaceEffects contacts = (SurfaceEffects) get(view, "surfaceEffects");
            require(contacts.activeParticles() == 0, "Chạy thường trên đá không tạo hạt");
        }
        if (dashFrame == 80) {
            require(dodge.active() && motion.airDash() == air && motion.facing() == direction, "Hướng và mặt đỡ lúc bắt đầu");
            require(showEffects == (boolean) get(view, "showEffects"), "Trạng thái VFX trong replay");
            JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
            require(binding.getString("clip").startsWith(air ? "dash_air" : "dash_ground"), "Binding ground/air");
            System.out.printf(java.util.Locale.ROOT, "DASH_CASE %d %s %s %s %s %s%n", dashCase,
                variant ? "B" : "A", air ? "air" : "ground", direction > 0 ? "right" : "left",
                showEffects ? "on" : "off", binding.getString("asset") + "/" + binding.getString("clip"));
        }
        if (dashFrame >= 67) {
            writeVideoFrame();
            JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
            int poseFrame = binding == null ? -1 : (int) get(view, "drawnHeroFrame");
            System.out.printf(java.util.Locale.ROOT, "DASH_FRAME %d %d %.3f %.3f %d%n",
                videoFrame++, dashFrame - 80, motion.x(), motion.y(), poseFrame);
        }
        if (dashFrame++ == 118) {
            require(!dodge.active() && Math.abs(motion.dashTravel() - 205) < 0.02f, "Quãng đường dash 205 px");
            dashFrame = 0;
            if (++dashCase == 16) {
                System.out.println("PASS dash A/B, ground/air, left/right và VFX on/off lớp " + hero);
                Gdx.app.exit();
            }
        }
    }

    private void driveSkillReview() {
        Object view = get(game, "platformerRoom");
        DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        PlatformCombat combat = (PlatformCombat) get(view, "combatInputs");
        if (encounter.actionLocked() || encounter.reloading() || combat.skills().casting() != null) return;
        if (hero == 2 && encounter.ammunition() < 2) {
            pressed = Input.Keys.X;
        } else if (hero != 1 || encounter.counterReady()) {
            pressed = (motionSkills & 1) == 0 ? Input.Keys.NUM_1 : Input.Keys.NUM_2;
        } else if ((motionSkills & 2) == 0) {
            pressed = Input.Keys.NUM_2;
        } else {
            DungeonEncounter.Rat rat = encounter.rats()[0];
            if (!parryFixture) {
                // Đặt một mục tiêu trong tầm cắn để quay riêng parry rồi Riposte bằng input.
                rat.reset();
                rat.x = motion.x() + 30 * motion.facing();
                rat.y = motion.y();
                parryFixture = true;
                System.out.println("MOTION setup_parry 30px " + frame);
            }
            if (rat.windup > 0 && rat.windup <= 0.045f) held = Input.Keys.CONTROL_LEFT;
            else if (Math.abs(rat.x - motion.x()) > 30) {
                held = rat.x > motion.x() ? Input.Keys.D : Input.Keys.A;
                if (held == Input.Keys.D && motion.x() >= 193 && motion.x() <= 277) {
                    if (motion.grounded()) pressed = Input.Keys.SPACE;
                    secondHeld = Input.Keys.SPACE;
                }
            }
        }
    }

    private void renderIdleReview() {
        require(frame++ < 2580, "Hết thời gian quay idle");
        pressed = held = secondHeld = -1;
        Object view = get(game, "platformerRoom");
        if (frame <= hero) {
            pressed = Input.Keys.F5;
            game.render();
            return;
        }
        if (idleCase == 3) {
            renderCombatIdle(view);
            return;
        }
        if (idleFrame == 0 && idleCase > 0) pressed = Input.Keys.F6;
        if (idleCase == 0 && idleFrame == 480) {
            DodgeAction dodge = (DodgeAction) get(view, "dodge");
            require(dodge.spend(dodge.stamina() - 8), "Fixture thể lực cho nhịp kiệt sức");
        }
        game.render();
        IdleBreathing idle = (IdleBreathing) get(view, "idleBreathing");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        if (idleFrame == 0) {
            idleX = motion.x();
            idleY = motion.y();
            idleSlots = 0;
            System.out.println("IDLE_CASE " + hero + " " + idleCase + " " + videoFrame);
        }
        require(motion.x() == idleX && motion.y() == idleY && "idle".equals(get(view, "pose")), "Pivot và collider đứng yên");
        if (idleFrame < 480) {
            require(idle.mode() == IdleBreathing.Mode.NORMAL, "Idle thường ở Trại");
            idleSlots |= 1 << idle.slot();
        } else {
            if (idle.mode() == IdleBreathing.Mode.EXHAUSTED) exhaustedSeen = true;
            if (exhaustedSeen && idle.mode() == IdleBreathing.Mode.NORMAL) recoveredSeen = true;
        }
        writeVideoFrame();
        videoFrame++;
        if (++idleFrame == (idleCase == 0 ? 680 : 480)) {
            require(idleSlots == 15 && (idleCase != 0 || exhaustedSeen && recoveredSeen), "Đủ bốn frame và phục hồi nhịp");
            idleFrame = 0;
            idleCase++;
        }
    }

    private void renderCombatIdle(Object view) {
        require(idleFrame < 415, "Không đến vùng cảnh giác của địch");
        if (idleFrame == 0) pressed = Input.Keys.F3;
        if (idleFrame == 1) pressed = Input.Keys.F6;
        if (idleFrame > 1 && combatIdleFrames == 0) {
            PlatformMotion motion = (PlatformMotion) get(view, "motion");
            DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
            if (encounter.rats()[0].x - motion.x() > 181) held = Input.Keys.D;
            if (idleFrame == 26) pressed = Input.Keys.SPACE;
            if (idleFrame >= 26 && idleFrame <= 55) secondHeld = Input.Keys.SPACE;
        }
        game.render();
        view = get(game, "platformerRoom");
        IdleBreathing idle = (IdleBreathing) get(view, "idleBreathing");
        if (idle.mode() == IdleBreathing.Mode.COMBAT && "idle".equals(get(view, "pose"))) {
            if (combatIdleFrames == 0) System.out.println("IDLE_COMBAT " + hero + " " + videoFrame);
            combatIdleFrames++;
            writeVideoFrame();
            videoFrame++;
        }
        if (combatIdleFrames >= 100) {
            System.out.println("PASS idle thường, kiệt sức, hồi phục và cảnh giác lớp " + hero);
            Gdx.app.exit();
        }
        idleFrame++;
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
