package md.leonis.dreambeam.statik;

import md.leonis.dreambeam.model.DiskImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {

    private static final int COUNT = 500;

    @TempDir
    Path dir;

    private Path games;

    @BeforeEach
    void setUp() throws IOException {
        clear();
        games = Files.createDirectory(dir.resolve("games"));
        for (int i = 0; i < COUNT; i++) {
            Files.write(games.resolve("Game " + i), lines(i));
        }
    }

    @AfterEach
    void clear() {
        Storage.baseFiles = new HashMap<>();
        Storage.baseHashes = new HashMap<>();
        Storage.baseDuplicates = new HashMap<>();
        Storage.baseFilesLoaded = false;
        Storage.userFiles = new HashMap<>();
        Storage.userHashes = new HashMap<>();
        Storage.userDuplicates = new HashMap<>();
        Storage.userFilesLoaded = false;
        Storage.diskImage = null;
    }

    private static List<String> lines(int size) {
        return List.of("Total size: " + size + " bytes.", "1st_read.bin [" + size + " bytes] - 98F6B2D7");
    }

    private static DiskImage diskImage(int size) {
        return new DiskImage(new ArrayList<>(lines(size)));
    }

    @Test
    void diskIsKnownWhileBaseIsLoading() throws Exception {
        // As after reading of games.dat. "Game 499" is one of the last files
        String crc32 = diskImage(COUNT - 1).getCrc32();
        Storage.baseHashes.put(crc32, "Game 499");

        CompletableFuture<Void> loading = runAsync(() -> Storage.loadBaseFiles(games, true));
        while (!loading.isDone()) {
            assertEquals("Game 499", Storage.baseHashes.get(crc32));
        }
        loading.get();

        assertEquals("Game 499", Storage.baseHashes.get(crc32));
        assertEquals(COUNT, Storage.baseHashes.size());
        assertEquals(COUNT, Storage.baseFiles.size());
    }

    @Test
    void listsStayWhenLoadingFails() throws Exception {
        Storage.loadBaseFiles(games, true);
        Storage.loadUserFiles(games, true);
        Files.createFile(games.resolve("Broken")); // Empty file is not a disk image

        assertThrows(Exception.class, () -> Storage.loadBaseFiles(games, true));
        assertThrows(Exception.class, () -> Storage.loadUserFiles(games, true));

        assertEquals(COUNT, Storage.baseHashes.size());
        assertEquals(COUNT, Storage.baseFiles.size());
        assertEquals(COUNT, Storage.userHashes.size());
        assertEquals(COUNT, Storage.userFiles.size());
    }

    @Test
    void imageSavedDuringLoadingIsNotLost() throws Exception {
        Storage.diskImage = diskImage(COUNT);
        Storage.userFilesLoaded = true;

        CompletableFuture<Void> loading = runAsync(() -> Storage.loadUserFiles(games, true));
        while (Storage.userFilesLoaded && !loading.isDone()) {
            Thread.onSpinWait();
        }
        Thread.sleep(20); // Let it read the list of files
        Storage.saveUserFile(games.resolve("New game"), "New game");
        loading.get();

        assertEquals("New game", Storage.userHashes.get(Storage.diskImage.getCrc32()));
        assertTrue(Storage.userFiles.containsKey(Storage.diskImage.getCrc32()));
        assertEquals(COUNT + 1, Storage.userFiles.size());
    }

    @Test
    void imageSavedToBaseIsKnownWhenMainPaneIsShownAgain() throws Exception {
        Path gamesDat = Files.write(dir.resolve("games.dat"), List.of("Game 1 - " + diskImage(1).getCrc32()));
        Storage.readGamesDat(gamesDat);
        assertEquals(Map.of(diskImage(1).getCrc32(), "Game 1"), Storage.baseHashes);

        Storage.diskImage = diskImage(COUNT);
        Storage.saveUserFileToBase(games.resolve("New game"), "New game");
        Storage.readGamesDat(gamesDat);

        assertEquals("New game", Storage.baseHashes.get(Storage.diskImage.getCrc32()));
        assertEquals("Game 1", Storage.baseHashes.get(diskImage(1).getCrc32()));
    }

    @Test
    void baseFilesAreNeverOverwritten() throws Exception {
        Path game = games.resolve("Game 1");
        Storage.loadBaseFiles(games, true);

        Storage.diskImage = diskImage(1);
        assertFalse(Storage.isOtherImage(game));
        assertFalse(Storage.isOtherImage(games.resolve("No such game")));

        Storage.diskImage = diskImage(COUNT);
        assertTrue(Storage.isOtherImage(game));
        assertTrue(Storage.isOtherImage(Files.createFile(games.resolve("Broken"))));

        Storage.saveUserFileToBase(game, "Game 1");
        assertEquals(lines(1), Files.readAllLines(game));
        assertFalse(Storage.baseHashes.containsKey(Storage.diskImage.getCrc32()));
    }

    @Test
    void diskHasAllItsTitles() throws Exception {
        String crc32 = diskImage(5).getCrc32();
        Files.write(games.resolve("Disk (Non-Rus) (Kudos)"), lines(5));
        Files.write(games.resolve("Disk (PAL-E) (Eng)"), lines(5));

        Storage.loadBaseFiles(games, true);

        assertEquals(List.of("Disk (Non-Rus) (Kudos)", "Disk (PAL-E) (Eng)", "Game 5"), Storage.getBaseTitles(crc32));
        assertEquals(List.of("Game 6"), Storage.getBaseTitles(diskImage(6).getCrc32()));
        assertEquals(List.of(), Storage.getBaseTitles("00000000"));
        assertEquals(COUNT + 2, Storage.getAllBaseTitles().size());
    }

    @Test
    void newTitleOfKnownDiskIsAdded() throws Exception {
        Storage.loadBaseFiles(games, true);
        Storage.diskImage = diskImage(5);

        Storage.saveUserFileToBase(games.resolve("Disk (Non-Rus)"), "Disk (Non-Rus)");

        assertEquals(List.of("Disk (Non-Rus)", "Game 5"), Storage.getBaseTitles(Storage.diskImage.getCrc32()));
    }

    @Test
    void imageSavedAgainIsNotDuplicate() throws Exception {
        Storage.diskImage = diskImage(5);

        Storage.saveUserFile(dir.resolve("Game 5"), "Game 5");
        Storage.saveUserFile(dir.resolve("Game 5"), "Game 5");

        assertEquals(Map.of(), Storage.userDuplicates);
    }

    @Test
    void wizardNameIsUsedOnlyOnce() {
        Storage.wizardName = "Game (Rus) (Vector)";
        assertEquals("Game (Rus) (Vector)", Storage.takeWizardName());
        assertNull(Storage.takeWizardName());
    }

    private interface Action {
        void run() throws Exception;
    }

    private static CompletableFuture<Void> runAsync(Action action) {
        return CompletableFuture.runAsync(() -> {
            try {
                action.run();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
