package md.leonis.dreambeam.model;

import md.leonis.dreambeam.utils.BinaryUtils;
import md.leonis.dreambeam.utils.FileUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Compatibility with the Delphi version: files are windows-1251 with CRLF, the image key is CRC32 of the file bytes.
 */
class DiskImageTest {

    private static final Charset WINDOWS_1251 = Charset.forName("windows-1251");

    @TempDir
    Path dir;

    @Test
    void keyIsFileCrc32() throws IOException {
        checkRoundTrip("""
                Total size: 30 bytes.
                1st_read.bin [10 bytes] - 98F6B2D7
                file1.cfg   [0 bytes] - Error!!!
                русификатор\\авторы\\Имя.png [20 bytes] - BB5FC90C
                """);
    }

    private void checkRoundTrip(String text) throws IOException {
        byte[] delphi = text.replace("\n", "\r\n").getBytes(WINDOWS_1251);
        Path source = Files.write(dir.resolve("delphi"), delphi);

        DiskImage diskImage = new DiskImage(FileUtils.readFromFile(source));
        assertEquals(BinaryUtils.crc32String(delphi), diskImage.getCrc32());

        Path target = dir.resolve("java");
        FileUtils.writeToFile(target, diskImage.getSaveLines());
        assertArrayEquals(delphi, Files.readAllBytes(target));
    }

    @Test
    void unknownCharactersAreReplaced() throws IOException {
        Path path = dir.resolve("log");
        FileUtils.writeToFile(path, List.of("Имя", "ソニック"));
        assertEquals(List.of("Имя", "????"), FileUtils.readFromFile(path));
    }
}
