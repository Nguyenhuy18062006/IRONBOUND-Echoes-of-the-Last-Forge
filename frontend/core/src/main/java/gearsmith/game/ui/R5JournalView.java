package gearsmith.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import gearsmith.game.presentation.UiFonts;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import gearsmith.game.assets.R5Assets;
import gearsmith.game.application.CampaignPanels;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class R5JournalView {
    private static final Color COPPER = Color.valueOf("e1ae70");
    private static final Color PAPER = Color.valueOf("f1e1c5");
    private static final Color MUTED = Color.valueOf("af9e86");
    private static final Color COMPLETE = Color.valueOf("a2d4b4");
    private static final Color LINK = Color.valueOf("8e613e");
    private static final String[] CHAPTERS = {"Trại", "Chương I", "Chương II", "Chương III", "Chương IV", "Chương V"};
    private final R5Assets assets;
    private final R5MenuArt art;
    private final JsonValue campaign;
    private final Texture pixel;
    private final List<JsonValue> missions = new ArrayList<>();
    private final List<Rectangle> nodes = new ArrayList<>();
    private final List<Rectangle> rows = new ArrayList<>();
    private final Rectangle journalTab = new Rectangle(35, 485, 140, 30);
    private final Rectangle mapTab = new Rectangle(185, 485, 140, 30);
    private final Rectangle back = new Rectangle(794, 485, 130, 30);
    private final GlyphLayout layout = new GlyphLayout();
    private int selection;
    private boolean map;

    public R5JournalView(R5Assets assets, R5MenuArt art, Texture pixel) {
        this.assets = assets;
        this.art = art;
        this.pixel = pixel;
        campaign = assets.manifest().require("campaign");
        for (JsonValue room : campaign.require("rooms")) missions.add(campaign.require("missions").require(room.getString("id")));
        missions.sort(Comparator.comparingInt((JsonValue mission) -> mission.getInt("chapter"))
            .thenComparing(mission -> "optional".equals(mission.getString("kind"))));
        int[] chapterSlots = new int[CHAPTERS.length];
        for (JsonValue mission : missions) {
            int index = rows.size();
            int chapter = mission.getInt("chapter");
            nodes.add(new Rectangle(155 + 145 * (chapterSlots[chapter]++), 405 - 59 * chapter, 134, 38));
            rows.add(new Rectangle(48 + (index / 10) * 266, 422 - (index % 10) * 35, 252, 29));
        }
    }

    public void open(String scene, boolean map) {
        this.map = map;
        for (int i = 0; i < missions.size(); i++) {
            if (scene.equals(missions.get(i).getString("sceneId"))) selection = i;
        }
    }

    public void showMap(boolean map) { this.map = map; }

    public boolean overBack(Vector2 point) { return back.contains(point); }

    public void select(Vector2 point) {
        if (journalTab.contains(point)) showMap(false);
        else if (mapTab.contains(point)) showMap(true);
        else {
            for (int i = 0; i < missions.size(); i++) {
                if (row(i).contains(point)) selection = i;
            }
        }
    }

    public void move(int delta) {
        selection = (selection + delta + missions.size()) % missions.size();
    }

    private Rectangle row(int index) {
        return (map ? nodes : rows).get(index);
    }

    public void draw(SpriteBatch batch, BitmapFont font, CampaignPanels.Journal scene, Vector2 pointer,
                     String journalKey, String mapKey) {
        art.frame(batch);
        art.button(batch, font, journalTab, "Nhật ký  " + journalKey, true, !map, journalTab.contains(pointer), false);
        art.button(batch, font, mapTab, "Bản đồ  " + mapKey, true, map, mapTab.contains(pointer), false);
        art.button(batch, font, back, "Quay lại", true, false, back.contains(pointer), false);
        art.panel(batch, 33, 32, map ? 720 : 550, 438);
        art.panel(batch, map ? 761 : 595, 32, map ? 166 : 332, 438);
        if (map) {
            for (int i = 0; i < CHAPTERS.length; i++) label(batch, art.heading(), CHAPTERS[i], 52, 432 - 59 * i, 96, COPPER, 0.98f);
            drawPaths(batch, scene);
        }
        for (int i = 0; i < missions.size(); i++) {
            JsonValue mission = missions.get(i);
            String id = mission.getString("sceneId");
            boolean known = scene.visited(id);
            String title = known ? mission.getString("titleVi") : "Chưa khám phá";
            if (!map && known && scene.missionComplete(mission)) title = "Xong - " + title;
            Rectangle row = row(i);
            boolean focused = i == selection || (map && scene.currentScene().equals(id));
            art.button(batch, font, row, title, known || i == selection, focused, row.contains(pointer), false);
        }
        if (map) drawMapDetail(batch, font, scene, missions.get(selection));
        else drawJournalDetail(batch, font, scene, missions.get(selection));
    }

    private void drawPaths(SpriteBatch batch, CampaignPanels.Journal scene) {
        for (JsonValue room : campaign.require("rooms")) {
            String id = room.getString("id");
            if (!scene.visited(id)) continue;
            Rectangle from = node(id);
            for (JsonValue exit : room.require("exits")) {
                String target = exit.getString("target");
                if (!scene.visited(target) || "camp".equals(target)) continue;
                Rectangle to = node(target);
                if (from.y == to.y || "camp".equals(id)) {
                    batch.setColor(LINK);
                    if (from.y == to.y) {
                        float distance = Math.abs(from.x - to.x);
                        if (distance < 150) batch.draw(pixel, Math.min(from.x, to.x) + from.width, from.y + from.height / 2,
                            distance - from.width, 2);
                        else {
                            float fromCenter = from.x + from.width / 2;
                            float toCenter = to.x + to.width / 2;
                            float top = from.y + from.height;
                            batch.draw(pixel, fromCenter, top, 2, 9);
                            batch.draw(pixel, toCenter, top, 2, 9);
                            batch.draw(pixel, Math.min(fromCenter, toCenter), top + 8, distance + 2, 2);
                        }
                    } else batch.draw(pixel, from.x + from.width / 2, to.y + to.height, 2, from.y - to.y - to.height);
                    batch.setColor(Color.WHITE);
                }
            }
        }
    }

    private Rectangle node(String scene) {
        for (int i = 0; i < missions.size(); i++) {
            if (scene.equals(missions.get(i).getString("sceneId"))) return nodes.get(i);
        }
        throw new IllegalArgumentException(scene);
    }

    private void drawMapDetail(SpriteBatch batch, BitmapFont font, CampaignPanels.Journal scene, JsonValue mission) {
        String id = mission.getString("sceneId");
        if (scene.visited(id)) {
            String background = assets.manifest().require("scenes").require(id).getString("background");
            Texture picture = assets.picture("backgrounds", background);
            batch.draw(picture, 775, 379, 138, 78);
        }
        float y = label(batch, art.heading(), scene.visited(id) ? mission.getString("titleVi") : "Chưa khám phá",
            775, 355, 138, COPPER, 1.16f);
        if ("optional".equals(mission.getString("kind"))) y = label(batch, font, "Nhánh phụ", 775, y, 138, MUTED, 0.95f);
        JsonValue gate = campaign.require("gates").get(id);
        if (gate != null) {
            y = label(batch, font, "Yêu cầu cấp " + gate.getInt("minLevel"), 775, y, 138, PAPER, 0.95f);
            if (!scene.hasFlag(gate.getString("requiresStoryFlag"))) label(batch, font, "Chưa đủ điều kiện cốt truyện", 775, y, 138, MUTED, 0.9f);
        }
        if (scene.currentScene().equals(id)) label(batch, font, "Vị trí hiện tại", 775, 170, 138, COPPER, 0.95f);
        if (scene.isCheckpoint(id)) label(batch, font, "Điểm hồi sinh", 775, 135, 138, PAPER, 0.95f);
        if (scene.visited(id) && scene.missionComplete(mission)) {
            label(batch, font, "Đã hoàn thành", 775, 100, 138, COMPLETE, 0.95f);
        }
    }

    private void drawJournalDetail(SpriteBatch batch, BitmapFont font, CampaignPanels.Journal scene, JsonValue mission) {
        String id = mission.getString("sceneId");
        if (!scene.visited(id)) {
            label(batch, font, "Khám phá khu vực để mở mục nhật ký.", 616, 440, 288, MUTED, 1f);
            return;
        }
        float y = label(batch, art.heading(), mission.getString("titleVi"), 616, 440, 288, COPPER, 1.3f) - 10;
        for (String section : new String[] {"requiredObjectives", "optionalObjectives"}) {
            JsonValue goals = mission.require(section);
            if (goals.size == 0) continue;
            y = label(batch, art.heading(), "requiredObjectives".equals(section) ? "Mục tiêu" : "Mục tiêu tùy chọn", 616, y, 288, COPPER, 1f);
            for (JsonValue goal : goals) {
                boolean done = scene.objectiveComplete(mission, goal);
                y = label(batch, font, (done ? "Xong - " : "•  ") + goal.getString("labelVi"), 616, y, 288, done ? COMPLETE : PAPER, 0.93f);
            }
            y -= 10;
        }
        label(batch, font, mission.getString("hintVi"), 616, y, 288, MUTED, 0.91f);
    }

    private float label(SpriteBatch batch, BitmapFont font, String text, float x, float y, float width, Color color, float scale) {
        UiFonts.size(font, scale);
        font.setColor(color);
        layout.setText(font, text, color, width, Align.left, true);
        font.draw(batch, layout, x, y);
        return y - layout.height - 12;
    }
}
