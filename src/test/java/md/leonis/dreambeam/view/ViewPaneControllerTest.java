package md.leonis.dreambeam.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewPaneControllerTest {

    @TempDir
    Path dir;

    @Test
    void fileIsNotReadAfterClose() throws IOException {
        Path file = Files.write(dir.resolve("1st_read.bin"), new byte[1024 * 1024]);
        ViewPaneController controller = new ViewPaneController();

        controller.close();

        assertEquals(0, controller.readAndCalculateCrc32(file, Files.size(file))); // CRC32 of nothing
    }
}
