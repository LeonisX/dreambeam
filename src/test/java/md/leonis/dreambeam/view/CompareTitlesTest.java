package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import md.leonis.dreambeam.model.DiskImage;
import md.leonis.dreambeam.model.Triple;
import md.leonis.dreambeam.model.enums.Style;
import md.leonis.dreambeam.statik.Storage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The compare window must show all titles of the disk, and each of them must be suitable for the search.
 * Buttons are active only when two disks are selected.
 */
class CompareTitlesTest {

    private ComparePaneController controller;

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
        DiskImage shenmue = diskImage("98F6B2D7", "11111111");
        DiskImage otherShenmue = diskImage("98F6B2D7", "22222222");

        Storage.baseFiles = new HashMap<>(Map.of(shenmue.getCrc32(), shenmue, otherShenmue.getCrc32(), otherShenmue));
        Storage.baseHashes = new HashMap<>(Map.of(shenmue.getCrc32(), "Shenmue (PAL-E)", otherShenmue.getCrc32(), "Shenmue (Rus)"));
        Storage.baseDuplicates = new HashMap<>(Map.of("Shenmue (Non-Rus)", "Shenmue (PAL-E)"));
        Storage.baseFilesLoaded = true;

        Storage.userFiles = new HashMap<>(Map.of(shenmue.getCrc32(), shenmue));
        Storage.userHashes = new HashMap<>(Map.of(shenmue.getCrc32(), "My 1"));
        Storage.userDuplicates = new HashMap<>();
        Storage.userFilesLoaded = true;

        controller = new ComparePaneController();
        controller.compareButton = new Button();
        controller.backButton = new Button();
        controller.backButton.setDisable(true); // As in FXML
        controller.similarButton = new Button();
        controller.differenceCheckBox = new CheckBox();
        controller.leftListView = new ListView<>();
        controller.rightListView = new ListView<>();
        controller.leftToggleGroup = new ToggleGroup();
        controller.rightToggleGroup = new ToggleGroup();
        controller.leftUserRadioButton = radioButton(controller.leftToggleGroup);
        controller.leftBaseRadioButton = radioButton(controller.leftToggleGroup);
        controller.rightUserRadioButton = radioButton(controller.rightToggleGroup);
        controller.rightBaseRadioButton = radioButton(controller.rightToggleGroup);
        controller.initialize();
        controller.leftBaseRadioButton.setSelected(true);
    }

    @AfterEach
    void tearDown() {
        Storage.baseFiles = new HashMap<>();
        Storage.baseHashes = new HashMap<>();
        Storage.baseDuplicates = new HashMap<>();
        Storage.baseFilesLoaded = false;
        Storage.userFiles = new HashMap<>();
        Storage.userHashes = new HashMap<>();
        Storage.userDuplicates = new HashMap<>();
        Storage.userFilesLoaded = false;
    }

    @Test
    void allTitlesAreShown() {
        List<String> titles = List.of("Shenmue (Non-Rus)", "Shenmue (PAL-E)", "Shenmue (Rus)");

        assertEquals(titles, titles(controller.leftListView));
        assertEquals(titles, titles(controller.rightListView));
    }

    @Test
    void similarDisksAreFoundByAnyTitle() {
        for (int i = 0; i < 2; i++) { // Non-Rus and PAL-E
            controller.leftListView.getSelectionModel().select(i);
            controller.similarButtonClick();

            List<String> similar = titles(controller.rightListView).stream().map(t -> t.substring(0, t.lastIndexOf(" ("))).toList();
            assertEquals(List.of("Shenmue (Non-Rus)", "Shenmue (PAL-E)", "Shenmue (Rus)"), similar);
            controller.backButtonClick();
        }
    }

    @Test
    void userDiskIsFoundByAnyTitle() {
        String crc32 = Storage.userHashes.keySet().iterator().next();
        Storage.userDuplicates = new HashMap<>(Map.of("My 1", "My 2", "My 2", "My 1")); // Saved as 1, 2 and 1 again

        assertEquals(List.of("My 1", "My 2"), Storage.getUserTitles(crc32));
        assertEquals(crc32, Storage.getUserFile("My 1").getCrc32());
        assertEquals(crc32, Storage.getUserFile("My 2").getCrc32());
    }

    @Test
    void nothingToCompare() {
        checkButtons(true);

        Storage.userHashes = new HashMap<>(); // The user has no saved images
        controller.initialize();
        controller.leftUserRadioButton.setSelected(true);
        checkButtons(false);
        controller.differenceCheckBox.setSelected(true); // Must not start the comparison
        assertEquals(List.of(), titles(controller.leftListView));

        controller.leftBaseRadioButton.setSelected(true);
        checkButtons(true);
        controller.rightListView.getSelectionModel().clearSelection();
        checkButtons(false);
        controller.rightListView.getSelectionModel().select(1);
        checkButtons(true);

        controller.similarButtonClick();
        checkButtons(false);
        controller.rightListView.getSelectionModel().select(1);
        checkButtons(false);
        controller.backButtonClick();
        checkButtons(true);
    }

    private void checkButtons(boolean active) {
        assertEquals(active, !controller.compareButton.isDisabled());
        assertEquals(active, !controller.similarButton.isDisabled());
    }

    private static DiskImage diskImage(String... hashes) {
        List<String> lines = new ArrayList<>(List.of("Total size: 200 bytes."));
        for (int i = 0; i < hashes.length; i++) {
            lines.add("file" + i + ".bin [100 bytes] - " + hashes[i]);
        }
        return new DiskImage(lines);
    }

    private static RadioButton radioButton(ToggleGroup group) {
        RadioButton button = new RadioButton();
        button.setToggleGroup(group);
        return button;
    }

    private static List<String> titles(ListView<Triple<Style, String, Object>> listView) {
        return listView.getItems().stream().map(Triple::center).toList();
    }
}
