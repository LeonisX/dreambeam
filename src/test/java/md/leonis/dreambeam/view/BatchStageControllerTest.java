package md.leonis.dreambeam.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BatchStageControllerTest {

    @TempDir
    Path dir;

    @Test
    void scanIsStoppedByClose() {
        BatchStageController controller = new BatchStageController();
        controller.isRunning = true;

        controller.close();

        assertFalse(controller.isRunning);
    }

    @Test
    void closedDirectoryDoesNotHideImages() throws IOException {
        Path first = Files.createFile(Files.createDirectory(dir.resolve("a")).resolve("Game.cdi"));
        Path closed = Files.createDirectory(dir.resolve("closed"));
        Path last = Files.createFile(Files.createDirectory(dir.resolve("z")).resolve("GAME.ISO"));
        Files.createFile(dir.resolve("readme.txt"));

        AclFileAttributeView view = Files.getFileAttributeView(closed, AclFileAttributeView.class);
        assumeTrue(view != null, "Windows only");
        List<AclEntry> acl = view.getAcl();
        view.setAcl(List.of(AclEntry.newBuilder().setType(AclEntryType.DENY).setPrincipal(view.getOwner())
                .setPermissions(AclEntryPermission.LIST_DIRECTORY).build()));
        try {
            BatchStageController controller = new BatchStageController();
            controller.isRunning = true;
            List<Path> errors = new ArrayList<>();

            assertEquals(List.of(first, last), controller.findImages(dir, (path, _) -> errors.add(path)));
            assertEquals(List.of(closed), errors);
        } finally {
            view.setAcl(acl);
        }
    }
}
