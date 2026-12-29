package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import md.leonis.dreambeam.MainApp;
import md.leonis.dreambeam.model.DiskImage;
import md.leonis.dreambeam.statik.Storage;
import md.leonis.dreambeam.utils.JavaFxUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Panes are loaded from the real FXML files.
 */
class PaneViewTest {

    private MainStageController oldController;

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
        Storage.diskImage = new DiskImage(new ArrayList<>(List.of("Total size: 100 bytes.", "file.bin [100 bytes] - 98F6B2D7")));
        oldController = JavaFxUtils.controller;
        JavaFxUtils.controller = new MainStageController(); // The save pane writes to the log
        JavaFxUtils.controller.logListView = new ListView<>();
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        var logged = new CountDownLatch(1);
        Platform.runLater(logged::countDown);
        logged.await();
        Storage.diskImage = null;
        JavaFxUtils.controller = oldController;
    }

    @Test
    void progressIsHiddenBeforeScan() throws IOException {
        ViewPaneController controller = load("ViewPane.fxml", "ru-RU").getController();

        assertFalse(controller.progressVBox.isManaged());
        assertFalse(controller.progressVBox.isVisible());

        controller.progressVBox.setManaged(true); // The scan is started
        assertTrue(controller.progressVBox.isVisible());
    }

    @Test
    void emptyTableTextIsTranslated() throws IOException {
        assertEquals("Список пуст", emptyTableText("ru-RU"));
        assertEquals("The list is empty", emptyTableText("en-US"));
    }

    private static String emptyTableText(String language) throws IOException {
        SavePaneController controller = load("SavePane.fxml", language).getController();
        return assertInstanceOf(Label.class, controller.similarTableView.getPlaceholder()).getText();
    }

    private static FXMLLoader load(String name, String language) throws IOException {
        FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/fxml/" + name), ResourceBundle.getBundle("languages", Locale.forLanguageTag(language)));
        loader.load();
        return loader;
    }
}
