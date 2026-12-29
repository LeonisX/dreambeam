package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import md.leonis.dreambeam.statik.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Lists must survive when the selection is cleared: Ctrl + click, new search and so on.
 */
class SelectionTest {

    // JavaFX doesn't throw exceptions of listeners, it passes them to this handler
    private final List<Throwable> errors = new ArrayList<>();

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException _) { // Already started by another test
        }
    }

    @BeforeEach
    void setUp() {
        Thread.currentThread().setUncaughtExceptionHandler((_, e) -> errors.add(e));
    }

    @AfterEach
    void tearDown() {
        Thread.currentThread().setUncaughtExceptionHandler(null);
        Storage.baseHashes = new HashMap<>();
        Storage.baseDuplicates = new HashMap<>();
        Storage.textMap = null;
        assertEquals(List.of(), errors);
    }

    @Test
    void similarImages() {
        SavePaneController controller = new SavePaneController();
        controller.titleTextField = new TextField();
        controller.similarTableView = new TableView<>();
        controller.titleTableColumn = new TableColumn<>();
        controller.diffTableColumn = new TableColumn<>();
        controller.sourceTableColumn = new TableColumn<>();
        controller.similarTableView.getColumns().addAll(List.of(controller.titleTableColumn, controller.diffTableColumn, controller.sourceTableColumn));
        controller.initSimilarTable();

        controller.showSimilar(List.of(diff("Nine", 9.5), diff("Hundred", 100), diff("Quarter", 25), diff("Eighty", 80.25)));
        assertEquals(List.of("Hundred", "Eighty", "Quarter", "Nine"),
                controller.similarTableView.getItems().stream().map(SavePaneController.Diff::title).toList());

        controller.similarTableView.getSelectionModel().select(1);
        assertEquals("Eighty", controller.titleTextField.getText());

        controller.showSimilar(List.of(diff("Other", 50)));
        assertNull(controller.similarTableView.getSelectionModel().getSelectedItem());
        assertEquals("Eighty", controller.titleTextField.getText());
    }

    @Test
    void wrongImageTitleIsNotSaved() {
        SavePaneController controller = new SavePaneController();
        controller.titleTextField = new TextField();
        controller.saveButton = new Button();
        controller.wrongTitleLabel = new Label();
        controller.initTitleField();

        checkTitle(controller, "  Shenmue (Rus)  ", "Shenmue (Rus)", true, false);
        checkTitle(controller, "Tomb Raider: Chronicles", "Tomb Raider: Chronicles", false, true);
        checkTitle(controller, "Who?", "Who?", false, true);
        checkTitle(controller, "   ", "", false, false); // Nothing is entered yet, it is not a mistake
        checkTitle(controller, "Shenmue", "Shenmue", true, false);
    }

    private static void checkTitle(SavePaneController controller, String text, String name, boolean canSave, boolean isWrong) {
        controller.titleTextField.setText(text);

        assertEquals(name, controller.name);
        assertEquals(canSave, !controller.saveButton.isDisabled(), text);
        assertEquals(isWrong, controller.wrongTitleLabel.isVisible(), text);
    }

    private static SavePaneController.Diff diff(String title, double diff) {
        return new SavePaneController.Diff("", title, diff, SavePaneController.Source.BASE);
    }

    @Test
    void baseGames() {
        BaseStageController controller = createBaseController(Map.of("11111111", "Game 1", "22222222", "Game 2"), Map.of("22222222", "Text 2"));
        assertFalse(controller.textArea.isDisabled());

        controller.gamesListView.getSelectionModel().select(1);
        assertEquals("Text 2", controller.textArea.getText());

        controller.gamesListView.getSelectionModel().clearSelection();
        assertEquals("", controller.textArea.getText());
        assertTrue(controller.textArea.isDisabled());
        controller.saveText(true); // As the Close button does
        assertEquals(Map.of("22222222", "Text 2"), Storage.textMap);

        controller.gamesListView.getSelectionModel().select(1);
        assertEquals("Text 2", controller.textArea.getText());
        assertFalse(controller.textArea.isDisabled());
    }

    @Test
    void allTitlesHaveTheSameText() {
        Storage.baseDuplicates = new HashMap<>(Map.of("Disk (Non-Rus)", "Disk (PAL-E)"));
        BaseStageController controller = createBaseController(Map.of("11111111", "Disk (PAL-E)", "22222222", "Game"), Map.of("11111111", "Text"));
        assertEquals(List.of("+Disk (Non-Rus)", "+Disk (PAL-E)", "Game"), controller.gamesListView.getItems());

        controller.gamesListView.getSelectionModel().select(1);
        assertEquals("Text", controller.textArea.getText());

        controller.textArea.clear();
        controller.gamesListView.getSelectionModel().select(0);
        assertEquals("", controller.textArea.getText());
        assertEquals(List.of("Disk (Non-Rus)", "Disk (PAL-E)", "Game"), controller.gamesListView.getItems());
        assertEquals(Map.of(), Storage.textMap);
    }

    @Test
    void emptyBase() {
        BaseStageController controller = createBaseController(Map.of(), Map.of());
        assertTrue(controller.textArea.isDisabled());
        controller.saveText(true);
    }

    private static BaseStageController createBaseController(Map<String, String> hashes, Map<String, String> texts) {
        Storage.baseHashes = new HashMap<>(hashes);
        Storage.textMap = new HashMap<>(texts);
        BaseStageController controller = new BaseStageController();
        controller.gamesListView = new ListView<>();
        controller.textArea = new TextArea();
        controller.initGames();
        return controller;
    }
}
