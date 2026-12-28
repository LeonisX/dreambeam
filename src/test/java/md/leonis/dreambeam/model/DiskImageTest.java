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
    void viewFileNameIsRelative() {
        Path root = dir.getRoot(); // Like D:\
        Path folder = root.resolve("Games").resolve("Sonic");
        String expected = Path.of("data", "1st_read.bin").toString();

        // A disk, the same disk opened as a directory, and an ordinary directory
        assertEquals("1st_read.bin", viewFileName(root, "1ST_READ.BIN", false));
        assertEquals("1st_read.bin", viewFileName(root, "1ST_READ.BIN", true));
        assertEquals("1st_read.bin", viewFileName(folder, "1ST_READ.BIN", true));

        assertEquals(expected, viewFileName(root, "Data/1ST_READ.BIN", false));
        assertEquals(expected, viewFileName(root, "Data/1ST_READ.BIN", true));
        assertEquals(expected, viewFileName(folder, "Data/1ST_READ.BIN", true));
    }

    private String viewFileName(Path directory, String fileName, boolean isDirectory) {
        Path file = directory.resolve(fileName);
        return new DiskImage(0, 0, 0, null, null, null, List.of(file), isDirectory, directory.toFile()).getViewFileName(file);
    }

    @Test
    void scannedImageIsSimilarToTheSameImageFromBase() {
        Path root = dir.getRoot();
        List<Path> files = List.of(root.resolve("1ST_READ.BIN"), root.resolve("Data").resolve("Movie.sfd"));
        DiskImage scanned = new DiskImage(0, 0, 0, null, null, null, files, false, null);
        for (int i = 0; i < files.size(); i++) {
            scanned.getRecords().set(i, new FileRecord(scanned.getViewFileName(files.get(i)), 10 + i, "98F6B2D" + i, false));
        }
        scanned.completeScan(21, false);

        DiskImage fromBase = new DiskImage(scanned.getSaveLines());

        assertEquals(fromBase.getCrc32(), scanned.getCrc32());
        assertEquals(100, scanned.calculateDiffPoints(scanned, fromBase));
        // The scanned image is saved, and now we are looking for images similar to another one
        assertEquals(100, fromBase.calculateDiffPoints(fromBase, scanned));
    }

    @Test
    void unknownCharactersAreReplaced() throws IOException {
        Path path = dir.resolve("log");
        FileUtils.writeToFile(path, List.of("Имя", "ソニック"));
        assertEquals(List.of("Имя", "????"), FileUtils.readFromFile(path));
    }
}
