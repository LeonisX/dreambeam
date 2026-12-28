package md.leonis.dreambeam.view;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WizardStageControllerTest {

    @Test
    void formatDisks() {
        assertEquals("", WizardStageController.formatDisks(1, 1));
        assertEquals("(Disc 1 of 2)", WizardStageController.formatDisks(1, 2));
        assertEquals("(Disc 3 of 4)", WizardStageController.formatDisks(3, 4));
    }

    @Test
    void getOtherTags() {
        assertEquals(List.of(), WizardStageController.getOtherTags(false, false, false));
        assertEquals(List.of("Bad"), WizardStageController.getOtherTags(false, false, true));
        assertEquals(List.of("Homebrew", "GDI", "Bad"), WizardStageController.getOtherTags(true, true, true));
    }

    @Test
    void formatTags() {
        assertEquals("(Rus) (Kudos)", WizardStageController.formatTags(List.of("Rus", "Kudos")));
        assertEquals("(PAL-E) (Eng) (-) (GDI)", WizardStageController.formatTags(List.of("PAL-E", "Eng", "-", "GDI")));
        assertEquals("(-) (Jap) (-)", WizardStageController.formatTags(List.of("", "Jap", " ")));
    }
}
