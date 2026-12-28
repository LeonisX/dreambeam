package md.leonis.dreambeam;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The executable file contains only the resources and the classes for reflection, which are listed in the settings
 * of gluonfx-maven-plugin. Something forgotten there is found only when a user opens the window.
 */
class NativeBuildTest {

    private static final Path RESOURCES = Path.of("src/main/resources");

    // These extensions are always included by the plugin
    private static final Pattern INCLUDED_FILES = Pattern.compile(".*\\.(fxml|css)");

    // These classes from our FXML files are always included by the plugin
    private static final Set<String> INCLUDED_CLASSES = Set.of(
            "javafx.geometry.Insets",
            "javafx.scene.control.Button",
            "javafx.scene.control.CheckBox",
            "javafx.scene.control.Label",
            "javafx.scene.control.ListView",
            "javafx.scene.control.TextArea",
            "javafx.scene.control.TextField",
            "javafx.scene.control.ToggleGroup",
            "javafx.scene.layout.BorderPane",
            "javafx.scene.layout.HBox",
            "javafx.scene.layout.StackPane",
            "javafx.scene.layout.VBox",
            "javafx.scene.text.Font"
    );

    private static Document pom;

    @BeforeAll
    static void readPom() throws Exception {
        pom = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(Path.of("pom.xml").toFile());
    }

    @Test
    void allResourcesAreListed() throws IOException {
        List<String> patterns = getList("resourcesList");
        List<String> files = resources().filter(f -> !INCLUDED_FILES.matcher(f).matches()).toList();

        assertEquals(List.of(), files.stream().filter(f -> patterns.stream().noneMatch(f::matches)).toList(), "Not listed");
        assertEquals(List.of(), patterns.stream().filter(p -> files.stream().noneMatch(f -> f.matches(p))).toList(), "Don't exist");
    }

    @Test
    void allClassesOfFxmlAreListed() throws IOException {
        Set<String> classes = new TreeSet<>();
        for (String fxml : resources().filter(f -> f.endsWith(".fxml")).toList()) {
            Pattern.compile("<\\?import ([\\w.]+)|fx:controller=\"([\\w.]+)\"").matcher(Files.readString(RESOURCES.resolve(fxml)))
                    .results().forEach(r -> classes.add(r.group(1) == null ? r.group(2) : r.group(1)));
        }

        classes.removeAll(INCLUDED_CLASSES);
        getList("reflectionList").forEach(classes::remove);

        assertEquals(Set.of(), classes);
    }

    @Test
    void allListedClassesExist() throws ClassNotFoundException {
        for (String name : getList("reflectionList")) {
            Class.forName(name, false, getClass().getClassLoader());
        }
    }

    private static Stream<String> resources() throws IOException {
        try (Stream<Path> files = Files.walk(RESOURCES)) {
            return files.filter(Files::isRegularFile).map(f -> RESOURCES.relativize(f).toString().replace('\\', '/')).toList().stream();
        }
    }

    private static List<String> getList(String tag) {
        var items = ((Element) pom.getElementsByTagName(tag).item(0)).getElementsByTagName("list");
        return IntStream.range(0, items.getLength()).mapToObj(i -> items.item(i).getTextContent().trim()).toList();
    }
}
