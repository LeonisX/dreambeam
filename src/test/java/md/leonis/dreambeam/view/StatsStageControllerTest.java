package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import md.leonis.dreambeam.model.Triple;
import md.leonis.dreambeam.model.enums.Style;
import md.leonis.dreambeam.statik.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StatsStageControllerTest {

    private StatsStageController controller;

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
        Map<String, String> games = Map.of("1", "Alpha (Rus)", "2", "Azure (PAL-E)", "3", "Bomber (Rus)", "4", "Buggy (Rus)");
        Storage.baseHashes = new HashMap<>(games);
        Storage.userHashes = new HashMap<>(games);
        Storage.userFilesLoaded = true;

        controller = new StatsStageController();
        controller.differenceCheckBox = new CheckBox();
        controller.leftListView = new ListView<>();
        controller.rightListView = new ListView<>();
        controller.userLabel = new Label();
        controller.baseLabel = new Label();
        controller.filterToggleGroup = new ToggleGroup();
        controller.allRadioButton = radioButton();
        controller.rusRadioButton = radioButton();
        controller.usaRadioButton = radioButton();
        controller.eurRadioButton = radioButton();
        controller.japRadioButton = radioButton();
        controller.homeRadioButton = radioButton();
        controller.gdiRadioButton = radioButton();
        controller.allRadioButton.setSelected(true);
        controller.initialize();
    }

    private RadioButton radioButton() {
        RadioButton button = new RadioButton();
        button.setToggleGroup(controller.filterToggleGroup);
        return button;
    }

    @AfterEach
    void tearDown() {
        Storage.baseHashes = new HashMap<>();
        Storage.userHashes = new HashMap<>();
        Storage.baseDuplicates = new HashMap<>();
        Storage.userDuplicates = new HashMap<>();
        Storage.userFilesLoaded = false;
    }

    @Test
    void handlersAreCreatedOnlyOnce() {
        var left = controller.leftListView.getOnKeyPressed();
        var right = controller.rightListView.getOnKeyPressed();

        controller.rusRadioButton.setSelected(true);
        controller.differenceCheckBox.setSelected(true);

        assertSame(left, controller.leftListView.getOnKeyPressed());
        assertSame(right, controller.rightListView.getOnKeyPressed());
    }

    @Test
    void listsAreSynchronizedAfterAnyKey() {
        for (KeyCode code : new KeyCode[]{KeyCode.DOWN, KeyCode.SHIFT, KeyCode.ESCAPE, KeyCode.ENTER, KeyCode.B}) {
            press(code, code == KeyCode.B ? "b" : "");
            controller.leftListView.getSelectionModel().select(1);
            assertEquals("Azure (PAL-E)", selected(controller.rightListView), code.toString());
            controller.rightListView.getSelectionModel().select(3);
            assertEquals("Buggy (Rus)", selected(controller.leftListView), code.toString());
        }
    }

    @Test
    void searchByLetters() {
        press(KeyCode.A, "a");
        assertEquals("Alpha (Rus)", selected(controller.leftListView));
        press(KeyCode.A, "a");
        assertEquals("Azure (PAL-E)", selected(controller.leftListView));

        controller.leftListView.getSelectionModel().select(0);
        press(KeyCode.Z, "z"); // "az"
        assertEquals("Azure (PAL-E)", selected(controller.leftListView));
        assertEquals("Azure (PAL-E)", selected(controller.rightListView));
    }

    @Test
    void allTitlesAreShown() {
        Storage.baseDuplicates = new HashMap<>(Map.of("Azure (Non-Rus)", "Azure (PAL-E)"));
        Storage.userHashes.put("2", "Azure (Non-Rus)");
        controller.initialize();

        assertEquals(List.of("Alpha (Rus)", "Azure (Non-Rus)", "Azure (PAL-E)", "Bomber (Rus)", "Buggy (Rus)"), titles(controller.rightListView));
        controller.differenceCheckBox.setSelected(true);
        assertEquals(List.of(), titles(controller.leftListView)); // The second title is not unique
        assertEquals(List.of("Azure (PAL-E)"), titles(controller.rightListView));
    }

    private static List<String> titles(ListView<Triple<Style, String, Object>> listView) {
        return listView.getItems().stream().map(Triple::center).toList();
    }

    private void press(KeyCode code, String text) {
        controller.leftListView.getOnKeyPressed().handle(new KeyEvent(KeyEvent.KEY_PRESSED, text, text, code, false, false, false, false));
    }

    private static String selected(ListView<Triple<Style, String, Object>> listView) {
        return listView.getSelectionModel().getSelectedItem().center();
    }
}
