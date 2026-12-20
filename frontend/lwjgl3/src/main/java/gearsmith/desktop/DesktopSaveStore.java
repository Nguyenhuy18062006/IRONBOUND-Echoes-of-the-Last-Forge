package gearsmith.desktop;

import gearsmith.game.save.SaveStore;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class DesktopSaveStore implements SaveStore {
    private final Path path;

    public DesktopSaveStore(Path path) {
        this.path = path.toAbsolutePath();
    }

    @Override
    public String read() {
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (NoSuchFileException missing) {
            return null;
        } catch (IOException error) {
            throw new IllegalStateException("Không đọc được bản lưu " + path, error);
        }
    }

    @Override
    public void write(String json) {
        try {
            Path parent = path.getParent();
            Files.createDirectories(parent);
            Path pending = Files.createTempFile(parent, "campaign-", ".tmp");
            try {
                try (FileChannel channel = FileChannel.open(pending, StandardOpenOption.WRITE)) {
                    ByteBuffer data = ByteBuffer.wrap(json.getBytes(StandardCharsets.UTF_8));
                    while (data.hasRemaining()) channel.write(data);
                    channel.force(true);
                }
                Files.move(pending, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(pending);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Không ghi được bản lưu " + path, error);
        }
    }
}
