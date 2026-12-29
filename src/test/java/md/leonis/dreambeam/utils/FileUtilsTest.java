package md.leonis.dreambeam.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FileUtilsTest {

    @TempDir
    Path dir;

    @Test
    void renameFile() throws IOException {
        Files.writeString(dir.resolve("crazy taxi"), "text");

        FileUtils.renameFile(dir.resolve("crazy taxi"), dir.resolve("Crazy Taxi"));
        assertEquals(List.of("Crazy Taxi"), names());

        FileUtils.renameFile(dir.resolve("Crazy Taxi"), dir.resolve("Crazy Taxi 2"));
        assertEquals(List.of("Crazy Taxi 2"), names());
        assertEquals("text", Files.readString(dir.resolve("Crazy Taxi 2")));
    }

    @Test
    void renameDirectory() throws IOException {
        Files.createFile(Files.createDirectory(dir.resolve("leonis")).resolve("Game"));

        FileUtils.renameFile(dir.resolve("leonis"), dir.resolve("Leonis"));

        assertEquals(List.of("Leonis"), names());
        assertEquals(1, FileUtils.getFilesCount(dir.resolve("Leonis")));
    }

    @Test
    void otherFileIsNotReplaced() throws IOException {
        Files.writeString(dir.resolve("Game 1"), "1");
        Files.writeString(dir.resolve("Game 2"), "2");

        assertThrows(FileAlreadyExistsException.class, () -> FileUtils.renameFile(dir.resolve("Game 1"), dir.resolve("Game 2")));

        assertEquals("1", Files.readString(dir.resolve("Game 1")));
        assertEquals("2", Files.readString(dir.resolve("Game 2")));
    }

    @Test
    void isValidUserName() {
        for (String name : List.of("Leonis", " Leonis ", "Леонис", "Leonis X", "R.G. DC", "Console", "Com", "Based")) {
            assertTrue(FileUtils.isValidUserName(name), name);
        }

        assertFalse(FileUtils.isValidUserName(null));
        for (String name : List.of("", "  ", "a:b", "a/b", "a\\b", "a?", "*", "<a>", "a|b", "a\"b", "a\tb", ".", "..", "Leonis.",
                "con", "NUL", "com1", "LPT1.txt", "Base", "base", " BASE ")) {
            assertFalse(FileUtils.isValidUserName(name), name);
        }
        assertFalse(FileUtils.isValidUserName("pom.xml")); // There is a file with this name
    }

    @Test
    void isValidFileName() {
        for (String name : List.of("Shenmue (Rus) (RGR) [!]", " Shenmue ", "Base", "pom.xml", "102 Dalmatians, Disney's - Puppies")) {
            assertTrue(FileUtils.isValidFileName(name), name);
        }

        assertFalse(FileUtils.isValidFileName(null));
        for (String name : List.of("", "  ", "Tomb Raider: Chronicles", "Who?", "a/b", "a\\b", "Vol.", "Vol. ", "nul")) {
            assertFalse(FileUtils.isValidFileName(name), name);
        }
    }

    // Real names, with the letter case as on the disk
    private List<String> names() throws IOException {
        try (var stream = Files.list(dir)) {
            return stream.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void fileWithSpacesAtTheEndOfNameIsReadable(@TempDir Path directory) throws Exception {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"), "Windows only");
        Path dir = Files.createDirectory(directory.resolve("Quake & 100% (Rus)"));
        String name = "\\\\?\\" + dir.toAbsolutePath() + "\\file1.cfg  ";
        cmd("copy", Files.writeString(directory.resolve("source"), "EXEC").toString(), name);
        try {
            Path file = FileUtils.getFilesList(dir).getFirst(); // Java can get such a path only from a directory

            assertEquals("file1.cfg  ", file.getFileName().toString());
            assertThrows(IOException.class, () -> Files.size(file));
            assertTrue(FileUtils.isReadableByExactName(file));

            cmd("del", name);
            assertFalse(FileUtils.isReadableByExactName(file)); // Real error
        } finally {
            cmd("del", name); // Otherwise JUnit can't delete the directory
        }
        assertFalse(FileUtils.isReadableByExactName(dir.resolve("file1.cfg")));
    }

    private static void cmd(String... command) throws Exception {
        List<String> line = new ArrayList<>(List.of("cmd", "/c"));
        line.addAll(List.of(command));
        new ProcessBuilder(line).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start().waitFor();
    }
}
