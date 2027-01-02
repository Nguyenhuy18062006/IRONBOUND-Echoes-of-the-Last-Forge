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
import gearsmith.game.assets.R521Assets;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.presentation.IdleBreathing;
import gearsmith.game.presentation.SurfaceEffects;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Playback input thật qua adapter LWJGL3, với save và thiết lập riêng. */
public final class R531ReviewCapture extends ApplicationAdapter {
    private final GearsmithGame game;
    private final int hero, weapon;
    private final String output;
    private final boolean expansionReplay, record, enemyPreview, directPreview, menuPreview, campTour;
    private final boolean dashReview, motionReview, idleReview;
    private final boolean handoff, debug, groundRoute, dashMetrics;
    private final boolean dashProofVideo;
    private final boolean continuousCombat;
    private final boolean recoveryOpening;
    private final boolean traceOnly;
    private final boolean airRanged, groundRelease;
    private boolean airReleased;
    private final int targetCycles;
    private final String targetAsset;
    private int recorded;
    private boolean dashShaderReported;
    private String lastSkill;
    private int lastImpactHealth = -1;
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
    private boolean comboMouseDown;
    private boolean primaryHit, observedDash;
    private float lowest = 610, dashDistance;
    private int starts, attacks, observedCombo, observedSkills;
    private DungeonEncounter.Rat wounded;
    private int dashCase, dashFrame, videoFrame;
    private float dashOrigin, dashPreviousX, dashStamina;
    private int dashPrelude;
    private int continuousCombo, continuousPoseMask, continuousContactMask, continuousTick;
    private int continuousDamageMask;
    private final Map<Integer, Integer> shotCombos = new HashMap<>();
    private boolean jumpedOpening, recoveryStarted;
    private boolean firstReleaseCaptured;
    private int idleCase, idleFrame, idleSlots, combatIdleFrames;
    private float idleX, idleY;
    private int motionSkills;
    private boolean exhaustedSeen, recoveredSeen, parryFixture;
    private boolean chargeSeen, heavySeen;

    public R531ReviewCapture(int hero, int weapon, String output, String mode, boolean traceOnly) {
        this.hero = hero;
        this.weapon = weapon;
        this.output = output;
        this.traceOnly = traceOnly;
        airRanged = "--air-magic".equals(mode) || "--air-bow".equals(mode);
        groundRelease = "--ground-release".equals(mode);
        if (airRanged) require(weapon == ("--air-bow".equals(mode) ? 1 : 2), "Chọn đúng họ vũ khí cho replay trên không");
        if (groundRelease) require(weapon == 1 || weapon == 2, "Chọn Bow hoặc Magic cho replay trên mặt đất");
        handoff = mode.startsWith("--r53-review");
        debug = mode.endsWith("-debug");
        groundRoute = mode.endsWith("-movement");
        dashProofVideo = "--dash-metrics-video".equals(mode);
        continuousCombat = mode.startsWith("--r53-review-combat-continuous");
        recoveryOpening = "--r53-review-combat-continuous-warden-recovery".equals(mode);
        targetCycles = switch (mode) {
            case "--r53-review-combat-continuous-guard" -> 1;
            case "--r53-review-combat-continuous-warden", "--r53-review-combat-continuous-warden-recovery" -> 4;
            default -> 0;
        };
        targetAsset = targetCycles == 4 ? "enemy.archive_warden" : "enemy.clockwork_guard";
        dashMetrics = dashProofVideo || "--dash-metrics".equals(mode);
        dashReview = dashMetrics || "--r53-dash-review".equals(mode);
        motionReview = "--r53-motion-off".equals(mode) || handoff && weapon == 0 && !mode.contains("shader");
        idleReview = "--r531-idle-review".equals(mode);
        renderTimes = mode.startsWith("--r53-perf-") ? new long[1500] : null;
        expansionReplay = mode.startsWith("--rc1") || mode.startsWith("--r53");
        record = !traceOnly && !dashMetrics && (airRanged || handoff || "--enemy-video".equals(mode) || dashReview || motionReview || idleReview || "--rc1-record".equals(mode) || "--r53-record".equals(mode) || "--record".equals(mode)
            || "--direct-record".equals(mode));
        lightPresses = mode.endsWith("-lit") || "--r53-lit".equals(mode) || "--r53-perf-lit".equals(mode) ? 1
            : mode.endsWith("-off") || "--r53-off".equals(mode) || "--r53-perf-off".equals(mode) ? 2 : 0;
        enemyPreview = "--enemies".equals(mode) || "--enemy-video".equals(mode);
        campTour = "--camp-tour".equals(mode);
        directPreview = airRanged || groundRelease || enemyPreview || dashMetrics || expansionReplay || "--direct".equals(mode)
            || "--direct-record".equals(mode) || campTour;
        menuPreview = "--menu".equals(mode);
        game = directPreview ? GearsmithGame.platformerPreview() : GearsmithGame.developerPlatformer();
    }

