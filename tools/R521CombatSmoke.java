package gearsmith.game.scene;

import com.badlogic.gdx.files.FileHandle;
import gearsmith.game.application.BountyRun;
import gearsmith.game.application.PlatformSession;
import gearsmith.game.application.PlatformRpg;
import gearsmith.game.application.PlatformTutorial.Lesson;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.combat.ClassActions;
import gearsmith.game.combat.ClassSkill;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.EnemyAttack;
import gearsmith.game.config.R5GameplayData;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.platformer.PlatformHazard;
import gearsmith.game.platformer.AttackPress;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformWorld;
import gearsmith.game.progression.LevelProgression;
import gearsmith.game.progression.ForgeService;
import gearsmith.game.save.PlatformSave;

public final class R521CombatSmoke {
    private static final JsonValue BASE = new JsonReader().parse(new FileHandle("frontend/assets/data/progression/rules.json"));
    private static final JsonValue MANIFEST = new JsonReader().parse(new FileHandle("frontend/assets/data/campaign.json"));
    private static final JsonValue HEROES = MANIFEST.require("heroes");
    private static final float STEP = PlatformMotion.STEP;

    public static void main(String[] args) {
        campaignLayouts();
        bossDefeatReset();
        bountyProgression();
        activeRune();
        chapterHazards();
        for (JsonValue hero : HEROES) {
            Fixture fixture = new Fixture(hero, 800, 610);
            combo(fixture);
            for (String family : new String[] {"native", "bow", "magic"}) comboHits(hero, family);
            airborneMagic(hero);
            roomTransfer(hero);
            dashAttackBuffer(hero, 2, false);
            dashAttackBuffer(hero, 20, true);
            for (int slot = 0; slot < 2; slot++) {
                skill(hero, slot);
                skillTargets(hero, slot);
            }
        }
        terrain();
        projectileBeforeWall();
        rogueVolley();
        airSocketTargets();
        groundSocketTargets();
        repeatedEnemyAttack();
        platformTutorial();
        platformRpg();
        attackGesture();
        System.out.println("PASS: chuỗi ba đòn của bốn lớp, tám kỹ năng, giới hạn tầng và tuần tra.");
    }

