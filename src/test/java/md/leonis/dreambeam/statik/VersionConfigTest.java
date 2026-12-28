package md.leonis.dreambeam.statik;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VersionConfigTest {

    @TempDir
    Path dir;

    @BeforeEach
    void setUp() {
        VersionConfig.load();
    }

    @Test
    void remoteVersionDoesNotReplaceLocal() throws Exception {
        String version = VersionConfig.getVersion();
        String date = VersionConfig.getDate();
        String url = VersionConfig.getRemoteURL().toString();
        Path file = Files.writeString(dir.resolve("version.properties"), "version=99.0\ndate=01.01.2099\nremote=https://example.com/\n");

        assertEquals("99.0", VersionConfig.loadRemote(file.toUri().toURL()).version());

        assertEquals(version, VersionConfig.getVersion());
        assertEquals(date, VersionConfig.getDate());
        assertEquals(url, VersionConfig.getRemoteURL().toString());
    }

    @Test
    void isNewVersion() {
        String current = VersionConfig.getVersion();
        assertTrue(VersionConfig.isNewVersion("99.0", current));
        assertTrue(VersionConfig.isNewVersion("99.0", "98.0"));
        assertFalse(VersionConfig.isNewVersion("99.0", "99.0")); // Already notified
        assertFalse(VersionConfig.isNewVersion(current, current));
        assertFalse(VersionConfig.isNewVersion(current, "1.0")); // The program has been updated
    }
}