    public static void main(String[] args) {
        int width = args.length > 3 ? Integer.parseInt(args[3]) : 960;
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.setWindowedMode(width, width * 9 / 16);
        String mode = args.length > 4 ? args[4] : "";
        config.setForegroundFPS(mode.startsWith("--dash-metrics") || mode.startsWith("--r53-review-combat-continuous")
            || "--ground-release".equals(mode) ? 0 : 60);
        config.useVsync(false);
        config.setPreferencesConfig(System.getProperty("ironbound.qa.work", "build/handoff/r531-review-work") + "/prefs/" + UUID.randomUUID() + "/", Files.FileType.Local);
        boolean traceOnly = args.length > 5 && Boolean.parseBoolean(args[5]);
        new Lwjgl3Application(new R531ReviewCapture(Integer.parseInt(args[0]), Integer.parseInt(args[1]), args[2], mode, traceOnly), config);
    }

    @Override
    public void create() {
        Gdx.app.setLogLevel(com.badlogic.gdx.Application.LOG_DEBUG);
        game.create();
        if (directPreview) {
            require("PLATFORMER_ROOM".equals(get(game, "screen").toString()), "Preview mở thẳng phòng thử");
            require(get(game, "saves") == null, "Preview tách khỏi save chiến dịch");
            require((boolean) get(get(game, "platformerRoom"), "camp"), "EXE mở ngay Trại Tro Tàn nhìn ngang");
            phase = enemyPreview ? 0 : campTour ? 14 : 13;
        }
        if (menuPreview) phase = 12;
        Input original = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> {
                if ("isKeyJustPressed".equals(method.getName())) return (int) args[0] == replayKey(pressed);
                if ("isKeyPressed".equals(method.getName())) return (int) args[0] == held || (int) args[0] == secondHeld;
                if ("isButtonJustPressed".equals(method.getName())) return (int) args[0] == Input.Buttons.LEFT
                    && (pressed == Input.Keys.F || pressed == Input.Keys.R);
                if ("isButtonPressed".equals(method.getName())) {
                    if ((int) args[0] == Input.Buttons.LEFT) return comboMouseDown || held == Input.Keys.R || secondHeld == Input.Keys.R;
                    if ((int) args[0] == Input.Buttons.RIGHT) return held == Input.Keys.CONTROL_LEFT || secondHeld == Input.Keys.CONTROL_LEFT;
                }
                return method.invoke(original, args);
            });
        if (airRanged || groundRelease || record || expansionReplay || dashMetrics) {
            Graphics graphics = Gdx.graphics;
            Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[] {Graphics.class},
                (proxy, method, args) -> {
                    if ("getDeltaTime".equals(method.getName())) return airRanged || groundRelease || dashMetrics || phase == 21
                        ? 1f / 120f : 1f / 60f;
                    return method.invoke(graphics, args);
                });
        }
    }

    static int replayKey(int oldKey) {
        switch (oldKey) {
            case Input.Keys.F: case Input.Keys.R: return -1;
            case Input.Keys.X: return Input.Keys.R;
            case Input.Keys.NUM_1: return Input.Keys.Q;
            case Input.Keys.NUM_2: return Input.Keys.E;
            default: return oldKey;
        }
    }

    @Override
    public void resize(int width, int height) { game.resize(width, height); }

    @Override
    public void render() {
        if (airRanged) {
            renderAirRanged();
            return;
        }
        if (groundRelease) {
            renderGroundRelease();
            return;
        }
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
            if (motionReview && !handoff && phaseFrame == 8) {
                pressed = Input.Keys.F2;
                secondHeld = Input.Keys.ALT_LEFT;
            }
            if (phaseFrame == 10) pressed = Input.Keys.SPACE;
            if (groundRoute && phaseFrame >= 25) {
                held = -1;
                if (phaseFrame >= 65 && phaseFrame < 120) held = Input.Keys.D;
                if (phaseFrame == 88) pressed = Input.Keys.SHIFT_LEFT;
                if (phaseFrame >= 147 && phaseFrame < 175) held = Input.Keys.A;
                if (phaseFrame == 156) pressed = Input.Keys.SPACE;
                if (phaseFrame >= 156 && phaseFrame < 175) secondHeld = Input.Keys.SPACE;
                if (phaseFrame == 167) pressed = Input.Keys.SHIFT_LEFT;
            }
        }
        if (phase == 14) held = Input.Keys.D;
        if (phase == 1 && !directPreview && phaseFrame < hero) pressed = Input.Keys.F5;
        if (phase == 2 && phaseFrame < weapon) pressed = Input.Keys.F6;
        if (phase == 2 && phaseFrame >= weapon && phaseFrame < weapon + targetCycles) pressed = Input.Keys.F10;
        if (phase == 3) {
            if (phaseFrame == 0) pressed = Input.Keys.SPACE;
            held = Input.Keys.SPACE;
            if (debug && phaseFrame == 1) pressed = Input.Keys.F4;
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
        if (phase == 21 && continuousPoseMask != 7 && !comboMouseDown) {
            Object view = get(game, "platformerRoom");
            DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
            if (recoveryOpening && !recoveryStarted) prepareRecoveryOpening(view, encounter.rats()[0]);
            if ((!recoveryOpening || recoveryStarted) && encounter.primaryCooldownRemaining() <= 0.10f) {
                pressed = Input.Keys.F;
                comboMouseDown = true;
            }
        }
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
        if (handoff && phase == 20) {
            if (phaseFrame == 18) pressed = Input.Keys.R;
            if (phaseFrame >= 18 && phaseFrame < 56) held = Input.Keys.R;
            if (phaseFrame == 93) pressed = Input.Keys.SPACE;
            if (phaseFrame >= 93 && phaseFrame < 107) held = Input.Keys.SPACE;
            if (phaseFrame == 101) pressed = Input.Keys.F;
            if (phaseFrame >= 138 && phaseFrame <= 157) held = Input.Keys.CONTROL_LEFT;
        }
        if (phase == 10) pressed = Input.Keys.ESCAPE;
        if (phase == 21) {
            renderContinuousCombatTick();
            pressed = -1;
            comboMouseDown = false;
            renderContinuousCombatTick();
        } else if (renderTimes == null) game.render();
        else measureRender();
        if (record && directPreview) {
            if (handoff) captureTelemetry();
            writeVideoFrame();
        }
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
                if (!groundRoute) {
                    phase = 0;
                    phaseFrame = -1;
                }
            }
            if (groundRoute && phaseFrame == 224) {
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
                advance();
                break;
            case 1:
                if (phaseFrame >= hero) advance();
                break;
            case 2:
                if (phaseFrame >= weapon + targetCycles) {
                    capture("idle");
                    require(encounter.maxHealth() == new int[] {110, 122, 95, 102}[hero], "HP chuẩn của lớp");
                    if (targetCycles > 0) {
                        DungeonEncounter.Rat target = encounter.rats()[0];
                        require(targetAsset.equals(target.assetId) && target.hp == target.maxHealth,
                            "Địch " + targetAsset + " bắt đầu ở HP chuẩn");
                        System.out.printf("CONTINUOUS_TARGET %s %d%n", target.assetId, target.hp);
                    }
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
                float openingRange = weapon != 0 || hero > 1 ? 82 : 30;
                if (continuousCombat && targetCycles == 1 && weapon != 0) openingRange = weapon == 1 ? 135 : 160;
                if (gap <= openingRange) {
                    if (continuousCombat) {
                        phase = 21;
                        phaseFrame = -1;
                    } else advance();
                }
                break;
            case 21: {
                if (phaseFrame >= 210 || encounter.health() == 0) {
                    System.out.printf("CONTINUOUS_RESULT poses=%d committed=%d hp=%d damage=%d%n",
                        continuousPoseMask, continuousContactMask, encounter.rats()[0].hp, continuousDamageMask);
                    if (recoveryOpening) require(continuousDamageMask == 7, "Cả ba nhịp đều gây sát thương sau khi né");
                    Gdx.app.exit();
                }
                break;
            }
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
                    require(handoff || !(boolean) get(view, "showEffects"), "VFX phải tắt hết trong lượt xem pose");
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
                    phase = handoff ? 20 : 10;
                    phaseFrame = -1;
                }
                break;
            }
            case 20:
                if (phaseFrame == 180) { phase = 10; phaseFrame = -1; }
                break;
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

    private void prepareRecoveryOpening(Object view, DungeonEncounter.Rat target) {
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        if (!jumpedOpening && target.windup > 0 && target.windup < 0.15f) {
            pressed = Input.Keys.SPACE;
            jumpedOpening = true;
            System.out.printf(java.util.Locale.ROOT, "COMBO_JUMP %d %s %.3f%n",
                continuousTick, target.attack.id, target.windup);
        }
        if (jumpedOpening && target.recovery > 0 && motion.grounded()) {
            recoveryStarted = true;
            System.out.printf(java.util.Locale.ROOT, "COMBO_OPENING %d %.3f%n", continuousTick, target.recovery);
        }
    }

    private void renderContinuousCombatTick() {
        Object view = get(game, "platformerRoom");
        require(!(boolean) get(view, "camp"), "Replay combat chỉ ở Hầm");
        DungeonEncounter encounter = (DungeonEncounter) get(view, "encounter");
        PlatformCombat combat = (PlatformCombat) get(view, "combatInputs");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        DodgeAction dodge = (DodgeAction) get(view, "dodge");
        if (continuousTick == 0) {
            encounter.observeProjectiles(new DungeonEncounter.ProjectileListener() {
                @Override public void released(DungeonEncounter.Projectile shot) {
                    shotCombos.put(shot.id, combat.combo());
                    System.out.printf(java.util.Locale.ROOT, "PROJECTILE_RELEASE %d %d %s %d %.3f %.3f %.3f %.3f%n",
                        continuousTick + 1, shot.id, shot.source, combat.combo(), shot.x, shot.y, shot.dx, shot.dy);
                }

                @Override public void hit(DungeonEncounter.Projectile shot, DungeonEncounter.Rat target,
                                          int healthBefore, int healthAfter) {
                    if (healthAfter < healthBefore) markComboDamage(shotCombos.getOrDefault(shot.id, 0));
                    System.out.printf(java.util.Locale.ROOT, "PROJECTILE_HIT %d %d %s %d %d %.3f %.3f%n",
                        continuousTick + 1, shot.id, target.spawnId, healthBefore, healthAfter, shot.x, shot.y);
                }
            });
        }
        DungeonEncounter.Rat[] enemies = encounter.rats();
        int[] hp = new int[enemies.length];
        for (int i = 0; i < enemies.length; i++) hp[i] = enemies[i].hp;
        boolean swinging = encounter.swinging();
        int hitstop = (int) get(view, "hitstopTicks");
        float stamina = dodge.stamina();
        int ammunition = encounter.ammunition(), playerHealth = encounter.health();
        boolean input = pressed == Input.Keys.F;
        game.render();
        require(view == get(game, "platformerRoom"), "Không đổi phòng trong replay combat");
        continuousTick++;
        boolean started = hitstop == 0 && !swinging && encounter.swinging();
        boolean commit = hitstop == 0 && encounter.attackCommitted();
        boolean fired = hitstop == 0 && encounter.projectileFired();
        if (playerHealth > encounter.health()) {
            System.out.printf("CONTINUOUS_PLAYER_HIT %d %s %d %d%n", continuousTick,
                encounter.enemyImpact(), playerHealth, encounter.health());
        }
        if (fired && !traceOnly && !firstReleaseCaptured) {
            firstReleaseCaptured = true;
            capture("projectile-release");
        }
        if (started) {
            continuousCombo = combat.combo();
            if (continuousCombo > 0) continuousPoseMask |= 1 << (continuousCombo - 1);
        }
        if (commit && continuousCombo > 0) continuousContactMask |= 1 << (continuousCombo - 1);
        JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
        String clip = binding == null ? "-" : binding.getString("asset") + "/" + binding.getString("clip");
        System.out.printf(java.util.Locale.ROOT,
            "CONTINUOUS_TICK %d %d %s %d %s %s %d %s %s %s %s %.4f %.4f %d %d %.3f %.3f %d%n",
            continuousTick, recorded, get(view, "scene"), continuousCombo, input, started, hitstop, commit, fired,
            motion.grounded(), clip, stamina, dodge.stamina(), ammunition, encounter.ammunition(),
            encounter.swingContact(), encounter.swingDuration(), get(view, "drawnHeroFrame"));
        for (int i = 0; i < enemies.length; i++) {
            if (hp[i] == enemies[i].hp) continue;
            // A shot can arrive after another swing starts. Only direct, non-projectile contact can be matched here.
            int directCombo = commit && !fired && get(encounter, "projectileWeapon") == null ? continuousCombo : 0;
            if (hp[i] > enemies[i].hp) markComboDamage(directCombo);
            System.out.printf("CONTINUOUS_DAMAGE %d %d %s %d %d %d%n", continuousTick, recorded,
                enemies[i].spawnId, hp[i], enemies[i].hp, directCombo);
        }
    }

    private void markComboDamage(int combo) {
        if (combo >= 1 && combo <= 3) continuousDamageMask |= 1 << (combo - 1);
    }

    private void renderAirRanged() {
        final int setup = 12, takeLength = 114;
        pressed = held = secondHeld = -1;
        int local = frame - setup;
        int take = local < 0 ? 0 : local / takeLength;
        int step = local < 0 ? -1 : local % takeLength;
        int facing = take == 0 ? 1 : -1;
        comboMouseDown = step == (take == 0 ? 12 : 56);
        if (frame < hero) pressed = Input.Keys.F5;
        if (frame == 4) pressed = Input.Keys.F3;
        if (frame == 6 || frame == 8 && weapon == 2) pressed = Input.Keys.F6;
        if (step == 0) {
            pressed = Input.Keys.F7;
            airReleased = false;
        }
        if (step > 0 && step < 4) held = facing > 0 ? Input.Keys.D : Input.Keys.A;
        if (step >= 4) held = Input.Keys.SPACE;
        if (step == 4) pressed = Input.Keys.SPACE;
        if (comboMouseDown) pressed = Input.Keys.F;
        game.render();
        Object view = get(game, "platformerRoom");
        DungeonEncounter combat = (DungeonEncounter) get(view, "encounter");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        if (step == 0) {
            ReviewBench.setFloat(motion, "x", 390);
            ReviewBench.setFloat(motion, "previousX", 390);
        }
        if (combat.projectileFired()) {
            JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
            DungeonEncounter.Projectile shot = combat.lastRelease();
            R521Assets art = (R521Assets) get(view, "art");
            float[] offset = new float[2];
            String segment = take == 0 ? "rise" : "fall";
            String familyName = weapon == 1 ? "bow" : "magic";
            require((int) get(view, "hero") == hero && (int) get(view, "family") == weapon, "Đúng lớp và họ vũ khí");
            require(!motion.grounded() && binding.getString("clip").equals("air_attack"), "Đạn ra ở khung đánh trên không");
            require(shot != null && shot.socketShot && shot.dx == facing, "Hướng đạn khóa cùng hướng vũ khí");
            require(take == 0 ? motion.velocityY() < 0 : motion.velocityY() > 0, "Đúng pha lên hoặc rơi tại release");
            require(art.socketOffset(binding, "release", combat.hammerElapsed(), combat.swingDuration(), 116, facing, offset)
                && Math.abs(shot.originX - (motion.x() + offset[0])) < 0.01f
                && Math.abs(shot.originY - (motion.y() - offset[1])) < 0.01f, "Đạn và khung vẽ dùng chung socket");
            capture(familyName + "-air-" + segment);
            airReleased = true;
            System.out.printf(java.util.Locale.ROOT, "PASS AIR_%s hero=%d segment=%s facing=%d asset=%s/%s frame=%d origin=%.3f,%.3f%n",
                familyName.toUpperCase(java.util.Locale.ROOT), hero, segment, facing, binding.getString("asset"), binding.getString("clip"), get(view, "drawnHeroFrame"),
                shot.originX, shot.originY);
        }
        if (record && local >= 0 && frame % 2 == 0) writeVideoFrame();
        if (step == takeLength - 1) {
            require(airReleased, "Không phát đạn trong lượt trên không " + take);
            if (take == 1) Gdx.app.exit();
        }
        frame++;
    }

    private void renderGroundRelease() {
        final int setup = 12, takeLength = 180;
        int local = frame - setup;
        int take = Math.max(0, local / takeLength), step = local < 0 ? -1 : local % takeLength;
        int facing = take % 2 == 0 ? 1 : -1;
        boolean charged = take >= 2;
        pressed = held = secondHeld = -1;
        comboMouseDown = step == 12;
        if (frame < hero) pressed = Input.Keys.F5;
        if (frame == 4) pressed = Input.Keys.F3;
        if (frame == 6 || frame == 8 && weapon == 2) pressed = Input.Keys.F6;
        if (step == 0) {
            pressed = Input.Keys.F7;
            airReleased = false;
        }
        if (step > 0 && step < 4) held = facing > 0 ? Input.Keys.D : Input.Keys.A;
        if (comboMouseDown) pressed = Input.Keys.F;
        if (charged && step >= 12 && step < 124) held = Input.Keys.R;
        game.render();
        Object view = get(game, "platformerRoom");
        DungeonEncounter combat = (DungeonEncounter) get(view, "encounter");
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        if (step == 0) {
            ReviewBench.setFloat(motion, "x", 390);
            ReviewBench.setFloat(motion, "previousX", 390);
        }
        if (combat.projectileFired()) {
            JsonValue pose = (JsonValue) get(view, "drawnHeroBinding");
            R521Assets art = (R521Assets) get(view, "art");
            int frameIndex = (int) get(view, "drawnHeroFrame");
            int expected = (weapon == 1 ? 10 : 26) + (charged ? 4 : 0);
            require((int) get(view, "hero") == hero && (int) get(view, "family") == weapon
                && motion.grounded() && combat.heavySwing() == charged && frameIndex == expected, "Đúng frame nhả trên mặt đất");
            String family = weapon == 1 ? "bow" : "magic";
            float[] offset = new float[2];
            float release = art.attackTime(pose, true, 0);
            require(art.socketOffset(pose, "release", release, 1, 116, facing, offset), "Có điểm nhả theo hướng đã khóa");
            float x = motion.x() + offset[0];
            float y = ((PlatformWorld) get(view, "world")).height - motion.y() + offset[1];
            Object effects = get(view, "effects");
            boolean matched = false;
            for (Object effect : (java.util.List<?>) get(effects, "active")) {
                if (("r522." + family).equals(get(effect, "asset"))
                    && Math.abs(x - (float) get(effect, "x")) < 0.01f
                    && Math.abs(y - (float) get(effect, "y")) < 0.01f) matched = true;
            }
            require(matched, "VFX nhả trùng socket đã vẽ");
            DungeonEncounter.Projectile shot = combat.lastRelease();
            float worldHeight = ((PlatformWorld) get(view, "world")).height;
            require(shot.socketShot && Math.abs(x - shot.originX) < 0.01f && Math.abs(y - (worldHeight - shot.originY)) < 0.01f,
                "Điểm phát vật phóng phải trùng socket và VFX");
            String action = charged ? "charged" : "primary";
            capture(family + "-" + action + "-" + facing);
            System.out.printf(java.util.Locale.ROOT, "PASS GROUND_VFX %s %s facing=%d frame=%d fx=%.2f,%.2f sim=%.2f,%.2f%n",
                family, action, facing, frameIndex, x, y, shot.originX, shot.originY);
            airReleased = true;
        }
        if (step == takeLength - 1) {
            require(airReleased, "Không nhả đạn trong lượt mặt đất " + take);
            if (take == 3) Gdx.app.exit();
        }
        frame++;
    }

    private void renderDashReview() {
        require(frame++ < 2300, "Hết thời gian replay A/B");
        pressed = held = secondHeld = -1;
        Object view = get(game, "platformerRoom");
        PlatformMotion before = (PlatformMotion) get(view, "motion");
        if (dashPrelude < 1 + hero + weapon) {
            if (dashPrelude == 0) {
                require(before.dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED, "Preview mới mặc định B");
                held = Input.Keys.ALT_LEFT;
                pressed = Input.Keys.F8;
            } else {
                pressed = dashPrelude <= hero ? Input.Keys.F5 : Input.Keys.F6;
            }
            game.render();
            require(((PlatformMotion) get(view, "motion")).dashProfile() == PlatformMotion.DashProfile.LINEAR_DECELERATION,
                "Giữ A khi chọn lớp hoặc vũ khí");
            dashPrelude++;
            return;
        }
        if (dashCase == 16) {
            verifyDashTransfers(view, before);
            return;
        }
        int scenario = ((dashCase & 1) << 2) | ((dashCase & 6) >> 1) | (dashCase & 8);
        scenario ^= (hero + weapon) % 2 == 0 ? 4 : 3;
        boolean air = (scenario & 1) != 0;
        int direction = (scenario & 2) == 0 ? 1 : -1;
        boolean variant = (scenario & 4) != 0;
        boolean showEffects = (scenario & 8) == 0;
        PlatformMotion.DashProfile requested = variant ? PlatformMotion.DashProfile.FRONT_LOADED : PlatformMotion.DashProfile.LINEAR_DECELERATION;
        if (dashFrame == 0) pressed = Input.Keys.F7;
        if (dashFrame == 1 && requested != before.dashProfile()) {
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
        if (dashMetrics) {
            if (dashFrame == 80) printDashMetric(view, 0, requested);
            game.render();
            if (dashFrame == 0) {
                require(((PlatformMotion) get(view, "motion")).dashProfile() == before.dashProfile(), "F7 giữ profile đã chọn");
            }
            if (dashFrame >= 80 && dashFrame < 92) printDashMetric(view, (dashFrame - 80) * 2 + 1, requested);
            pressed = -1;
            game.render();
            if (dashFrame >= 80 && dashFrame < 92) printDashMetric(view, (dashFrame - 80) * 2 + 2, requested);
        } else game.render();
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        DodgeAction dodge = (DodgeAction) get(view, "dodge");
        if (dashFrame >= 3 && dashFrame < 60) {
            SurfaceEffects contacts = (SurfaceEffects) get(view, "surfaceEffects");
            require(contacts.activeParticles() == 0, "Chạy thường trên đá không tạo hạt");
        }
        if (dashFrame == 80) {
            require(dodge.active() && motion.airDash() == air && motion.facing() == direction, "Hướng và mặt đỡ lúc bắt đầu");
            require(motion.activeDashProfile() == requested, "Profile thực khi lướt");
            require(showEffects == (boolean) get(view, "showEffects"), "Trạng thái VFX trong replay");
            JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
            String heroName = new String[] {"smith", "runebound", "rogue", "gadgeteer"}[hero];
            String family = new String[] {"native", "bow", "magic"}[weapon];
            R521Assets assets = (R521Assets) get(view, "art");
            JsonValue expectedBinding = assets.heroBinding(heroName, family, air ? "dash_air" : "dash_ground");
            require(binding != null && binding == expectedBinding, "Renderer dùng binding ground/air của họ vũ khí hiện tại");
            System.out.printf(java.util.Locale.ROOT, "DASH_CASE %d %s %s %s %s %s%n", dashCase,
                variant ? "B" : "A", air ? "air" : "ground", direction > 0 ? "right" : "left",
                showEffects ? "on" : "off", binding.getString("asset") + "/" + binding.getString("clip"));
        }
        if ((!dashMetrics || dashProofVideo) && dashFrame >= 67) {
            writeVideoFrame();
            JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
            int poseFrame = binding == null ? -1 : (int) get(view, "drawnHeroFrame");
            System.out.printf(java.util.Locale.ROOT, "DASH_FRAME %d %d %.3f %.3f %d%n",
                videoFrame++, dashFrame - 80, motion.x(), motion.y(), poseFrame);
        }
        if (dashFrame++ == 118) {
            require(!dodge.active() && Math.abs(motion.dashTravel() - 205) < 0.02f, "Quãng đường dash 205 px");
            dashFrame = 0;
            dashCase++;
        }
    }

    private void verifyDashTransfers(Object view, PlatformMotion motion) {
        PlatformMotion.DashProfile wanted = dashFrame >= 3
            ? PlatformMotion.DashProfile.FRONT_LOADED : PlatformMotion.DashProfile.LINEAR_DECELERATION;
        if (dashFrame == 0 || dashFrame == 3) {
            if (motion.dashProfile() != wanted) {
                held = Input.Keys.ALT_LEFT;
                pressed = Input.Keys.F8;
            }
        } else pressed = Input.Keys.F3;
        game.render();
        Object next = get(game, "platformerRoom");
        PlatformMotion actual = (PlatformMotion) get(next, "motion");
        require(actual.dashProfile() == wanted, "Profile sau đổi phòng " + wanted);
        if (pressed == Input.Keys.F3) {
            require(next != view && (boolean) get(next, "camp") == (dashFrame % 3 == 2), "Đổi phòng hai chiều");
            System.out.printf("DASH_TRANSFER %s %s %s%n", wanted, actual.dashProfile(), get(next, "scene"));
        }
        if (++dashFrame == 6) {
            System.out.printf("PASS dash A/B, ground/air, left/right, VFX on/off, hero=%d weapon=%d%n", hero, weapon);
            Gdx.app.exit();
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
        if (record) {
            if (phaseFrame == 0) System.out.printf("ENEMY_CASE %s %d %d%n", enemy.assetId, recorded, enemy.maxHealth);
            if (enemy.windup > 0 || enemy.recovery > 0) System.out.printf(java.util.Locale.ROOT,
                "ENEMY_FRAME %s %d %.3f %.3f %d%n", enemy.assetId, recorded, enemy.windup, enemy.recovery, enemy.hp);
            writeVideoFrame();
        }
        if (phaseFrame == 0) capture(enemy.assetId + "-idle");
        if (enemy.windup > 0 && !primaryHit) {
            capture(enemy.assetId + "-warning");
            primaryHit = true;
        }
        if (primaryHit && enemy.recovery > 0 && (!record || enemy.recovery < enemy.attack.recovery * 0.30f)) {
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

    private void printDashMetric(Object view, int tick, PlatformMotion.DashProfile requested) {
        PlatformMotion motion = (PlatformMotion) get(view, "motion");
        DodgeAction dodge = (DodgeAction) get(view, "dodge");
        SurfaceEffects surface = (SurfaceEffects) get(view, "surfaceEffects");
        Object binding = get(view, "drawnHeroBinding");
        String clip = binding == null ? "-" : ((JsonValue) binding).getString("clip");
        if (tick == 0) {
            dashPreviousX = dashOrigin = motion.x();
            dashStamina = dodge.stamina();
        }
        float velocity = (motion.x() - dashPreviousX) / PlatformMotion.STEP;
        dashPreviousX = motion.x();
        String active = tick == 0 ? "-" : motion.activeDashProfile().name();
        System.out.printf(java.util.Locale.ROOT, "DASH_TICK %d %d %.6f %.6f %.6f %s %s %.4f %s %d %d %s %s %s %s%n",
            dashCase, tick, motion.x(), motion.y(), velocity, motion.grounded(), dodge.invulnerable(),
            dodge.stamina(), motion.dodgeResult(), get(view, "drawnHeroFrame"), surface.activeParticles(), clip,
            requested, motion.dashProfile(), active);
        double t = tick / 120.0;
        double expected = requested == PlatformMotion.DashProfile.FRONT_LOADED
            ? 400 * t + 125 * (1 - Math.pow(1 - t / 0.2, 3)) : 1375 * t - 1750 * t * t;
        require(Math.abs(Math.abs(motion.x() - dashOrigin) - expected) <= 0.05, "Đường cong ở tick " + tick + " ca " + dashCase);
        require(motion.dashProfile() == requested, "Profile cấu hình ở tick " + tick);
        require(tick == 0 || motion.activeDashProfile() == requested, "Profile thực ở tick " + tick);
        require((motion.dodgeResult() == DodgeAction.Result.STARTED) == (tick == 1), "Chỉ bắt đầu một lần");
        require(Math.abs(dodge.stamina() - (dashStamina - (tick == 0 ? 0 : 20))) < 0.05f, "Chỉ trừ thể lực một lần");
        require(dodge.invulnerable() == (tick >= 5 && tick < 24), "Khung miễn thương ở tick " + tick);
        if (!motion.grounded()) require(surface.activeParticles() == 0, "Không phát hạt tiếp xúc khi đang bay");
    }

    private void captureTelemetry() {
        Object view = get(game, "platformerRoom");
        if (view == null) return;
        if (phaseFrame == 0) {
            String mode = String.valueOf(get(get(view, "lighting"), "mode"));
            System.out.printf("REPLAY_PHASE %d %d %s%n", phase, recorded, mode);
            if (phase == 2 && !dashShaderReported) {
                dashShaderReported = true;
                capture("shader-room");
            }
            if (phase == 13) capture("shader-camp");
        }
        if (phase == 13 && phaseFrame == 8) capture("shader-camp-mode");
        if (phase != 9 && phase != 18 && phase != 19 && phase != 20 && phase != 21) return;
        DungeonEncounter e = (DungeonEncounter) get(view, "encounter");
        PlatformCombat c = (PlatformCombat) get(view, "combatInputs");
        DodgeAction dodge = (DodgeAction) get(view, "dodge");
        DungeonEncounter.Rat[] actors = e.rats();
        int hp = 0;
        for (DungeonEncounter.Rat rat : actors) hp += rat.hp;
        String kind = c.skills().casting() == null ? "-" : c.skills().casting().id;
        if (!kind.equals(lastSkill)) {
            if (!kind.equals("-")) System.out.printf("SKILL_ONSET %s %d%n", kind, recorded);
            lastSkill = kind;
        }
        if (phaseFrame == 0) lastImpactHealth = hp;
        JsonValue binding = (JsonValue) get(view, "drawnHeroBinding");
        String b = binding == null ? "-" : binding.getString("asset") + "/" + binding.getString("clip");
        System.out.printf(java.util.Locale.ROOT, "COMBAT_FRAME %d %d %d %s %d %d %.3f %d %d %d %s %.4f %.4f %d %s %s %s%n",
            phase, recorded, c.combo(), b, get(view, "drawnHeroFrame"), hp, dodge.stamina(), e.ammunition(), e.projectiles().size(),
            get(view, "hitstopTicks"), e.swinging(), e.hammerElapsed(), e.swingDuration(), e.health(), e.guarding(), e.attackCommitted(), kind);
        if (debug && hp < lastImpactHealth) capture("contact-" + recorded);
        lastImpactHealth = hp;
    }

    private void capture(String name) {
        if (traceOnly) return;
        Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local(output + "/" + name + ".png"), image, -1, true);
        image.dispose();
    }

    private void writeVideoFrame() {
        int width = Gdx.graphics.getBackBufferWidth(), height = Gdx.graphics.getBackBufferHeight();
        try {
            if (video == null) {
                encoder = new ProcessBuilder(System.getProperty("ironbound.qa.python", "python"), "-X", "utf8", "tools/record_r521.py", width + "",
                    height + "", output + "/playback.mp4").redirectError(ProcessBuilder.Redirect.INHERIT).start();
                video = new java.io.BufferedOutputStream(encoder.getOutputStream());
                pixels = new byte[width * height * 4];
            }
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, width, height);
            image.getPixels().position(0);
            image.getPixels().get(pixels);
            image.dispose();
            video.write(pixels);
            recorded++;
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
