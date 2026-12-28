package md.leonis.dreambeam.view;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import md.leonis.dreambeam.statik.Config;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.*;

class WizardLanguageTest {

    private WizardStageController controller;

    @BeforeAll
    static void startJavaFx() {
        Config.locale = Locale.of("en", "US");
        Config.loadLanguages();
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException _) {
            // Already started by another test
        }
    }

    @BeforeEach
    void loadWizard() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/WizardStage.fxml"),
                ResourceBundle.getBundle("languages", Locale.of("en", "US")));
        loader.load();
        controller = loader.getController();
    }

    @Test
    void nonRusIsNamedLikeRus() {
        controller.studiaMaxRadioButton.setSelected(true);
        assertEquals("(Rus) (Studia Max)", controller.tagsTextField.getText());

        controller.nonRusRadioButton.setSelected(true);

        assertEquals("(Non-Rus) (Studia Max)", controller.tagsTextField.getText());
        assertTrue(controller.translatorTitledPane.isVisible());
        assertFalse(controller.regionTitledPane.isVisible());
    }

    @Test
    void titleOfListDependsOnLanguage() {
        assertEquals("Translator's Title", controller.translatorTitledPane.getText());

        controller.nonRusRadioButton.setSelected(true);
        assertEquals("Studio", controller.translatorTitledPane.getText());

        controller.rusRadioButton.setSelected(true);
        assertEquals("Translator's Title", controller.translatorTitledPane.getText());
    }

    @Test
    void otherLanguagesHaveRegion() {
        controller.nonRusRadioButton.setSelected(true);
        controller.gerRadioButton.setSelected(true);

        assertEquals("(PAL-E) (Ger) (-)", controller.tagsTextField.getText());
        assertFalse(controller.translatorTitledPane.isVisible());
        assertTrue(controller.regionTitledPane.isVisible());
    }
}
