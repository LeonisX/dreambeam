package md.leonis.dreambeam.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewPaneControllerTest {

    @Test
    void scanIsStoppedByClose() {
        ViewPaneController controller = new ViewPaneController();
        assertFalse(controller.breaked);

        controller.close();

        assertTrue(controller.breaked);
    }
}
