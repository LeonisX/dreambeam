package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.scene.control.ListView;
import md.leonis.dreambeam.statik.Storage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainStageControllerTest {

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException _) { // Already started by another test
        }
    }

    @Test
    void finishLinesAreAddedAtOnce() {
        MainStageController controller = new MainStageController();
        controller.logListView = new ListView<>();
        controller.logListView.getItems().add("last message");

        controller.addFinishLines();

        List<String> lines = List.copyOf(controller.logListView.getItems()); // This is what goes to the file
        assertEquals(5, lines.size());
        assertEquals(List.of("last message", "", Storage.HR), lines.subList(0, 3));
        assertTrue(lines.get(3).matches(".+ \\d{4}-\\d\\d-\\d\\dT.+Z"), lines.get(3));
        assertEquals(Storage.HR, lines.get(4));
    }
}
