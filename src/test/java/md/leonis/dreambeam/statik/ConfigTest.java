package md.leonis.dreambeam.statik;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
        // As in a program that has just started
        VersionConfig.load();
        Config.notifiedVersion = null;
        Config.alcoholPath = null;
        Config.alcoholDriveLetter = null;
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
    void updateNotificationIsSwitchedOff() throws IOException {
        Files.writeString(ini, SETTINGS.replace("UpdateNotification=true", "UpdateNotification=false"));
        Config.loadProperties(ini);
        assertFalse(Config.updateNotification);
    }

    @Test
    void defaultsAreUsedWithoutFile() throws IOException {
        Config.loadProperties(ini);

        assertEquals(Config.DEFAULT_USER, Config.user);
        assertFalse(Config.admin);
        assertEquals(oldLocale, Config.locale);
        checkDefaults();

        // The first rename creates the file
        Config.setUser("Leonis");
        Config.saveProperties(ini);

        Config.properties.clear();
        Config.user = null;
        Config.loadProperties(ini);
        assertEquals("Leonis", Config.user);
        checkDefaults();
    }

    @Test
    void defaultsAreUsedWithoutLocale() throws IOException {
        for (String localeLine : List.of("", "Locale=\n", "Locale=ru\n")) {
            Config.properties.clear();
            Files.writeString(ini, "Name=Leonis\n" + localeLine);
            Config.loadProperties(ini);

            assertEquals("Leonis", Config.user);
            assertEquals(oldLocale, Config.locale);
            checkDefaults();
        }
    }

    private void checkDefaults() {
        assertTrue(Config.updateNotification);
        assertNotNull(Config.notifiedVersion);
        assertEquals(VersionConfig.getVersion(), Config.notifiedVersion);
        assertEquals("C:\\Program Files (x86)\\Alcohol Soft\\Alcohol 52\\AxCmd.exe", Config.alcoholPath);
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
