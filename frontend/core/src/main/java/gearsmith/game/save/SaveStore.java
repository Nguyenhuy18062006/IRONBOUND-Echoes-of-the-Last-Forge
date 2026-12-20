package gearsmith.game.save;

public interface SaveStore {
    String read();
    void write(String json);
}
