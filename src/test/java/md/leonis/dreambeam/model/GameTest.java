package md.leonis.dreambeam.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameTest {

    @Test
    void parseLine() {
        check("movies\\movie.res [696724 bytes] - 98F6B2D7", new FileRecord("movies\\movie.res", 696724, "98F6B2D7", false));
        check("movies\\tennis.sfd [53248000 bytes] - Error!!!", new FileRecord("movies\\tennis.sfd", 53248000, FileRecord.ERROR, true));
        check("movie.res [0 bytes] - 00000000", new FileRecord("movie.res", 0, "00000000", false));
    }

    // Real lines from "2-in-1 Raptors! Quake, Heavy Metal - Geomatrix (Rus) (Kudos) [!]"
    @Test
    void parseLineKeepsTrailingSpacesInTitle() {
        check("file1.cfg [1775 bytes] - AD41CB00", new FileRecord("file1.cfg", 1775, "AD41CB00", false));
        check("file1.cfg   [1775 bytes] - AD41CB00", new FileRecord("file1.cfg  ", 1775, "AD41CB00", false));
    }

    private void check(String line, FileRecord expected) {
        FileRecord actual = FileRecord.parseLine(line);
        assertEquals(expected, actual);
        assertEquals(line, actual.formatRecord());
    }
}