    private static void campaignLayouts() {
        JsonValue layouts = new JsonReader().parse(new FileHandle("frontend/assets/data/scenes/platform-layouts.json"));
        JsonValue campaign = MANIFEST.require("campaign");
        PlatformSceneData scenes = new PlatformSceneData(layouts, campaign);
        require(layouts.require("scenes").size == 19 && campaign.require("rooms").size == 19, "Đủ 19 ID cảnh canonical");
        PlatformSceneData.Gate openingGate = scenes.gates("camp")[0];
        require("quest_ember_started".equals(openingGate.requirement) && "dungeon_entry".equals(openingGate.arrival.scene),
            "Giữ điều kiện cổng mở đầu từ manifest");
        PlatformSceneData.Arrival bossEntry = scenes.arrival("jailer_arena", "holding_hall.exit.2");
        PlatformSceneData.Arrival retry = scenes.retryBefore(bossEntry);
        require(retry != null && "holding_hall".equals(retry.scene) && scenes.arrival(retry.scene, retry.spawnId).x == retry.x,
            "Chốt ngoài đấu trường dùng được sau Continue");
        JsonValue gate = layouts.require("scenes").require("camp").require("exits").get(0);
        gate.remove("requires");
        try {
            new PlatformSceneData(layouts, campaign);
            throw new AssertionError("Layout thiếu điều kiện cổng phải bị từ chối");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("camp/exits/0"), "Xác định đúng cổng sai manifest");
        }
        System.out.println("PASS 19 layout canonical: ID cảnh, vị trí prop/địch và điều kiện cổng");
    }

    private static void bossDefeatReset() {
        JsonValue hero = HEROES.get(0), campaign = MANIFEST.require("campaign");
        PlatformWorld world = rpgWorld();
        PlatformSession camp = rpgCamp(hero, "native");
        camp.useCampaign(campaign);
        camp.acceptQuest();
        DungeonEncounter.Rat jailer = R5GameplayData.readEnemy(campaign.require("enemies").require("enemy.jailer"),
            420, 610, camp.encounter());
        jailer.spawnId = "jailer_arena/enemy.jailer/470,278";
        PlatformSession arena = camp.enterRoom(world, "jailer_arena", 100, 610, false, () -> new DungeonEncounter.Rat[] {jailer});
        require(jailer.maxHealth == 330, "HP canonical của Cai Ngục");
        jailer.hp = 40;
        jailer.x = 435;
        jailer.recovery = 1;
        java.util.function.Supplier<DungeonEncounter.Rat[]> alreadyLoaded = () -> {
            throw new AssertionError("Cảnh đã nạp cần giữ đối tượng quái");
        };
        camp = arena.enterRoom(world, "camp", 100, 610, true, alreadyLoaded);
        arena = camp.enterRoom(world, "jailer_arena", 100, 610, false, alreadyLoaded);
        require(jailer.hp == 40 && jailer.x == 435 && jailer.recovery == 1, "Đi cửa khi còn sống giữ Cai Ngục 40/330");

        int wallet = arena.rpg().gold();
        arena.encounter().restorePools(0, arena.encounter().savedAmmo());
        PlatformSave pending = PlatformSave.parse(arena.snapshot("jailer_arena", "holding_hall.exit.2", "hero.smith", "native").toJson());
        PlatformSession reloaded = rpgCamp(hero, "native");
        reloaded.useCampaign(campaign);
        DungeonEncounter.Rat resumedBoss = R5GameplayData.readEnemy(campaign.require("enemies").require("enemy.jailer"),
            420, 610, reloaded.encounter());
        resumedBoss.spawnId = jailer.spawnId;
        reloaded = reloaded.enterRoom(world, "jailer_arena", 100, 610, false, () -> new DungeonEncounter.Rat[] {resumedBoss});
        reloaded.restore(pending, world);
        require(reloaded.encounter().health() == 0 && resumedBoss.hp == 40, "Continue mở lại trạng thái tử trận");
        reloaded = reloaded.enterRoom(world, "camp", 100, 610, true, alreadyLoaded);
        reloaded.recoverAfterDefeat();
        arena = reloaded.enterRoom(world, "jailer_arena", 100, 610, false, alreadyLoaded);
        require(resumedBoss.hp == 330 && resumedBoss.x == 420 && resumedBoss.windup == 0 && resumedBoss.recovery == 0,
            "Hồi sinh sau Continue đặt lại Cai Ngục từ 40 lên 330");
        require(arena.encounter().health() == 110 && arena.rpg().gold() == wallet, "Hồi HP giữ nguyên ví");

        resumedBoss.hp = 0;
        require(arena.progression().awardOnce(resumedBoss.spawnId, 150), "Bố trí sổ XP đã thưởng của Cai Ngục");
        arena.encounter().restorePools(0, arena.encounter().savedAmmo());
        reloaded = arena.enterRoom(world, "camp", 100, 610, true, alreadyLoaded);
        reloaded.recoverAfterDefeat();
        arena = reloaded.enterRoom(world, "jailer_arena", 100, 610, false, alreadyLoaded);
        require(resumedBoss.hp == 0 && arena.canCollect("ember_reward", "collect_ember", null)
            && !arena.progression().awardOnce(resumedBoss.spawnId, 150), "Boss đã thắng giữ vật chứng và sổ thưởng");
        System.out.println("PASS Cai Ngục 40/330 qua cửa, reset 330 sau Continue tử trận, giữ vật chứng khi đã hạ");
    }

    private static void bountyProgression() {
        JsonValue hero = HEROES.get(0), campaign = MANIFEST.require("campaign");
        JsonValue contracts = campaign.require("bounties");
        String ember = "jailer_defeated_and_ember_collected";
        for (boolean optionalLore : new boolean[] {false, true}) {
            PlatformSession camp = rpgCamp(hero, "native");
            camp.useCampaign(campaign);
            int openingXp = 0;
            int roomCount = 0;
            for (JsonValue room : campaign.require("rooms")) {
                if (roomCount++ == 5) break;
                for (JsonValue enemy : room.require("enemySpawns")) {
                    openingXp += campaign.require("enemyXp").getInt(enemy.getString("asset"));
                }
            }
            camp.progression().award(openingXp);
            require(camp.startBounty("bounty.dungeon", "bounty.dungeon.1") == null, "Hợp đồng khóa trước khi lấy Mảnh Tàn Lửa");
            if (optionalLore) camp.rememberFlag("blueprint_collected");
            camp.rememberFlag(ember);
            require(camp.progression().experience() == (optionalLore ? 382 : 337)
                && !camp.meetsGateRequirement("forest_entry", ember), "Chương I chưa đủ cấp trước bounty");

            BountyRun run = camp.startBounty("bounty.dungeon", "bounty.dungeon.1");
            require(run != null && run.experience == 212, "Có thể nhận hợp đồng trước cổng cấp 5");
            PlatformWorld world = rpgWorld();
            DungeonEncounter.Rat[] clearedFixture = new DungeonEncounter.Rat[0];
            PlatformSession hunt = camp.enterRoom(world, "holding_hall", 100, 610, false, () -> clearedFixture, run);
            require(hunt.advanceBounty(() -> clearedFixture) == null, "Đợt đầu không thưởng");
            require(hunt.advanceBounty(() -> clearedFixture) != null && hunt.advanceBounty(() -> clearedFixture) == null,
                "Kiểm thưởng một lần trên mỗi lượt hợp đồng");
            require(hunt.progression().experience() == (optionalLore ? 594 : 549) && hunt.meetsGateRequirement("forest_entry", ember),
                "Hợp đồng đủ mở cổng cấp 5 theo cả hai nhánh");
        }
        for (JsonValue definition : contracts.require("bounties")) {
            for (JsonValue variant : definition.require("variants")) {
                BountyRun run = new BountyRun(definition, variant,
                    contracts.require("overlevelScaling"), definition.getInt("recommendedMaxLevel") + 6);
                require(run.experience == (int) (variant.getInt("xpOnClear") * 0.2) && run.lootMultiplier == 0.1f,
                    "Giảm thưởng theo cấp nhận hợp đồng " + variant.getString("id"));
                int waves = 0;
                do {
                    int size = 0;
                    for (JsonValue group : run.enemies()) {
                        campaign.require("enemies").require(group.getString("enemyAssetId"));
                        size += group.getInt("count");
                    }
                    require(size > 0 && size <= run.maxWaveSize(), "Số địch trong đợt hợp lệ");
                    waves++;
                } while (run.nextWave());
                require(waves == variant.require("waves").size, "Chạy đủ số đợt theo manifest");
            }
        }
        System.out.println("PASS XP Chương I: 337/382 + 212 mở cổng cấp 5; dữ liệu đủ 10 biến thể hợp đồng");
    }

    private static void activeRune() {
        JsonValue campaign = MANIFEST.require("campaign");
        PlatformWorld world = rpgWorld();
        JsonValue rune = campaign.require("items").require("fire_rune");
        float cost = campaign.require("itemEffects").require("rune_fire").getFloat("emberCost");
        String[] families = {"native", "bow", "magic", "native"};
        for (int i = 0; i < HEROES.size; i++) {
            JsonValue hero = HEROES.get(i);
            PlatformSession camp = rpgCamp(hero, families[i]);
            camp.useCampaign(campaign);
            camp.rememberFlag("jailer_defeated_and_ember_collected");
            PlatformRpg rpg = camp.rpg();
            ForgeService.Offer socket = rpg.forgeOffers(ForgeService.Action.SOCKET).get(0);
            require(rpg.executeForge(socket) != null && rpg.runeReady(), "Khảm Rune Lửa theo chương");
            int durability = rpg.condition(rune).durability;
            float ember = camp.combat().skills().ember();
            camp.resolveCombat(false, false, false, false, false, true);
            require(camp.committedRune() == null && rpg.condition(rune).durability == durability, "Không thi triển Rune trong Trại");

            DungeonEncounter.Rat rat = R5GameplayData.readEnemy(campaign.require("enemies").require("enemy.rat"),
                330, 610, camp.encounter());
            rat.spawnId = "dungeon_entry/enemy.rat/385,295";
            PlatformSession room = camp.enterRoom(world, "dungeon_entry", 160, 610, false, () -> new DungeonEncounter.Rat[] {rat});
            room.resolveCombat(false, false, false, false, false, true);
            require(room.committedRune() == null && rpg.condition(rune).durability == durability
                && room.combat().skills().ember() == ember, "Rune hụt giữ Ember và độ bền");
            rat.x = 212;
            room.resolveCombat(true, false, false, false, false, true);
            require("rune_fire".equals(room.committedRune()) && rat.hp < rat.maxHealth && !room.encounter().swinging()
                && room.combat().skills().ember() == ember - cost && rpg.condition(rune).durability == durability - 1,
                "Rune trúng một lần và ưu tiên trước đòn thường cùng tick");
            room.resolveCombat(false, false, false, false, false, true);
            require(room.committedRune() == null && rpg.activeRuneCooldown() > 0 && rpg.condition(rune).durability == durability - 1,
                "Hồi chiêu khóa lần thi triển kế tiếp");

            PlatformSave saved = PlatformSave.parse(room.snapshot("dungeon_entry", "camp.exit.0", hero.getString("id"), families[i]).toJson());
            PlatformSession continued = rpgCamp(hero, families[i]);
            continued.useCampaign(campaign);
            continued.restore(saved, world);
            require(continued.rpg().activeRuneCooldown() == rpg.activeRuneCooldown() && continued.rpg().condition(rune).durability == durability - 1,
                "Continue giữ Rune, độ bền và hồi chiêu theo hiệu ứng");
        }
        System.out.println("PASS Rune active: 4 lớp, Native/Bow/Magic, nhả hụt, trúng một lần, hồi chiêu và Continue");
    }

    private static void chapterHazards() {
        Fixture f = new Fixture(HEROES.get(0), 800, 610);
        f.combat.activateEnemies(new DungeonEncounter.Rat[0]);
        PlatformHazard spike = new PlatformHazard("spike_trap", 100, 610, 22, 32, 3.2f, 0.6f, 0.3f, 12, false);
        PlatformHazard above = new PlatformHazard("steam_vent", 100, 410, 27, 68, 3.2f, 0.6f, 0.3f, 14, true);
        int changes = 0, initialHp = f.combat.health();
        boolean warned = false;
        for (int i = 0; i < 380; i++) {
            int hp = f.combat.health();
            f.step(false, false);
            spike.step(f.motion, f.combat, f.dodge);
            warned |= spike.warning();
            if (hp != f.combat.health()) {
                require(warned && spike.active(), "Bẫy chỉ gây sát thương trong nhịp mở sau khi báo chiêu");
                changes++;
            }
            int after = f.combat.health();
            above.step(f.motion, f.combat, f.dodge);
            require(after == f.combat.health(), "Bẫy không đánh xuyên tầng");
        }
        require(changes == 1 && f.combat.health() < initialHp, "Một lần sát thương trên mỗi nhịp mở");
        System.out.printf("PASS Chương I hazard fixture: HP=%d->%d, active hits=%d%n", initialHp, f.combat.health(), changes);
    }

    private static void platformRpg() {
        JsonValue campaign = MANIFEST.require("campaign"), hero = HEROES.get(2);
        JsonValue catalog = campaign.require("items");
        JsonValue ammoWeapon = catalog.require("steam_pistols"), cap = catalog.require("leather_cap");
        JsonValue scrap = catalog.require("scrap"), iron = catalog.require("iron_gear");
        JsonValue potion = catalog.require("health_potion");
        PlatformSession camp = rpgCamp(hero, "native");
        PlatformRpg rpg = camp.rpg();
        require(rpg.gold() == 30 && rpg.ownedCount("scrap") == 2 && rpg.ownedCount("health_potion") == 3,
            "Túi đồ khởi đầu dùng bảng R5");
        require(!rpg.buy(iron) && !rpg.transferStorage(cap, false) && !rpg.sell(ammoWeapon),
            "Thương nhân và kho từ chối nguyên liệu khóa, trang bị đang mặc và vũ khí khóa bán");
        int fullHealth = camp.encounter().maxHealth();
        require(rpg.equip(cap) && rpg.transferStorage(cap, false) && !rpg.canEquip(cap), "Có thể cất mũ đã tháo");
        require(rpg.transferStorage(cap, true) && rpg.equip(cap) && camp.encounter().maxHealth() == fullHealth,
            "Rút kho và trang bị lại áp dụng chỉ số");
        require(rpg.transferStorage(scrap, false) && rpg.items().get("scrap") == 1 && rpg.ownedCount("scrap") == 2,
            "Cất nguyên liệu giữ tổng sở hữu");
        camp.acceptQuest();
        require(rpg.buy(iron), "Mở giao dịch nguyên liệu Chương I khi nhận nhiệm vụ");
        ForgeService.Offer wrench = forgeOffer(rpg, "recipe.forge_wrench");
        require(!wrench.valid() && rpg.executeForge(wrench) == null, "Lò rèn chỉ lấy nguyên liệu trong túi");
        require(rpg.transferStorage(scrap, true), "Rút nguyên liệu khỏi kho");
        wrench = forgeOffer(rpg, "recipe.forge_wrench");
        int wallet = rpg.gold();
        require(Integer.valueOf(1).equals(rpg.executeForge(wrench)) && rpg.gold() == wallet - wrench.coin
            && !rpg.items().containsKey("scrap") && !rpg.items().containsKey("iron_gear") && rpg.ownedCount("forge_wrench") == 1,
            "Rèn thành công trừ đúng nguyên liệu và xu");
        require(rpg.executeForge(wrench) == null && rpg.gold() == wallet - wrench.coin, "Từ chối xác nhận công thức lần hai");
        int sale = rpg.salePrice(potion);
        require(rpg.sell(potion) && rpg.gold() == wallet - wrench.coin + sale, "Bán theo giá gốc");
        camp.encounter().restorePools(fullHealth - 50, 4);
        require(rpg.requestConsumable("health_potion") && camp.encounter().health() == fullHealth - 15
            && rpg.ownedCount("health_potion") == 1 && !rpg.requestConsumable("health_potion"),
            "Vật phẩm nhanh chỉ trừ khi có hiệu lực và giữ hồi chiêu");
        rpg.visitService("open_forge");
        rpg.visitService("talk_merchant");
        require(camp.objectiveComplete(campaign.require("missions").require("camp"),
                new JsonReader().parse("{kind:prop_interaction,interaction:open_shop}")), "Ghé thương nhân cập nhật nhật ký");
        PlatformWorld world = rpgWorld();
        PlatformSession dungeon = camp.enterRoom(world, "dungeon_entry", 160, 610, false,
            () -> new DungeonEncounter.Rat[0]);
        dungeon.collectJournal();
        dungeon.collectJournal();
        require(dungeon.rpg() == rpg && rpg.ownedCount("journal") == 1 && !rpg.canStore(potion) && !rpg.sell(potion),
            "RPG đi theo phiên, nhật ký chỉ nhận một lần và Hầm không giao dịch");
        PlatformSave save = dungeon.snapshot("dungeon_entry", "camp.exit.0", hero.getString("id"), rpg.family());
        PlatformSave persisted = PlatformSave.parse(save.toJson());
        PlatformRpg.validateSave(campaign, hero, persisted);
        PlatformSession resumed = rpgCamp(hero, persisted.family);
        resumed.restore(persisted, world);
        resumed.collectJournal();
        require(resumed.rpg().gold() == rpg.gold() && resumed.rpg().ownedCount("journal") == 1
            && resumed.rpg().ownedCount("forge_wrench") == 1 && !resumed.rpg().canUseConsumable("health_potion")
            && resumed.encounter().ammunition() == 4, "Continue giữ RPG, nhật ký, đạn và hồi chiêu");
        JsonValue legacy = new JsonReader().parse(save.toJson());
        legacy.remove("economy");
        for (int version = 3; version >= 1; version--) {
            legacy.require("version").set(version, null);
            if (version < 3) legacy.remove("tutorialProgress");
            if (version < 2) { legacy.remove("journalCollected"); legacy.remove("quest_ember_started"); }
            PlatformSave migrated = PlatformSave.parse(legacy.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
            resumed = rpgCamp(hero, migrated.family);
            resumed.restore(migrated, world);
            require(resumed.questStarted() && resumed.rpg().gold() == 30 && resumed.rpg().ownedCount("journal") == (version == 1 ? 0 : 1),
                "Bản lưu platformer v" + version + " nhận tài sản khởi đầu và nhật ký đã thu");
        }
        JsonValue broken = new JsonReader().parse(save.toJson());
        broken.require("economy").require("items").require("health_potion").set(99L, null);
        try {
            PlatformRpg.validateSave(campaign, hero, PlatformSave.parse(broken.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json)));
            throw new AssertionError("Đã chấp nhận túi vượt giới hạn");
        } catch (IllegalArgumentException expected) {
            System.out.println("PASS RPG: giới hạn túi, trang bị, kho, cửa hàng, Forge, dùng vật phẩm, nhật ký và save v1–v4");
        }
    }

    private static ForgeService.Offer forgeOffer(PlatformRpg rpg, String key) {
        for (ForgeService.Offer offer : rpg.forgeOffers(ForgeService.Action.CRAFT)) {
            if (key.equals(offer.key)) return offer;
        }
        throw new AssertionError(key);
    }

    private static PlatformWorld rpgWorld() {
        return new PlatformWorld(1200, 720,
            new PlatformWorld.Surface[] {new PlatformWorld.Surface(0, 610, 1200, 110, false)}, new PlatformWorld.Ladder[0]);
    }

    private static PlatformSession rpgCamp(JsonValue hero, String family) {
        Fixture fixture = new Fixture(hero, 160, 610);
        PlatformWorld world = rpgWorld();
        fixture.combat.activateEnemies(new DungeonEncounter.Rat[0]);
        PlatformMotion motion = new PlatformMotion(world, fixture.dodge, 160, 610);
        float ember = hero.require("stats").getFloat("maxEmber");
        PlatformCombat input = new PlatformCombat(world, motion, fixture.combat, fixture.dodge,
            fixture.input.skills().definitions(), ember);
        LevelProgression levels = R5GameplayData.readProgression(BASE.require("progression").require("levels"));
        JsonValue campaign = MANIFEST.require("campaign");
        PlatformSession camp = new PlatformSession(motion, fixture.dodge, fixture.combat, input, levels,
            R5GameplayData.readRewards(campaign.require("enemyXp")), fixture.school, 1, ember, "camp", true);
        camp.useRpg(new PlatformRpg(campaign, hero, family));
        return camp;
    }

    private static void platformTutorial() {
        JsonValue hero = HEROES.get(0);
        Fixture fixture = new Fixture(hero, 800, 610);
        PlatformWorld world = new PlatformWorld(1200, 720, new PlatformWorld.Surface[] {
            new PlatformWorld.Surface(0, 610, 1200, 110, false),
            new PlatformWorld.Surface(100, 510, 400, 28, true)
        }, new PlatformWorld.Ladder[] { new PlatformWorld.Ladder(220, 38, 510, 610) });
        PlatformMotion motion = new PlatformMotion(world, fixture.dodge, 160, 610);
        PlatformCombat input = new PlatformCombat(world, motion, fixture.combat, fixture.dodge,
            fixture.input.skills().definitions(), 60);
        LevelProgression levels = R5GameplayData.readProgression(BASE.require("progression").require("levels"));
        PlatformSession session = new PlatformSession(motion, fixture.dodge, fixture.combat, input, levels,
            java.util.Collections.singletonMap("enemy.rat", 18), fixture.school, 1, 60, "dungeon_entry", false);
        for (int i = 0; i < 28; i++) session.move(1, 0, false, false, false, false, false, -1, 1);
        require(session.tutorial().done(Lesson.MOVE), "Di chuyển đạt khi đã đi đủ quãng đường");
        session.move(0, -1, false, false, false, false, false, -1, 1);
        for (int i = 0; i < 110 && !motion.grounded(); i++) session.move(0, -1, false, false, false, false, false, -1, 1);
        require(motion.y() == 510 && session.tutorial().done(Lesson.CLIMB), "Leo thang thật lên bục");
        session.move(0, 0, false, false, true, false, false, -1, 1);
        require(session.tutorial().done(Lesson.DROP) && !motion.grounded(), "Rơi xuyên bục thật");
        for (int i = 0; i < 120 && !motion.grounded(); i++) session.move(0, 0, false, false, false, false, false, -1, 1);
        session.move(0, 0, true, true, false, false, false, -1, 1);
        session.move(1, 0, false, false, false, true, false, -1, 1);
        require(session.tutorial().done(Lesson.JUMP) && session.tutorial().done(Lesson.DASH), "Nhảy rồi lướt thật");
        for (int i = 0; i < 100; i++) session.move(0, 0, false, false, false, false, false, -1, 1);
        session.resolveCombat(true, false, false, false, false);
        for (int i = 0; i < 100; i++) session.resolveCombat(false, false, false, false, false);
        require(session.tutorial().done(Lesson.ATTACK), "Đòn thường phải tới thời điểm chạm");
        session.resolveCombat(false, true, true, false, false);
        for (int i = 0; i < 70; i++) session.resolveCombat(false, false, true, false, false);
        for (int i = 0; i < 100; i++) session.resolveCombat(false, false, false, false, false);
        require(session.tutorial().done(Lesson.CHARGE), "Tích lực phải nhả đòn");
        session.resolveCombat(false, false, false, true, false);
        require(session.tutorial().complete(), "Đỡ và hoàn thành tám bài");
        require(levels.experience() == 0 && !session.questStarted(), "Bài tập không cấp EXP hoặc tự nhận nhiệm vụ");
        session.tutorial().restart();
        require(session.tutorial().snapshot() == 0, "Xem lại xóa tiến độ bài tập");
    }

    private static void repeatedEnemyAttack() {
        Fixture fixture = new Fixture(HEROES.get(0), 500, 610);
        EnemyAttack attack = new EnemyAttack("test.repeated", EnemyAttack.Shape.CIRCLE, 56, 0.1f, 1.05f,
            48, 0, 0, 0, true, false, 0, 0, 0.55f, false);
        DungeonEncounter.Rat enemy = new DungeonEncounter.Rat("enemy.final_forge_guardian", 500, 610, 1050, 0, 0,
            new EnemyAttack[] {attack}, 0);
        fixture.combat.activateEnemies(new DungeonEncounter.Rat[] {enemy});
        DungeonEncounter.Walkable space = (x, y) -> true;
        fixture.combat.step(STEP, 560, 610, fixture.dodge, space);
        require(attack.id.equals(fixture.combat.enemyWarning()) && enemy.zoneX == 560, "Báo chiêu thứ nhất khóa vị trí");
        int first = 0;
        for (int tick = 1; tick <= 120; tick++) {
            fixture.combat.step(STEP, 620, 610, fixture.dodge, space);
            if (!enemy.attackActive) continue;
            if (first == 0) {
                first = tick;
                require(enemy.impactX() == 560 && enemy.impactY() == 610 && enemy.strikeNumber() == 1
                    && fixture.combat.health() == fixture.combat.maxHealth(),
                    "Đòn thứ nhất hụt tại vùng đã báo, VFX dùng cùng tọa độ");
                require(attack.id.equals(fixture.combat.enemyWarning()) && enemy.zoneX == 620,
                    "Báo chiêu thứ hai khóa ở vị trí mới ngay khi đòn đầu chạm");
            } else {
                require(tick - first == 66 && enemy.impactX() == 620 && enemy.strikeNumber() == 2
                    && fixture.combat.health() < fixture.combat.maxHealth(),
                    "Đòn thứ hai chạm vùng mới sau đúng 550 ms ở 120 Hz");
                return;
            }
        }
        throw new AssertionError("Thiếu nhịp thứ hai của đòn lặp");
    }

    private static void attackGesture() {
        AttackPress input = new AttackPress();
        input.update(STEP, true, true);
        require(!input.tap() && !input.chargeStart(), "Nhấn đầu chưa biết tap hay giữ");
        input.update(STEP, false, false);
        require(input.tap() && !input.chargeHeld(), "Tap ra đòn ngay khi nhả");
        input.update(STEP, false, false);
        require(!input.tap(), "Không lặp tap ở khung sau");
        input.update(STEP, true, true);
        int starts = 0;
        for (int i = 0; i < 40; i++) {
            input.update(STEP, false, true);
            if (input.chargeStart()) starts++;
            require(!input.tap(), "Giữ chuột không phát đòn thường");
        }
        require(starts == 1 && input.chargeHeld(), "Tích lực đúng một lần");
        input.update(STEP, false, false);
        require(!input.tap() && !input.chargeHeld(), "Nhả tích lực không phát tap");
        input.update(STEP, true, true);
        input.cancel(true);
        input.update(STEP, false, false);
        require(!input.tap(), "Nhả sau khi mất focus hoặc mở menu không tấn công");
    }

    private static void roomTransfer(JsonValue hero) {
        Fixture f = new Fixture(hero, 129, 610);
        LevelProgression levels = R5GameplayData.readProgression(BASE.require("progression").require("levels"));
        float ember = f.input.skills().maximum();
        DungeonEncounter.Rat[] enemies = f.combat.rats();
        enemies[0].spawnId = "dungeon_entry/enemy.rat/385,295";
        f.combat.activateEnemies(new DungeonEncounter.Rat[0]);
        PlatformSession camp = new PlatformSession(f.motion, f.dodge, f.combat, f.input, levels,
            java.util.Collections.singletonMap("enemy.rat", 12), f.school, 1, ember, "camp", true);
        require(!camp.visited("dungeon_entry") && !camp.hasFlag("entry_clear"), "Chưa khám phá Hầm khi mới ở Trại");
        camp.acceptQuest();
        camp.motion().setDashProfile(PlatformMotion.DashProfile.LINEAR_DECELERATION);
        PlatformSession room = camp.enterRoom(f.world, "dungeon_entry", 100, 610, false, () -> enemies);
        require(room.motion().dashProfile() == PlatformMotion.DashProfile.LINEAR_DECELERATION, "Giữ A từ Trại vào Hầm");
        for (int i = 0; i < 1200 && enemies[0].hp > 0; i++) {
            room.move(0, 0, false, false, false, false, false, -1, 1);
            room.resolveCombat(i % 12 == 0, false, false, false, false);
        }
        require(enemies[0].hp == 0 && levels.experience() == 12, "XP qua đòn trúng thực");
        require(room.visited("dungeon_entry") && room.hasFlag("entry_clear"), "Nhật ký đọc mục tiêu khi dọn hết địch");
        f.dodge.request();
        room.combat().skills().restore(new float[] {ember - 1, 2, 4});
        int hp = f.combat.health(), ammo = f.combat.ammunition();
        float stamina = f.dodge.stamina(), cooldown = f.combat.primaryCooldownRemaining();
        java.util.function.Supplier<DungeonEncounter.Rat[]> unexpected = () -> { throw new AssertionError("Spawn lại"); };
        camp = room.enterRoom(f.world, "camp", 100, 610, true, unexpected);
        require(camp.hasFlag("entry_clear"), "Nhật ký giữ mục tiêu Hầm khi quay về Trại");
        require(camp.motion().dashProfile() == PlatformMotion.DashProfile.LINEAR_DECELERATION, "Giữ A từ Hầm về Trại");
        camp.motion().setDashProfile(PlatformMotion.DashProfile.FRONT_LOADED);
        room = camp.enterRoom(f.world, "dungeon_entry", 100, 610, false, unexpected);
        require(room.motion().dashProfile() == PlatformMotion.DashProfile.FRONT_LOADED, "Giữ B khi vào lại Hầm");
        require(room.encounter().rats()[0] == enemies[0] && enemies[0].hp == 0, "Trạng thái địch qua cửa");
        require(room.encounter().health() == hp && room.encounter().ammunition() == ammo
            && room.dodge().stamina() == stamina && room.encounter().primaryCooldownRemaining() == cooldown,
            "HP, đạn, thể lực và hồi đòn qua cửa");
        require(!room.dodge().active() && !room.dodge().tryStart(), "Qua cửa giữ hồi lướt");
        require(room.combat().skills().ember() == ember - 1 && room.combat().skills().cooldown(1) == 4,
            "Ember và hồi kỹ năng qua cửa");
        camp = room.enterRoom(f.world, "camp", 100, 610, true, unexpected);
        camp.encounter().restorePools(camp.encounter().maxHealth() - 10, ammo);
        camp.dodge().restoreStamina(10, levels.current().staminaBonus);
        camp.restAtCamp();
        require(camp.encounter().health() == camp.encounter().maxHealth() && camp.encounter().ammunition() == ammo,
            "Nghỉ ở Trại hồi HP, giữ đạn");
        require(camp.dodge().stamina() == camp.dodge().maxStamina()
            && camp.combat().skills().ember() == camp.combat().skills().maximum()
            && camp.combat().skills().cooldown(1) == 4, "Nghỉ hồi thể lực và Ember, giữ hồi kỹ năng");
        levels.restore(levels.experience(), levels.rewardedSources());
        require(!levels.awardOnce(enemies[0].spawnId, 12) && levels.experience() == 12, "Sổ thưởng sau khi phục hồi");
    }

    private static void combo(Fixture f) {
        f.step(true, false);
        require(f.combat.swinging() && f.input.combo() == 1, "bắt đầu đòn thứ nhất");
        f.step(true, false);
        require(f.input.combo() == 1, "không ghi đệm ở startup");
        for (int next = 2; next <= 3; next++) {
            for (int i = 0; i < 140 && f.combat.primaryCooldownRemaining() > 0.1f; i++) f.step(false, false);
            f.step(true, false);
            for (int i = 0; i < 40 && f.input.combo() < next; i++) f.step(false, false);
            require(f.input.combo() == next && f.combat.swinging(), "nối đòn thứ " + next);
        }
        for (int i = 0; i < 100; i++) f.step(false, false);
        f.step(true, false);
        require(f.input.combo() == 1, "hết cửa sổ thì về đòn đầu");
    }

    private static void comboHits(JsonValue hero, String family) {
        Fixture f = new Fixture(hero, 124, 610);
        if (!family.equals("native")) {
            JsonValue shared = MANIFEST.require("campaign").require("sharedProfiles").require("shared." + family);
            R5GameplayData.configureSharedWeapon(f.combat, shared, hero.require("stats"));
        }
        DungeonEncounter.Rat target = new DungeonEncounter.Rat("enemy.rat", 124, 610, 500, 0, 0,
            new gearsmith.game.combat.EnemyAttack[0], 0);
        f.combat.activateEnemies(new DungeonEncounter.Rat[] {target});
        for (int expected = 1; expected <= 3; expected++) {
            for (int tick = 0; tick < 180 && f.combat.primaryCooldownRemaining() > 0.1f; tick++) f.step(false, false);
            int hp = target.hp;
            f.step(true, false);
            int commits = f.combat.attackCommitted() ? 1 : 0;
            for (int tick = 0; tick < 180 && target.hp == hp; tick++) {
                f.step(false, false);
                if (f.combat.attackCommitted()) commits++;
            }
            require(f.input.combo() == expected && target.hp < hp && commits == 1,
                "Một lần chạm đúng nhịp " + expected + " " + f.school + "/" + family);
            System.out.printf("COMBO_HIT %s %s %d %d%n", f.school, family, expected, hp - target.hp);
        }
        target.x = 1200;
        for (int i = 0; i < 120; i++) f.step(false, false);
        int hp = target.hp;
        f.step(true, false);
        boolean committed = false;
        for (int i = 0; i < 175; i++) {
            f.step(false, false);
            committed |= f.combat.attackCommitted();
        }
        require(committed && target.hp == hp && f.combat.projectiles().isEmpty(), "Đánh hụt ngoài tầm không gây sát thương");
    }

    private static void dashAttackBuffer(JsonValue hero, int pressTick, boolean expectedSwing) {
        Fixture f = new Fixture(hero, 800, 610);
        for (int tick = 1; tick <= 24; tick++) {
            f.motion.step(1, 0, false, false, false, tick == 1, 1);
            f.input.step(f.motion, f.dodge, tick == pressTick, false, false, false, false);
            if (f.dodge.active()) require(!f.combat.swinging(), "Đòn thường không cắt dash");
        }
        require(!f.dodge.active(), "Dash kết thúc đúng tick 24");
        require(f.combat.swinging() == expectedSwing, "Đệm đánh cuối dash tick " + pressTick + " " + f.school);
        if (expectedSwing) require(f.input.combo() == 1, "Đòn sau dash bắt đầu chuỗi mới");
    }

    private static void airborneMagic(JsonValue hero) {
        for (int direction : new int[] {-1, 1}) {
            Fixture f = new Fixture(hero, 800, 610);
            JsonValue profile = MANIFEST.require("campaign").require("sharedProfiles").require("shared.magic");
            R5GameplayData.configureSharedWeapon(f.combat, profile, hero.require("stats"));
            f.motion.step(direction, 0, true, true, false, false, 1);
            require(!f.motion.grounded(), "Nhảy trước đòn phép");
            int release = -1;
            for (int tick = 0; tick < 90 && release < 0; tick++) {
                f.motion.step(0, 0, false, true, false, false, 1);
                f.input.step(f.motion, f.dodge, tick == 0, false, false, false, false);
                if (f.combat.projectileFired()) release = tick;
            }
            require(release >= 0 && f.input.airborne() && !f.motion.grounded(), "Phát đạn Magic trên không");
            DungeonEncounter.Projectile projectile = f.combat.projectiles().get(0);
            require(projectile.dx == direction && projectile.y < 610, "Đạn phép theo hướng nhả và ở trên sàn");
            System.out.printf(java.util.Locale.ROOT, "AIR_MAGIC %s facing=%d release=%d y=%.3f%n",
                hero.getString("id"), direction, release, projectile.y);
        }
    }

    private static void skill(JsonValue hero, int slot) {
        ClassSkill skill = new ClassSkill(hero.require("abilities").get(slot));
        boolean riposte = skill.action == ClassSkill.Action.RIPOSTE;
        Fixture f = new Fixture(hero, riposte ? 137 : 800, 610);
        ClassActions abilities = f.input.skills();
        abilities.request(slot, skill.unlockLevel - 1, f.school);
        require(abilities.casting() == null, "khóa cấp " + skill.id);
        if (riposte) {
            abilities.request(slot, skill.unlockLevel, f.school);
            require(abilities.casting() == null, "riposte cần parry");
            for (int tick = 0; tick < 90 && !f.combat.parryHit(); tick++) {
                DungeonEncounter.Rat rat = f.combat.rats()[0];
                f.step(false, rat.windup > 0 && rat.windup <= 2 * STEP);
            }
            require(f.combat.parryHit(), "parry trước phản kích");
        }
        int ammo = f.combat.ammunition();
        float stamina = f.dodge.stamina(), ember = abilities.ember();
        abilities.request(slot, skill.unlockLevel, f.school);
        require(abilities.casting() == skillFrom(abilities, slot), "bắt đầu kỹ năng " + skill.id);
        for (int i = 0; i < 45 && abilities.committed() == null; i++) f.step(false, false);
        require(abilities.committed() != null && abilities.cooldown(slot) == skill.cooldown, "release " + skill.id);
        require(Math.abs(f.dodge.stamina() - (stamina - skill.stamina)) < 0.01f, "thể lực " + skill.id);
        require(Math.abs(abilities.ember() - (ember - skill.ember)) < 0.01f, "Ember " + skill.id);
        require(f.combat.ammunition() == ammo - skill.ammunition, "đạn " + skill.id);
        if (skill.action == ClassSkill.Action.MINE) require(abilities.mines().iterator().hasNext(), "đặt thiết bị");
        if (skill.action == ClassSkill.Action.MIST) require(abilities.currentThermalResistance() > 0, "vùng làm mát");
        if (skill.action == ClassSkill.Action.SLIDE) require(f.motion.x() == 100 + skill.distance, "trượt bắn");
    }

    private static ClassSkill skillFrom(ClassActions abilities, int slot) { return abilities.definitions()[slot]; }

    private static void skillTargets(JsonValue hero, int slot) {
        ClassSkill skill = new ClassSkill(hero.require("abilities").get(slot));
        switch (skill.action) {
            case AREA:
            case BREAKER:
            case PIERCE:
            case SLIDE:
            case MINE:
                skillTargetCase(hero, slot, skill, false, false);
                skillTargetCase(hero, slot, skill, true, false);
                skillTargetCase(hero, slot, skill, false, true);
                break;
            default:
                // Riposte has a separate parry prerequisite case; Guardian and Mist are support actions.
                break;
        }
    }

    private static void skillTargetCase(JsonValue hero, int slot, ClassSkill skill, boolean outOfRange, boolean wall) {
        PlatformWorld world = wall ? new PlatformWorld(1440, 720, new PlatformWorld.Surface[] {
            new PlatformWorld.Surface(0, 610, 1440, 110, false),
            new PlatformWorld.Surface(120, 560, 1, 80, false),
        }, new PlatformWorld.Ladder[0]) : Fixture.DEFAULT_WORLD;
        Fixture f = new Fixture(hero, 800, 610, world);
        float nearX = outOfRange ? 690 : wall ? 132 : skill.action == ClassSkill.Action.SLIDE ? 174 : 125;
        DungeonEncounter.Rat first = standingGuard(nearX);
        DungeonEncounter.Rat second = standingGuard(nearX + 9);
        f.combat.activateEnemies(new DungeonEncounter.Rat[] {first, second});
        f.input.skills().request(slot, skill.unlockLevel, f.school);
        int release = -1;
        for (int tick = 0; tick < 150; tick++) {
            f.step(false, false);
            if (f.input.skills().committed() != null) release = tick;
        }
        require(release >= 0, "Thi triển kỹ năng hợp lệ " + skill.id);
        if (wall || outOfRange) require(first.hp == 74 && second.hp == 74, "Hụt kỹ năng " + skill.id);
        else {
            require(first.hp < 74, "Kỹ năng phải trúng mục tiêu gần " + skill.id);
            boolean multi = skill.action == ClassSkill.Action.AREA || skill.action == ClassSkill.Action.MINE;
            require((second.hp < 74) == multi, "Giới hạn mục tiêu " + skill.id);
        }
        System.out.printf("SKILL_SCOPE %s %s release=%d hp=74->%d,74->%d%n",
            skill.id, wall ? "wall" : outOfRange ? "miss" : "range", release, first.hp, second.hp);
    }

    private static DungeonEncounter.Rat standingGuard(float x) {
        return new DungeonEncounter.Rat("enemy.clockwork_guard", x, 610, 74, 0, 0,
            new gearsmith.game.combat.EnemyAttack[0], 0);
    }

    private static void terrain() {
        Fixture f = new Fixture(HEROES.get(0), 535, 410);
        DungeonEncounter.Rat rat = f.combat.rats()[0];
        float start = rat.x;
        boolean moved = false;
        for (int i = 0; i < 900; i++) {
            f.step(false, false);
            moved |= rat.x != start;
            require(rat.y == 410 && rat.x > 480 && rat.x < 580, "địch giữ bục lúc tuần tra");
        }
        require(moved, "tuần tra khi người chơi ở tầng khác");
        require(!f.world.openPoint(200, 640), "đường ngắm bị chặn bởi khối đặc");
        PlatformWorld obstruction = new PlatformWorld(300, 300, new PlatformWorld.Surface[] {
            new PlatformWorld.Surface(132, 20, 1, 200, false)
        }, new PlatformWorld.Ladder[0]);
        require(!obstruction.clearLine(120, 40, 146, 40), "tia ngang không xuyên tường mỏng");
        require(!obstruction.clearLine(120, 18, 146, 45), "tia chéo không xuyên tường mỏng");
        require(obstruction.clearLine(120, 20, 146, 20), "tia lướt trên biên tường");
        require(Math.abs(obstruction.projectileFraction(120, 40, 146, 40) - 12f / 26) < 0.0001,
            "Đạn tốc độ cao chạm mặt gần nhất của tường");
        require(f.world.projectileFraction(510, 390, 510, 430) == 0.5f
            && f.world.projectileFraction(510, 430, 510, 390) == 1, "Bục một chiều chặn từ mặt trên");
    }

    private static void require(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }

    private static void projectileBeforeWall() {
        PlatformWorld world = new PlatformWorld(1440, 720, new PlatformWorld.Surface[] {
            new PlatformWorld.Surface(0, 610, 1440, 110, false),
            new PlatformWorld.Surface(151, 560, 1, 80, false),
        }, new PlatformWorld.Ladder[0]);
        for (boolean nearTarget : new boolean[] {true, false}) {
            Fixture f = new Fixture(HEROES.get(2), 169, 610, world);
            f.combat.useProjectileWeapon(new DungeonEncounter.ProjectileWeapon(1, 1, 6, 12000, 0, 180, 0.5f));
            DungeonEncounter.Rat near = standingGuard(130);
            DungeonEncounter.Rat far = standingGuard(169);
            if (!nearTarget) near.hp = 0;
            f.combat.activateEnemies(new DungeonEncounter.Rat[] {far, near});
            int ammo = f.combat.ammunition();
            f.step(true, false);
            for (int tick = 0; tick < 80 && !f.combat.projectileFired(); tick++) f.step(false, false);
            require(f.combat.projectileFired() && f.combat.ammunition() == ammo - 1, "Bắn và tiêu một viên đúng tick");
            require(!nearTarget || near.hp < 74, "Đạn phải trúng địch trước khi tới tường trong cùng tick");
            require(far.hp == 74 && f.combat.projectiles().isEmpty(), "Đạn dừng ở địch hoặc tường, không xuyên tới địch phía sau");
        }
    }

    private static void rogueVolley() {
        JsonValue rogue = HEROES.get(2);
        Fixture f = new Fixture(rogue, 290, 610);
        int ammo = f.combat.ammunition();
        int cost = rogue.require("primaryAttack").getInt("ammoCost");
        f.step(true, false);
        for (int tick = 0; tick < 80 && !f.combat.projectileFired(); tick++) f.step(false, false);
        require(f.combat.projectiles().size() == 2 && f.combat.ammunition() == ammo - cost,
            "Một lần bóp cò của Rogue Native phát hai viên và trừ đúng chi phí lượt bắn");
        DungeonEncounter.Projectile first = f.combat.projectiles().get(0);
        DungeonEncounter.Projectile second = f.combat.projectiles().get(1);
        require(first.id != second.id && first.dx == second.dx, "Mỗi viên có ID riêng và đi đúng hướng nhả");
        System.out.printf("VOLLEY %d/%d ammo=%d->%d%n", first.id, second.id, ammo, f.combat.ammunition());
    }

    private static void airSocketTargets() {
        airSocketCase("touching the tip", 0, 20, 34, 0, false, true, true);
        airSocketCase("in front of a tall enemy", 40, 80, 122, 0, false, true, true);
        airSocketCase("above a short enemy", 28, 55, 34, 0, false, true, false);
        airSocketCase("below a higher platform", 28, -12, 34, 0, false, true, false);
        airSocketCase("enemy between actor and tip", -25, 20, 34, 0, false, true, false);
        airSocketCase("moving enemy after player turns", 65, 15, 34, 0, true, true, true);
        airSocketCase("wall before the tip", 40, 15, 34, 136, false, false, false);
        airSocketCase("wall after the tip", 70, 15, 34, 190, false, true, false);
    }

    private static void groundSocketTargets() {
        groundSocketCase("short right", 1, 184, 610, 0, 520, true, true);
        groundSocketCase("short left", -1, 16, 610, 0, 520, true, true);
        groundSocketCase("under the muzzle", 1, 122, 610, 0, 520, true, true);
        groundSocketCase("between the muzzle and the player", 1, 112, 610, 0, 520, true, true);
        groundSocketCase("behind the player", 1, 68, 610, 0, 520, false, false);
        groundSocketCase("far away", 1, 800, 610, 0, 520, false, false);
        groundSocketCase("other floor", 1, 184, 645, 0, 520, false, false);
        groundSocketCase("wall after muzzle", 1, 184, 610, 159, 520, false, false);
        groundSocketCase("top of target visible above cover", 1, 165, 610, 156, 585, true, true);
    }

    private static void groundSocketCase(String name, int direction, float targetX, float targetY, float wallX, float wallTop,
                                         boolean aimsDown, boolean hitsTarget) {
        PlatformWorld world = new PlatformWorld(1440, 720, new PlatformWorld.Surface[] {
            new PlatformWorld.Surface(0, 610, 1440, 110, false),
            new PlatformWorld.Surface(wallX, wallTop, 1, 610 - wallTop, false)
        }, new PlatformWorld.Ladder[0]);
        JsonValue hero = HEROES.get(0);
        Fixture f = new Fixture(hero, targetX, targetY, world);
        R5GameplayData.configureSharedWeapon(f.combat, MANIFEST.require("campaign").require("sharedProfiles").require("shared.magic"),
            hero.require("stats"));
        DungeonEncounter.Rat target = standingGuard(targetX);
        target.y = targetY;
        target.setBodyHeight(28);
        f.combat.activateEnemies(new DungeonEncounter.Rat[] {target});
        f.combat.useProjectileOrigin((x, y, facing, point) -> {
            point[0] = x + facing * 24;
            point[1] = y - 75;
            return true;
        });
        f.motion.step(direction, 0, false, false, false, false, 1);
        boolean released = false;
        for (int tick = 0; tick < 90; tick++) {
            f.step(tick == 0, false);
            if (!f.combat.projectileFired()) continue;
            DungeonEncounter.Projectile shot = f.combat.lastRelease();
            float expectedX = aimsDown ? targetX - shot.originX : direction;
            require(shot.socketShot && Math.signum(shot.dx) == Math.signum(expectedX) && (shot.dy > 0) == aimsDown
                && Math.abs(shot.dx * shot.dx + shot.dy * shot.dy - 1) < 0.0001f, "Ground projectile direction: " + name);
            released = true;
        }
        require(released && (target.hp < target.maxHealth) == hitsTarget, "Ground projectile impact: " + name);
        System.out.printf("GROUND_SOCKET %s aimedDown=%s hp=%d->%d%n", name, aimsDown, target.maxHealth, target.hp);
    }

    private static void airSocketCase(String name, float gap, float belowTip, float body, float wallX,
                                      boolean moving, boolean expectedRelease, boolean expectedHit) {
        PlatformWorld world = wallX == 0 ? Fixture.DEFAULT_WORLD : new PlatformWorld(1440, 720,
            new PlatformWorld.Surface[] {new PlatformWorld.Surface(0, 610, 1440, 110, false),
                new PlatformWorld.Surface(wallX, 400, 2, 210, false)}, new PlatformWorld.Ladder[0]);
        JsonValue hero = HEROES.get(0);
        Fixture f = new Fixture(hero, 800, 610, world);
        R5GameplayData.configureSharedWeapon(f.combat, MANIFEST.require("campaign").require("sharedProfiles").require("shared.magic"),
            hero.require("stats"));
        DungeonEncounter.Rat target = standingGuard(800);
        target.setBodyHeight(body);
        f.combat.activateEnemies(new DungeonEncounter.Rat[] {target});
        float[] origin = new float[2];
        boolean[] release = {false};
        int[] hits = {0};
        f.combat.useProjectileOrigin((x, y, facing, point) -> {
            origin[0] = point[0] = x + facing * 56;
            origin[1] = point[1] = y - 69;
            target.x = point[0] + facing * gap;
            target.y = point[1] + belowTip;
            return true;
        });
        f.combat.observeProjectiles(new DungeonEncounter.ProjectileListener() {
            @Override public void released(DungeonEncounter.Projectile shot) {
                require(shot.socketShot && shot.originX == origin[0] && shot.originY == origin[1] && shot.dx == 1,
                    "True socket origin and locked facing " + name);
                if (moving) require(f.motion.facing() == -1, "Input turned left during the right-facing cast");
                release[0] = true;
            }

            @Override public void hit(DungeonEncounter.Projectile shot, DungeonEncounter.Rat enemy, int before, int after) {
                require(enemy == target && after < before, "One impact on the correct enemy " + name);
                hits[0]++;
            }
        });
        f.motion.step(0, 0, true, true, false, false, 1);
        boolean committed = false;
        for (int tick = 0; tick < 130; tick++) {
            if (moving && release[0]) target.x -= 1.5f;
            f.motion.step(moving && tick >= 5 ? -1 : 0, 0, false, true, false, false, 1);
            f.input.step(f.motion, f.dodge, tick == 0, false, false, false, false);
            committed |= f.combat.attackCommitted();
        }
        require(committed && release[0] == expectedRelease && hits[0] == (expectedHit ? 1 : 0), "Socket shot: " + name);
        System.out.printf("AIR_SOCKET %s release=%s hits=%d hp=%d%n", name, release[0], hits[0], target.hp);
    }

    private static final class Fixture {
        private static final PlatformWorld DEFAULT_WORLD = new PlatformWorld(1440, 720,
            new PlatformWorld.Surface[] {new PlatformWorld.Surface(0, 610, 1440, 110, false),
                new PlatformWorld.Surface(480, 410, 100, 28, true)}, new PlatformWorld.Ladder[0]);
        final PlatformWorld world;
        final PlatformMotion motion;
        final DungeonEncounter combat;
        final PlatformCombat input;
        final DodgeAction dodge;
        final String school;

        Fixture(JsonValue hero, float x, float y) {
            this(hero, x, y, DEFAULT_WORLD);
        }

        Fixture(JsonValue hero, float x, float y, PlatformWorld world) {
            this.world = world;
            JsonValue stats = hero.require("stats");
            school = hero.require("weapon").getString("weaponSchool");
            combat = R5GameplayData.readCombat(BASE, new float[][] {{x, y}}, hero, school);
            dodge = new DodgeAction(stats.getFloat("maxStamina"), 20, 0.45f, 20, 0.2f, 0.6f, 0.04f, 0.16f);
            motion = new PlatformMotion(world, dodge, 100, 610);
            ClassSkill[] definitions = {new ClassSkill(hero.require("abilities").get(0)), new ClassSkill(hero.require("abilities").get(1))};
            input = new PlatformCombat(world, motion, combat, dodge, definitions, stats.getFloat("maxEmber"));
        }

        void step(boolean attack, boolean guard) {
            motion.step(0, 0, false, false, false, false, 1);
            input.step(motion, dodge, attack, false, false, guard, false);
        }
    }
}
