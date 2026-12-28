package md.leonis.dreambeam.statik;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {

    private static final String SETTINGS = """
            Name=Leonis
            Locale=ru_RU
            UpdateNotification=true
            NotifiedVersion=2.2.0 Beta
            AlcoholPath=C\\:\\\\Alcohol\\\\AxCmd.exe
            AlcoholLetter=E
            """;

    @TempDir
    Path dir;

    private Path ini;
    private Locale oldLocale;

    @BeforeEach
    void setUp() {
        ini = dir.resolve("DreamBeam.ini");
        oldLocale = Config.locale;
        Config.properties.clear();
    }

    @AfterEach
    void tearDown() {
        Config.properties.clear();
        Config.locale = oldLocale;
        Config.user = Config.DEFAULT_USER;
        Config.admin = false;
    }

    @Test
    void adminSettingsAreSaved() throws IOException {
        Files.writeString(ini, SETTINGS + "Admin=true\n");
        Config.loadProperties(ini);
        assertTrue(Config.admin);

        Config.saveProperties(ini);

        checkSaved(true);
    }

    @Test
    void userSettingsAreSaved() throws IOException {
        Files.writeString(ini, SETTINGS);
        Config.loadProperties(ini);
        assertFalse(Config.admin);

        Config.saveProperties(ini);

        assertFalse(Files.readString(ini).contains("Admin"));
        checkSaved(false);
    }

    private void checkSaved(boolean admin) {
        Config.properties.clear();
        Config.user = null;
        Config.admin = !admin;
        Config.loadProperties(ini);

        assertEquals("Leonis", Config.user);
        assertEquals(admin, Config.admin);
        assertEquals(Locale.of("ru", "RU"), Config.locale);
        assertTrue(Config.updateNotification);
        assertEquals("2.2.0 Beta", Config.notifiedVersion);
        assertEquals("C:\\Alcohol\\AxCmd.exe", Config.alcoholPath);
        assertEquals("E", Config.alcoholDriveLetter);
    }

    @Test
    void fileIsNotTouchedWhenSaveFails() throws IOException {
        Files.writeString(ini, SETTINGS);
        Config.loadProperties(ini);
        Config.properties.put("Broken", 1); // Properties can store only strings

        assertThrows(ClassCastException.class, () -> Config.saveProperties(ini));

        assertEquals(SETTINGS, Files.readString(ini));
    }
}
