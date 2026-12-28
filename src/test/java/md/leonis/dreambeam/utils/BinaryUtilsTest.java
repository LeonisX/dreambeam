package md.leonis.dreambeam.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class BinaryUtilsTest {

    private static final int BLOCK = 1024 * 128;

    @TempDir
    Path dir;

    @Test
    void fileCrc32IsTheSameAsCrc32OfAllBytes() throws IOException {
        Random random = new Random(1);
        for (int size : new int[]{0, 1, 2048, BLOCK - 1, BLOCK, BLOCK + 1, 3 * BLOCK, 5_000_001}) {
            byte[] bytes = new byte[size];
            random.nextBytes(bytes);
            Path file = Files.write(dir.resolve("file" + size), bytes);
            List<Long> progress = new ArrayList<>();

            assertEquals(BinaryUtils.crc32(bytes), BinaryUtils.crc32(file, size, () -> true, progress::add), "size " + size);

            assertEquals(size == 0 ? 0 : (size - 1) / BLOCK + 1, progress.size());
            if (size > 0) {
                assertEquals(size, progress.getLast());
            }
        }
    }

    @Test
    void partiallyReadFileIsError() throws IOException {
        Path file = Files.write(dir.resolve("file"), new byte[1000]);
        assertThrows(IOException.class, () -> BinaryUtils.crc32(file, 1001, () -> true, _ -> {
        }));
        assertThrows(IOException.class, () -> BinaryUtils.crc32(file, 0, () -> true, _ -> { // Size is not read
        }));
        assertThrows(IOException.class, () -> BinaryUtils.crc32(dir.resolve("absent"), 0, () -> true, _ -> {
        }));
    }

    @Test
    void readingCanBeStopped() throws IOException {
        Path file = Files.write(dir.resolve("file"), new byte[10 * BLOCK]);
        List<Long> progress = new ArrayList<>();

        BinaryUtils.crc32(file, 10 * BLOCK, () -> progress.size() < 2, progress::add);

        assertEquals(List.of((long) BLOCK, 2L * BLOCK), progress);
    }
}
