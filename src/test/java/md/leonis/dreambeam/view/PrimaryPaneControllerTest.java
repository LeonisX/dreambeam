package md.leonis.dreambeam.view;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrimaryPaneControllerTest {

    @Test
    void emptyCdDriveIsFoundInAnyLanguage() throws IOException {
        assertEquals(Set.of("cd", "en", "ru", "no message"), findCdDrives("hdd", "cd", "en", "ru", "no message"));
    }

    @Test
    void unavailableDriveDoesNotHideOthers() throws IOException {
        assertEquals(Set.of("cd"), findCdDrives("network", "locked", "cd"));
    }

    private static Set<String> findCdDrives(String... roots) throws IOException {
        List<Path> paths = Stream.of(roots).map(Path::of).toList();
        return PrimaryPaneController.findCdDrives(paths, root -> switch (root.toString()) {
            case "hdd" -> false;
            case "network" -> throw new NoSuchFileException("N:\\");
            case "locked" -> throw new AccessDeniedException("L:\\");
            case "en" -> throw new FileSystemException("E:\\", null, "The device is not ready");
            case "ru" -> throw new FileSystemException("E:\\", null, "Устройство не готово");
            case "no message" -> throw new FileSystemException(null);
            default -> true;
        }).keySet();
    }
}
