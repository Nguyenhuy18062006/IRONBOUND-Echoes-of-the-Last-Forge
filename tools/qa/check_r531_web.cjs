const fs = require("fs");
const assert = require("node:assert/strict");
const {execFileSync} = require("node:child_process");
const output = process.argv[2];
const page = process.argv[3];
const debugPort = process.argv[4] ?? "19491";
const dashReview = process.argv[5] === "dash-b";
const idleReview = process.argv[5] === "r532";
const gateReview = process.argv[5] === "gates";
const chapterRoute = ["forest", "mine", "city"].includes(process.argv[5]) ? process.argv[5] : null;
const endingReview = process.argv[5] === "ending";
const companionsReview = process.argv[5] === "companions";
const productionReview = process.argv[5] === "production";
const saveReview = process.argv[5] === "save" || chapterRoute !== null || endingReview || companionsReview;
const forgeReview = process.argv[5] === "forge";
const browserWidth = Number(process.argv[6] ?? 960);
const saveFixture = process.argv[7];
const airWeapon = {"air-magic": "magic", "air-bow": "bow"}[process.argv[5]];
const delay = run => new Promise(resolve => setTimeout(resolve, run));

(async () => {
    fs.mkdirSync(output, {recursive: true});
    const tabs = await (await fetch(`http://127.0.0.1:${debugPort}/json`)).json();
    const tab = tabs.find(tab => tab.type === "page");
    const socket = new WebSocket(tab.webSocketDebuggerUrl);
    await new Promise((resolve, reject) => {
        socket.onopen = resolve;
        socket.onerror = reject;
    });
    let next = 0;
    const pending = new Map();
    const requests = new Map();
    const errors = [];
    const received = [];
    const chapterLoads = [];
    socket.onmessage = event => {
        const message = JSON.parse(event.data);
        if (message.method === "Runtime.exceptionThrown") errors.push(message.params.exceptionDetails.exception?.description ?? message.params.exceptionDetails.text);
        if (message.method === "Runtime.consoleAPICalled") {
            const line = message.params.args.map(arg => arg.value ?? "").join(" ");
            if (line.includes("ChapterLoad")) chapterLoads.push(line);
        }
        if (message.method === "Network.requestWillBeSent") {
            requests.set(message.params.requestId, message.params.request.url);
        }
        if (message.method === "Network.loadingFailed" && !message.params.canceled) {
            errors.push(`${message.params.errorText} ${requests.get(message.params.requestId) ?? "(URL không rõ)"}`);
        }
        if (message.method === "Network.responseReceived" && message.params.response.status >= 400) {
            errors.push(message.params.response.status + " " + message.params.response.url);
        }
        if (message.method === "Network.responseReceived") received.push(message.params.response.url);
        if (message.method === "Log.entryAdded" && /shader|GL_INVALID|WebGL.*error/i.test(message.params.entry.text) && message.params.entry.level === "error") { errors.push(message.params.entry.text); }
        const reply = pending.get(message.id);
        if (reply) {
            pending.delete(message.id);
            if (message.error) reply.reject(new Error(message.error.message));
            else reply.resolve(message.result);
        }
    };
    const call = (method, params = {}) => new Promise((resolve, reject) => {
        const id = ++next;
        pending.set(id, {resolve, reject});
        socket.send(JSON.stringify({id, method, params}));
        setTimeout(() => {
            if (pending.delete(id)) reject(new Error("Hết thời gian CDP " + method));
        }, 10000).unref();
    });
    await call("Page.enable");
    await call("Runtime.enable");
    await call("Network.enable");
    await call("Log.enable");
    if (productionReview) {
        await call("Page.addScriptToEvaluateOnNewDocument", {source: `(() => {
            window.ironboundPlayedTracks = [];
            const play = HTMLMediaElement.prototype.play;
            HTMLMediaElement.prototype.play = function (...args) {
                const result = play.apply(this, args);
                Promise.resolve(result).then(() => window.ironboundPlayedTracks.push(this.currentSrc || this.src), () => {});
                return result;
            };
        })()`});
    }
    if (browserWidth !== 960 || dashReview || idleReview || gateReview || saveReview || airWeapon || forgeReview) {
        await call("Emulation.setDeviceMetricsOverride", {
            width: browserWidth, height: Math.round(browserWidth * 9 / 16) + 150,
            deviceScaleFactor: 1, mobile: false
        });
    }
    await call("Page.navigate", {url: page});
    for (let i = 0; i < 160; ++i) {
        const result = await call("Runtime.evaluate", {expression: "Boolean(document.querySelector('#ironbound-game canvas'))", returnByValue: true});
        if (result.result.value) break;
        await delay(250);
        if (i === 159) throw new Error("Canvas WebGL chưa xuất hiện. " + errors.join(", "));
    }
    const titleVisible = await call("Runtime.evaluate", {
        expression: `(() => {
            const title = document.querySelector('main h1');
            const box = title.getBoundingClientRect();
            return document.elementFromPoint(box.left + 1, box.top + box.height / 2) === title;
        })()`, returnByValue: true
    });
    assert.equal(titleVisible.result.value, true, "Tiêu đề Web phải nằm phía trên iframe ẩn của GWT");
    for (let i = 0; i < 50; ++i) {
        const data = await call("Page.captureScreenshot", {format: "png"});
        const screenshot = output + "/menu.png";
        fs.writeFileSync(screenshot, Buffer.from(data.data, "base64"));
        const visible = Number(execFileSync(process.env.PYTHON || "python", ["-c", `
import sys
from PIL import Image
with Image.open(sys.argv[1]) as screenshot:
    image = screenshot.convert('RGB')
    print(sum(sum(image.getpixel((x, y))) for y in range(150, min(500, image.height), 20)
              for x in range(120, min(880, image.width), 20)))
`, screenshot], {encoding: "utf8"}));
        if (visible > 8000) break;
        if (errors.length || i === 49) throw new Error("Menu WebGL ch?a render: " + errors.join(" | "));
        await delay(450);
    }
    const shot = async name => {
        const value = await call("Page.captureScreenshot", {format: "png"});
        fs.writeFileSync(output + "/" + name + ".png", Buffer.from(value.data, "base64"));
    };
    const event = (type, key, code, number) =>
        call("Input.dispatchKeyEvent", {type, key, code, windowsVirtualKeyCode: number, nativeVirtualKeyCode: number});
    const key = async (key, code, number, duration = 110) => {
        await event("rawKeyDown", key, code, number);
        await delay(duration);
        await event("keyUp", key, code, number);
    };
    const replacePreviewSave = async fixture => {
        const saved = await call("Runtime.evaluate", {
            expression: `(() => {
                const key = Object.keys(localStorage).find(key => localStorage.getItem(key).includes('ironbound-platformer'));
                if (!key) return false;
                localStorage.setItem(key, ${JSON.stringify(JSON.stringify(fixture))});
                return true;
            })()`, returnByValue: true
        });
        assert.equal(saved.result.value, true, "Bố trí save trong hồ sơ Chrome riêng của QA");
    };
    const toggleDash = async () => {
        await event("rawKeyDown", "Alt", "AltLeft", 18);
        await key("F8", "F8", 119, 45);
        await event("keyUp", "Alt", "AltLeft", 18);
    };
    const label = async name => {
        const bounds = await call("Runtime.evaluate", {
            expression: "document.querySelector('#ironbound-game canvas').getBoundingClientRect().toJSON()",
            returnByValue: true
        });
        const {x, y, width, height} = bounds.result.value;
        const scale = Math.min(width / 960, height / 540);
        const left = x + (width - scale * 960) / 2;
        const top = y + (height - scale * 540) / 2;
        await shot(name);
        return execFileSync(process.env.PYTHON || "python", ["-c", `
from PIL import Image
import sys
with Image.open(sys.argv[1]) as screen:
    box = tuple(round(float(n)) for n in sys.argv[2:])
    crop = screen.convert('RGB').crop(box)
    colors = (crop.getpixel((x, y)) for y in range(crop.height) for x in range(crop.width))
    print(''.join('1' if r > 185 and g > 150 and 65 < b < r - 20 else '0' for r, g, b in colors))
`, output + "/" + name + ".png", left + 809 * scale, top + 18 * scale,
            left + 931 * scale, top + 31 * scale], {encoding: "utf8"}).trim();
    };
    const distance = (a, b) => Array.from(a).filter((value, i) => value !== b[i]).length;
    await shot("menu");
    if (airWeapon && page.endsWith("dev.html")) {
        await key("F8", "F8", 119);
        await delay(800);
        await key("ArrowDown", "ArrowDown", 40);
        if (airWeapon === "magic") await key("Enter", "Enter", 13);
        await key("Enter", "Enter", 13);
        await key("F8", "F8", 119);
        await delay(450);
        await key("d", "KeyD", 68, 185);
        await shot(airWeapon + "-ground");
        const point = await call("Runtime.evaluate", {
            expression: "(() => { const r = document.querySelector('#ironbound-game canvas').getBoundingClientRect(); return {x:r.x+100,y:r.y+r.height/2}; })()",
            returnByValue: true
        });
        const mouse = (type, buttons) => call("Input.dispatchMouseEvent", {
            type, buttons, button: "left", clickCount: 1, ...point.result.value
        });
        await event("rawKeyDown", " ", "Space", 32);
        await delay(40);
        await mouse("mousePressed", 1);
        await delay(40);
        await mouse("mouseReleased", 0);
        await delay(224);
        await shot(airWeapon + "-air");
        await event("keyUp", " ", "Space", 32);
        assert.ok(received.some(url => url.includes("/data/combat/enemy-bodies-")), "Có dữ liệu thân địch trong Web");
        assert.notDeepEqual(fs.readFileSync(output + "/" + airWeapon + "-air.png"), fs.readFileSync(output + "/" + airWeapon + "-ground.png"));
        console.log("PASS WebGL chọn " + airWeapon + ", nhảy và nhả chuột");
    } else if (forgeReview && page.endsWith("dev.html")) {
        const readSave = async () => {
            const result = await call("Runtime.evaluate", {
                expression: "Object.values(localStorage).find(value => value.includes('ironbound-platformer')) || ''",
                returnByValue: true
            });
            return result.result.value;
        };
        const bounds = await call("Runtime.evaluate", {
            expression: "(() => { const c = document.querySelector('#ironbound-game canvas'); return {box:c.getBoundingClientRect().toJSON(),width:c.width,height:c.height}; })()",
            returnByValue: true
        });
        const {box, width, height} = bounds.result.value;
        const mouseAt = (type, x, y, extra) => call("Input.dispatchMouseEvent", {
            type, x: box.x + x * box.width / 960, y: box.y + (540 - y) * box.height / 540, ...extra
        });
        const clickAt = async (x, y) => {
            await mouseAt("mouseMoved", x, y, {});
            await mouseAt("mousePressed", x, y, {button:"left", buttons:1, clickCount:1});
            await delay(105);
            await mouseAt("mouseReleased", x, y, {button:"left", buttons:0, clickCount:1});
            await delay(220);
        };
        await key("Enter", "Enter", 13);
        await delay(500);
        await key("Enter", "Enter", 13);
        for (let count = 0; count < 20 && !(await label("forge-camp")).includes("1"); count++) await delay(400);
        await key("d", "KeyD", 68, 400);
        await delay(230);
        await key("f", "KeyF", 70);
        await delay(430);
        const saved = await readSave();
        assert.ok(saved && JSON.parse(saved).economy.visitedForge, "F phải mở lò rèn và ghi cờ ghé lò");
        if (saveFixture) {
            const fixture = JSON.parse(fs.readFileSync(saveFixture, "utf8"));
            assert.equal(fixture.version, 5);
            fixture.economy.gear.conditions.ember_hammer[0] = 60;
            fixture.economy.gear.seed = 0;
            await replacePreviewSave(fixture);
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(2000);
            await key("d", "KeyD", 68, 400);
            await delay(230);
            await key("f", "KeyF", 70);
            await delay(350);
            const execute = async name => {
                const before = await readSave();
                await shot(`${name}-before`);
                await clickAt(780, 82);
                await delay(500);
                assert.equal(await readSave(), before, "Xem và mở xác nhận không ghi bản lưu");
                await clickAt(560, 166);
                await shot(`${name}-after`);
                return JSON.parse(await readSave());
            };
            await clickAt(296, 464);
            const refined = await execute("refine");
            assert.deepEqual(refined.economy.gear.conditions.ember_hammer.slice(0, 3), [60, 1, 1]);
            assert.equal(refined.economy.gold, fixture.economy.gold - 15);
            await clickAt(480, 464);
            const repaired = await execute("repair");
            assert.deepEqual(repaired.economy.gear.conditions.ember_hammer.slice(0, 3), [120, 1, 1]);
            assert.ok(repaired.economy.gold < refined.economy.gold);
            await clickAt(664, 464);
            await shot("ward-installed");
            await clickAt(848, 464);
            const extracted = await execute("rune-remove");
            assert.equal(extracted.economy.gear.sockets.ember_hammer, undefined);
            assert.equal(extracted.economy.items.fire_rune, 1);
            console.log(`PASS WebGL Forge cường hóa, sửa, ấn đã gắn và tháo Rune ở viewport ${browserWidth}px`);
        } else {
            await shot("craft");
            await mouseAt("mouseMoved", 182, 323, {});
            await delay(160);
            await mouseAt("mouseWheel", 182, 323, {deltaY:290, deltaX:0});
            await delay(390);
            await shot("craft-scroll");
            assert.ok(!fs.readFileSync(output + "/craft.png").equals(fs.readFileSync(output + "/craft-scroll.png")),
                "Cuộn phải thay đổi mục đã chọn trong danh sách công thức");
            for (const [i, name] of ["refine", "repair", "ward", "rune"].entries()) {
                await clickAt(296 + i * 184, 464);
                await shot(name);
            }
            await clickAt(296, 464);
            await key("Enter", "Enter", 13);
            assert.equal(await readSave(), saved, "Xem và thử xác nhận công thức thiếu nguyên liệu không sửa bản lưu");
            await clickAt(95, 32);
            await key("Tab", "Tab", 9);
            await shot("bag-after-forge");
            assert.notDeepEqual(fs.readFileSync(output + "/rune.png"), fs.readFileSync(output + "/bag-after-forge.png"));
            console.log(`PASS WebGL Forge, chuột và cuộn, browser ${browserWidth}px, canvas ${width}×${height}`);
        }
    } else if (productionReview) {
        const readProductionSave = async () => {
            const value = await call("Runtime.evaluate", {
                expression: "Object.values(localStorage).find(value => value.includes('ironbound-platformer')) || 'null'",
                returnByValue: true
            });
            return JSON.parse(value.result.value);
        };
        assert.equal(await readProductionSave(), null);
        let started;
        if (saveFixture) {
            const source = fs.readFileSync(saveFixture, "utf8");
            const legacy = JSON.parse(source);
            const storageKey = "ironbound-r5-campaign:campaigns";
            await call("Runtime.evaluate", {expression: `localStorage.setItem(${JSON.stringify(storageKey)}, ${JSON.stringify(source)})`});
            await call("Page.reload");
            await delay(5000);
            assert.equal(await readProductionSave(), null);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(600);
            started = await readProductionSave();
            assert.equal(started.scene, legacy.checkpoint);
            assert.equal(started.hero, legacy.hero);
            assert.equal(started.experience, legacy.experience);
            assert.equal(started.economy.gold, legacy.gold);
            assert.deepEqual(started.economy.items, legacy.items);
            assert.equal(Object.keys(started.enemies).length, legacy.defeated.length);
            const retained = await call("Runtime.evaluate", {
                expression: `localStorage.getItem(${JSON.stringify(storageKey)})`, returnByValue: true
            });
            assert.equal(retained.result.value, source);
            await shot("production-migrated");
        } else {
            await key("Enter", "Enter", 13);
            await shot("production-intro");
            await key(" ", "Space", 32);
            await key("ArrowRight", "ArrowRight", 39);
            await key("Enter", "Enter", 13);
            await shot("production-awakening");
            await key(" ", "Space", 32);
            await delay(700);
            started = await readProductionSave();
            assert.equal(started.scene, "camp");
            assert.equal(started.hero, "hero.runebound");
            assert.ok(started.story.includes("flag/intro_seen") && started.story.includes("flag/awakening_seen"));
            await shot("production-camp");
        }
        await call("Page.reload");
        await delay(5000);
        await key("ArrowDown", "ArrowDown", 40);
        await key("Enter", "Enter", 13);
        await delay(500);
        await key("Tab", "Tab", 9);
        await shot("production-continued-inventory");
        assert.deepEqual(await readProductionSave(), started);
        const catalog = JSON.parse(fs.readFileSync("frontend/assets/data/campaign.json", "utf8"));
        const chapter = catalog.campaign.missions[started.scene].chapter;
        const sceneAudio = catalog.audio.scenes[["camp", "chapter_I", "chapter_II", "chapter_III", "chapter_IV", "chapter_V"][chapter]];
        const expected = [sceneAudio.music, sceneAudio.ambience];
        let played = [];
        for (let i = 0; i < 30; ++i) {
            const result = await call("Runtime.evaluate", {expression: "window.ironboundPlayedTracks", returnByValue: true});
            played = result.result.value || [];
            if (expected.every(track => played.some(url => url.includes("/" + track + "-")))) break;
            await delay(150);
        }
        assert.ok(expected.every(track => played.some(url => url.includes("/" + track + "-"))),
            "Continue phải phát nhạc và âm nền của cảnh " + started.scene + " · " + played.join(", "));
        console.log("PASS Web Audio " + expected.join(" · "));
        console.log(saveFixture ? "PASS WebGL index.html: chuyển lưu R5, giữ slot nguồn và Continue"
            : "PASS WebGL index.html: intro, chọn lớp, thức tỉnh, lưu Trại platformer và Continue");
    } else if (saveReview && page.endsWith("dev.html")) {
        const readSave = async () => {
            const value = await call("Runtime.evaluate", {
                expression: "Object.values(localStorage).find(value => value.includes('ironbound-platformer')) || ''",
                returnByValue: true
            });
            return JSON.parse(value.result.value);
        };
        const saveToMenu = async () => {
            await key("Escape", "Escape", 27);
            await key("ArrowDown", "ArrowDown", 40);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(200);
            return readSave();
        };
        await key("Enter", "Enter", 13);
        await delay(500);
        await key("Enter", "Enter", 13);
        let camp = "";
        for (let attempt = 0; attempt < 20 && !camp.includes("1") && !errors.length; attempt++) {
            await delay(300);
            camp = await label("save-camp");
        }
        assert.ok(camp.includes("1"), "Nhãn Trại phải hiển thị. " + errors.join(" | "));
        if (saveFixture) {
            const initialized = await saveToMenu();
            assert.equal(initialized.scene, "camp");
            if (chapterRoute) await reviewChapterEntrance(chapterRoute);
            else if (endingReview) await reviewEnding();
            else if (companionsReview) await reviewCompanions();
            else await reviewChapterFixture();
        } else await reviewPlatformerSave();

        async function reviewPlatformerSave() {
            await key("Tab", "Tab", 9);
            await shot("platformer-bag");
            // Mở túi tại Trại, thay đổi ô trang bị qua Enter và đối chiếu save tự động.
            await key("ArrowRight", "ArrowRight", 39);
            await key("ArrowRight", "ArrowRight", 39);
            await key("Enter", "Enter", 13);
            const gearChange = await readSave();
            assert.equal(gearChange.scene, "camp");
            assert.equal(gearChange.version, 4);
            assert.equal(gearChange.economy.gear.equipped.weapon, undefined);
            await key("Enter", "Enter", 13);
            assert.equal((await readSave()).economy.gear.equipped.weapon, "forge_hammer");
            await key("Escape", "Escape", 27);
            await key(" ", "Space", 32, 200);
            await delay(700);
            await key("d", "KeyD", 68, 960);
            await delay(160);
            await key("f", "KeyF", 70);
            await shot("save-master-quest");
            await key("d", "KeyD", 68, 4560);
            await delay(160);
            let dungeon = camp;
            for (let step = 0; step < 9 && distance(camp, dungeon) <= 30; step++) {
                await key("d", "KeyD", 68, 185);
                await delay(160);
                await key("f", "KeyF", 70);
                await delay(540);
                dungeon = await label("save-gate");
            }
            await key("j", "KeyJ", 74);
            await delay(500);
            await shot("platformer-journal");
            await key("m", "KeyM", 77);
            await delay(500);
            await shot("platformer-map");
            assert.notDeepEqual(fs.readFileSync(output + "/platformer-journal.png"),
                fs.readFileSync(output + "/platformer-map.png"));
            await key("Escape", "Escape", 27);
            await delay(300);
            assert.ok(distance(await label("platformer-map-return"), dungeon) < distance(dungeon, camp),
                "Đóng bản đồ phải về Hầm");
            const before = await saveToMenu();
            assert.equal(before.scene, "dungeon_entry");
            assert.equal(before.spawn, "camp.exit.0");
            assert.equal(before.version, 4);
            assert.equal(before.economy.gold, 30);
            assert.equal(before.economy.items.health_potion, 3);
            assert.equal(before.quest_ember_started, true);
            assert.equal(before.tutorialProgress & 3, 3, "Save giữ hai bài di chuyển và nhảy đã thực hiện");
            // Bố trí riêng HP trong hồ sơ Chrome của ca kiểm phục hồi.
            const fixture = await call("Runtime.evaluate", {
                expression: `(() => {
                    const key = Object.keys(localStorage).find(key => localStorage.getItem(key).includes('ironbound-platformer'));
                    const save = JSON.parse(localStorage.getItem(key));
                    save.health = 82;
                    localStorage.setItem(key, JSON.stringify(save));
                    return save.health;
                })()`,
                returnByValue: true
            });
            assert.equal(fixture.result.value, 82, "Bố trí HP trong profile QA");
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(1400);
            const after = await label("save-continue-dungeon");
            assert.ok(distance(after, dungeon) < distance(after, camp), "Continue phải mở Hầm trong WebGL");
            await key("a", "KeyA", 65, 200);
            await delay(160);
            await key("f", "KeyF", 70);
            await delay(850);
            await key("a", "KeyA", 65, 2730);
            await delay(180);
            await shot("campfire-before");
            await key("f", "KeyF", 70);
            await shot("campfire-after");
            const returned = await saveToMenu();
            assert.equal(returned.scene, "camp");
            assert.equal(returned.spawn, "dungeon_entry.exit.0");
            assert.equal(returned.quest_ember_started, true);
            assert.equal(returned.tutorialProgress, before.tutorialProgress);
            assert.equal(returned.health, 110, "F bên lửa trại hồi HP từ fixture 82");
            assert.equal(returned.ammunition, before.ammunition, "Nghỉ giữ đạn");
            console.log("PASS WebGL gặp thợ trưởng, lưu Hầm, Continue và nghỉ tại lửa trại");
        }

        async function reviewChapterEntrance(route) {
            const chapter = JSON.parse(fs.readFileSync(saveFixture, "utf8"));
            const entries = {
                forest: ["II", "forest_entry", 530, "jailer_defeated_and_ember_collected", 385],
                mine: ["III", "mine_entry", 1620, "grove_sentinel_defeated_and_coordinates_collected", 385],
                city: ["IV", "city_street", 3270, "furnace_overseer_defeated_and_energy_key_collected", 1870]
            };
            const [number, expectedRoom, xp, expectedFlag, walkMs] = entries[route];
            assert.ok(chapter.experience >= xp && chapter.story.includes("flag/" + expectedFlag));
            await replacePreviewSave({...chapter, scene: "camp", spawn: "dungeon_entry.exit.0"});
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(850);
            await key("a", "KeyA", 65, walkMs);
            await key("f", "KeyF", 70);
            if (route === "mine" && ["relay_activated_and_path_clear", "relay_record_collected", "glasshouse_clear"]
                .every(flag => chapter.story.includes("flag/" + flag)) && !chapter.story.includes("flag/companion.warrior_oath")) {
                await key("ArrowDown", "ArrowDown", 40);
                await key("ArrowDown", "ArrowDown", 40);
                await key("Enter", "Enter", 13);
            }
            await shot(route + "-route-board");
            if (route === "mine") await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(600);
            await shot(route + "-entry");
            const entered = await saveToMenu();
            assert.equal(entered.scene, expectedRoom);
            assert.equal(entered.experience, chapter.experience);
            if (!chapter.story.includes("visit/" + expectedRoom)) {
                const loads = chapterLoads.filter(entry => new RegExp(`${expectedRoom} \\d+ ms`).test(entry));
                assert.equal(loads.length, 1, `Một lần tải chương khi mở ${expectedRoom}: ${chapterLoads.join(" | ")}`);
                console.log(loads[0]);
            }
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(500);
            await key("a", "KeyA", 65, 150);
            await key("f", "KeyF", 70);
            await delay(400);
            const returned = await saveToMenu();
            assert.equal(returned.scene, "camp");
            assert.equal(returned.spawn, expectedRoom + ".exit.0");
            assert.equal(returned.experience, chapter.experience);
            console.log(`PASS WebGL Chương ${number}: mở tuyến từ Trại, Continue và về Trại qua cổng`);
        }

        async function reviewCompanions() {
            const fixture = JSON.parse(fs.readFileSync(saveFixture, "utf8"));
            await replacePreviewSave({...fixture, scene: "camp", spawn: "dungeon_entry.exit.0"});
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(850);
            await key("a", "KeyA", 65, 385);
            await key("f", "KeyF", 70);
            await shot("warrior-oath");
            await key("Enter", "Enter", 13);
            const completed = await readSave();
            assert.equal(completed.experience, fixture.experience + 60);
            assert.ok(completed.story.includes("flag/companion.warrior_oath/protect_survivors"));
            assert.ok(completed.story.includes("flag/title.oathkeeper"));
            await key("Enter", "Enter", 13);
            await key("f", "KeyF", 70);
            await shot("guard-routes-after-oath");
            assert.equal((await readSave()).experience, completed.experience);
            console.log("PASS WebGL nhiệm vụ cá nhân: lựa chọn, danh hiệu, thưởng một lần, quay lại dịch vụ lính gác");
        }

        async function reviewEnding() {
            const fixture = JSON.parse(fs.readFileSync(saveFixture, "utf8"));
            assert.equal(fixture.scene, "ember_core_arena");
            assert.ok(fixture.story.includes("flag/final_guardian_defeated"));
            const endingFlags = story => story.filter(flag => flag.startsWith("flag/ending_"));

            async function openDecision(save) {
                await replacePreviewSave(save);
                await call("Page.reload");
                await delay(5000);
                await key("ArrowDown", "ArrowDown", 40);
                await key("Enter", "Enter", 13);
                await delay(650);
                await key("d", "KeyD", 68, 2430);
                await key("f", "KeyF", 70);
                await key("ArrowDown", "ArrowDown", 40);
                await key("ArrowDown", "ArrowDown", 40);
            }

            await openDecision({...fixture, story: fixture.story.filter(flag => flag !== "flag/crest_collected")});
            await key("Enter", "Enter", 13);
            await shot("rebirth-locked");
            assert.deepEqual(endingFlags((await readSave()).story), []);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(250);
            assert.equal((await readSave()).scene, "camp", "Thiếu vật chứng vẫn có thể quay về Trại");

            await openDecision(fixture);
            await key("Enter", "Enter", 13);
            await shot("rebirth-confirm");
            assert.deepEqual(endingFlags((await readSave()).story), []);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(250);
            assert.deepEqual(endingFlags((await readSave()).story), ["flag/ending_rebirth"]);
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await shot("rebirth-continued");
            await key(" ", "Space", 32);
            await key("Enter", "Enter", 13);
            const completed = await readSave();
            assert.equal(completed.scene, "camp");
            assert.deepEqual(endingFlags(completed.story), ["flag/ending_rebirth"]);
            console.log("PASS WebGL kết thúc: khóa Tái sinh khi thiếu huy hiệu, về Trại, xác nhận, Continue và credits");
        }

        async function reviewChapterFixture() {
            const chapter = JSON.parse(fs.readFileSync(saveFixture, "utf8"));
            assert.equal(chapter.version, 5);
            assert.ok(chapter.story.includes("flag/memory_1_seen"));
            chapter.scene = "holding_hall";
            chapter.spawn = "secret_vault.exit.0";
            await replacePreviewSave(chapter);
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(1800);
            await shot("chapter-one-hall");
            await key("a", "KeyA", 65, 245);
            await delay(180);
            await key("f", "KeyF", 70);
            await delay(650);
            await shot("chapter-one-vault");
            const vault = await saveToMenu();
            assert.equal(vault.scene, "secret_vault");
            assert.equal(vault.version, 5);
            assert.deepEqual(vault.story, chapter.story);
            console.log("PASS WebGL Chương I: Continue v5, F qua cửa phòng ẩn và lưu lại các cờ truyện");

            await replacePreviewSave({...chapter, scene: "camp", spawn: "dungeon_entry.exit.0"});
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(950);
            const campLabel = await label("bounty-camp");
            await key("a", "KeyA", 65, 2650);
            await key("f", "KeyF", 70);
            await shot("bounty-board");
            await key("Enter", "Enter", 13);
            await key("Enter", "Enter", 13);
            await delay(450);
            const huntLabel = await label("bounty-wave-one");
            assert.ok(huntLabel.includes("1") && distance(huntLabel, campLabel) > 30, "Chọn hợp đồng mở màn đấu WebGL");
            await key("f", "KeyF", 70);
            await delay(550);
            assert.ok(distance(await label("bounty-retreat"), campLabel) < 15, "Rút lui bằng F tại lối vào");
            const afterRetreat = await saveToMenu();
            assert.equal(afterRetreat.scene, "camp");
            assert.equal(afterRetreat.experience, chapter.experience);
            assert.equal(afterRetreat.economy.gold, chapter.economy.gold);
            assert.deepEqual(afterRetreat.enemies, chapter.enemies);
            console.log("PASS WebGL hợp đồng: bảng Trại, chọn biến thể, nạp đợt một và rút lui giữ save");

            const boss = Object.keys(chapter.enemies).find(id => id.startsWith("jailer_arena/enemy.jailer/"));
            const rune = {...chapter, scene: "jailer_arena", spawn: "holding_hall.exit.2"};
            rune.enemies = {...chapter.enemies, [boss]: [330, 145]};
            rune.economy.gear.runeCooldowns.rune_fire = 0;
            const durability = rune.economy.gear.conditions.fire_rune[0];
            await replacePreviewSave(rune);
            await call("Page.reload");
            await delay(5000);
            await key("ArrowDown", "ArrowDown", 40);
            await key("Enter", "Enter", 13);
            await delay(350);
            await key("3", "Digit3", 51, 60);
            await shot("rune-cast");
            const afterRune = await readSave();
            assert.equal(afterRune.economy.gear.conditions.fire_rune[0], durability - 1);
            assert.ok(afterRune.economy.gear.runeCooldowns.rune_fire > 0 && afterRune.enemies[boss][0] < 330);
            console.log("PASS WebGL Rune Lửa: phím 3, sát thương, độ bền và hồi chiêu đã lưu");
        }
    } else if (gateReview && page.endsWith("dev.html")) {
        await key("F8", "F8", 119);
        await delay(800);
        await key("F8", "F8", 119);
        await delay(400);
        const dungeon = await label("gate-dungeon-start");
        assert.ok(dungeon.includes("1"), "Nhãn cảnh phải hiển thị");
        await key("f", "KeyF", 70);
        await delay(1200);
        const camp = await label("gate-camp");
        assert.ok(camp.includes("1") && distance(camp, dungeon) > 30, "F tại cửa Hầm phải về Trại");
        assert.ok(received.some(url => url.includes("/environments/backgrounds/camp-")), "Đã tải nền Trại");
        await key("d", "KeyD", 68, 275);
        await delay(160);
        await key("f", "KeyF", 70);
        await delay(850);
        const entered = await label("gate-dungeon-return");
        assert.ok(distance(entered, dungeon) < distance(entered, camp), "F tại cổng Trại phải vào Hầm");
        await key("a", "KeyA", 65, 200);
        await delay(160);
        await key("f", "KeyF", 70);
        await delay(850);
        const returned = await label("gate-camp-return");
        assert.ok(distance(returned, camp) < distance(returned, dungeon), "F tại cửa Hầm về lại Trại");
        console.log("PASS WebGL qua cổng hai chiều bằng A/D và F");
    } else if (idleReview && page.endsWith("dev.html")) {
        const idleSource = /\/characters\/idle\/smith_native-/;
        const lightSource = /\/lighting\/idle\/smith_native-/;
        assert.equal(received.some(url => url.includes("/characters/idle/") || url.includes("/lighting/idle/")), false, "Idle không được nạp trước ở menu");
        const waitAsset = async pattern => {
            for (let i = 0; i < 48 && !received.some(url => pattern.test(url)); ++i) await delay(180);
            assert.equal(received.some(url => pattern.test(url)), true, `Thiếu request lazy ${pattern}`);
            await delay(450);
        };
        await key("F8", "F8", 119, 70);
        await waitAsset(idleSource);
        await shot("developer");
        assert.equal(received.some(url => lightSource.test(url)), false, "LITE không nạp material");
        await key("ArrowUp", "ArrowUp", 38, 80);
        await key("ArrowUp", "ArrowUp", 38, 80);
        await key("Enter", "Enter", 13, 45);
        await key("ArrowUp", "ArrowUp", 38, 80);
        await shot("developer-shader-selection");
        await key("Enter", "Enter", 13, 45);
        await waitAsset(lightSource);
        await key("F8", "F8", 119, 45);
        await shot("idle-lit");
        await key("d", "KeyD", 68, 180);
        await event("rawKeyDown", "Shift", "ShiftLeft", 16);
        await delay(70);
        await shot("dash-b");
        await event("keyUp", "Shift", "ShiftLeft", 16);
        await key("Escape", "Escape", 27, 60);
        await shot("pause");
        await key("ArrowDown", "ArrowDown", 40, 60);
        await key("Enter", "Enter", 13, 60);
        await shot("settings");
        console.log("PASS lazy sprite LITE, material LIT với VFX tắt, Developer F8, Dash, Pause và Settings");
    } else if (page.endsWith("dev.html")) {
        await key("F3", "F3", 114);
        await delay(850);
        await shot("room");
        if (dashReview) {
            await key("F1", "F1", 112, 45);
            await shot("dash-default-help");
            await toggleDash();
            await key("F7", "F7", 118, 45);
            await shot("dash-alternate-after-reset-help");
            await toggleDash();
            await key("F1", "F1", 112, 45);
        }
        await key("F2", "F2", 113, 45);
        await shot("lit");
        await key("F2", "F2", 113, 45);
        await shot("off");
        assert.notDeepEqual(fs.readFileSync(output + "/lit.png"), fs.readFileSync(output + "/off.png"));
        await key("F2", "F2", 113, 45);
        if (!dashReview) await toggleDash();
        assert.notDeepEqual(fs.readFileSync(output + "/menu.png"), fs.readFileSync(output + "/room.png"));
        await event("rawKeyDown", " ", "Space", 32);
        await delay(210);
        await shot("jump");
        await event("keyUp", " ", "Space", 32);
        await delay(650);
        await event("rawKeyDown", "Shift", "ShiftLeft", 16);
        await delay(70);
        await shot("dash");
        await event("keyUp", "Shift", "ShiftLeft", 16);
        await key("d", "KeyD", 68, 800);
        await shot("run");
        await key("Escape", "Escape", 27);
        await delay(200);
        await shot("return");
        assert.deepEqual(fs.readFileSync(output + "/menu.png"), fs.readFileSync(output + "/return.png"));
    }
    socket.close();
    assert.deepEqual(errors, []);
    console.log("PASS WebGL, input CDP và asset: " + page);
})().catch(error => { console.error(error); process.exit(1); });
