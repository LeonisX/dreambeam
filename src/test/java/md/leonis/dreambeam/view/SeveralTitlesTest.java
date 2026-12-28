package md.leonis.dreambeam.view;

import md.leonis.dreambeam.statik.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SeveralTitlesTest {

    @BeforeEach
    void setUp() {
        Storage.baseHashes = new HashMap<>(Map.of("1", "Shenmue (PAL-E)", "2", "Sonic (Eng)"));
        Storage.baseDuplicates = new HashMap<>(Map.of("Shenmue (Non-Rus)", "Shenmue (PAL-E)"));
    }

    @AfterEach
    void clear() {
        Storage.baseHashes = new HashMap<>();
        Storage.baseDuplicates = new HashMap<>();
        Storage.userHashes = new HashMap<>();
    }

    @Test
    void auditKeepsSecondTitle() {
        Storage.userHashes = new HashMap<>(Map.of("1", "Shenmue (Non-Rus)", "2", "Sonik", "3", "My game"));

        assertEquals(Map.of("Sonic (Eng)", "Sonik"), AuditStageController.findOldTitles());
        assertEquals(List.of("My game", "Sonik"), AuditStageController.getUserUniqueGames());
    }

    @Test
    void savedTitleIsPreferred() {
        List<String> titles = Storage.getBaseTitles("1");

        assertEquals("Shenmue (Non-Rus)", SavePaneController.chooseTitle(titles, "Shenmue (PAL-E)", "Shenmue (Non-Rus)"));
        assertEquals("Shenmue (PAL-E)", SavePaneController.chooseTitle(titles, "Shenmue (PAL-E)", "My name"));
        assertEquals("Shenmue (PAL-E)", SavePaneController.chooseTitle(titles, "Shenmue (PAL-E)", null));
    }
}
