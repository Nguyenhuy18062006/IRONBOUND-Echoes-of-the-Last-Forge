package gearsmith.game.scene;

final class SceneProp {
    final String id, asset, cell, interaction, flag;
    final float x, y;
    final boolean afterClear;
    final String[] requires;

    SceneProp(String id, String asset, String cell, String interaction, float x, float y,
              boolean afterClear, String flag, String[] requires) {
        this.id = id;
        this.asset = asset;
        this.cell = cell;
        this.interaction = interaction;
        this.x = x;
        this.y = y;
        this.afterClear = afterClear;
        this.flag = flag;
        this.requires = requires;
    }
}
