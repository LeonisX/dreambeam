package md.leonis.dreambeam.utils;

import md.leonis.dreambeam.statik.Config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class FileUtils {

    public static final String resourcePath = "/fxml/";

    // Characters and device names forbidden in Windows, a dot at the end
    private static final Pattern WRONG_FILE_NAME = Pattern.compile(
            ".*[<>:\"/\\\\|?*\\p{Cntrl}].*|.*\\.|(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Charset WINDOWS_1251 = Charset.forName("windows-1251");

    public static Path getUserLogFile() {
        return getRootDir().resolve(Config.user + ".log");
    }

    // The user has a directory and a log file with this name
    public static boolean isValidUserName(String name) {
        if (!isValidFileName(name)) {
            return false;
        }
        name = name.trim();

        return !name.equalsIgnoreCase(getBaseDir().getFileName().toString())
                && !Files.isRegularFile(getRootDir().resolve(name));
    }

    // Spaces at the beginning and at the end are not checked, they have to be removed before saving
    public static boolean isValidFileName(String name) {
        return !StringUtils.isBlank(name) && !WRONG_FILE_NAME.matcher(name.trim()).matches();
    }

    public static Path getUserFile(String fileName) {
        return getUserDir().resolve(fileName);
    }

    public static Path getUserDir() {
        return getRootDir().resolve(Config.user);
    }

    public static Path getConfigFile() {
        return getRootDir().resolve("DreamBeam.ini");
    }

    public static Path getTextFile(String fileName) {
        return getTextsDir().resolve(fileName);
    }

    public static Path getTextsDir() {
        return getBaseDir().resolve("txtz");
    }

    public static Path getBaseGamesDatFile() {
        return getBaseDir().resolve("games.dat");
    }

    public static Path getBaseGamesFile(String fileName) {
        return getBaseGamesDir().resolve(fileName);
    }

    public static Path getBaseGamesDir() {
        return getBaseDir().resolve("games");
    }

    public static Path getBaseDir() {
        return getRootDir().resolve("Base");
    }

    public static Path getRootDir() {
        return Path.of(".");
    }

    public static List<Path> listFiles(File folder) throws IOException {
        return listFiles(folder.toPath(), new ArrayList<>());
    }

    public static List<Path> listFiles(Path folder, List<Path> paths) throws IOException {
        try (Stream<Path> stream = Files.list(folder)) {
            Map<Boolean, List<Path>> files = stream.collect(Collectors.partitioningBy(Files::isDirectory));
            for (Path file : files.get(true)) {
                listFiles(file, paths);
            }
            // костыль конечно, но так считал код на Delphi :(
            paths.addAll(files.get(false));

            return paths;
        }
    }

    public static boolean exists(Path path) {
        return Files.exists(path);
    }

    /**
     * Some Kudos disks contain two files with almost the same name: "FILE1.CFG;1", hidden by Windows, and "FILE1.CFG  "
     * with two spaces at the end. Windows shows the second one, but removes the spaces when it is opened, and doesn't find it.
     * The disk is not broken: with the prefix \\?\ the name is used as is, and the file can be read.
     * Java doesn't accept such names, so the file is read by the command "copy" ("type" doesn't report read errors).
     */
    public static boolean isReadableByExactName(Path path) {
        if (!path.toString().endsWith(" ")) {
            return false;
        }
        try {
            return new ProcessBuilder("cmd", "/c", "copy", "/b", "\\\\?\\" + path.toAbsolutePath(), "NUL")
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start().waitFor() == 0;
        } catch (IOException _) {
            return false;
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static int getFilesCount(Path path) throws IOException {
        return getFilesList(path).size();
    }

    @SuppressWarnings("all")
    public static List<Path> getFilesList(Path path) throws IOException {
        try (Stream<Path> files = Files.list(path)) {
            return files.toList();
        }
    }

    public static List<String> readFromFile(Path path) throws IOException {
        //todo сконвертировать текста в юникод. то же касается и образов кстати, берзерк - есть русские пути
        return Files.readAllLines(path, WINDOWS_1251);
    }

    public static List<String> readFromRussianFile(Path path) throws IOException {
        //todo сконвертировать текста в юникод. то же касается и образов кстати, берзерк - есть русские пути
        return Files.readAllLines(path, WINDOWS_1251);
    }

    public static void writeToFile(Path path, List<String> lines) throws IOException {
        createDirectories(path.getParent());
        Files.write(path, toFileBytes(lines));
    }

    // The Delphi version is still in use and shares these files, so the bytes must be the same: windows-1251, CRLF.
    // Characters missing in windows-1251 become '?'.
    public static byte[] toFileBytes(List<String> lines) {
        return lines.stream().map(line -> line + "\r\n").collect(Collectors.joining()).getBytes(WINDOWS_1251);
    }

    public static void writeToRussianFile(Path path, String text) throws IOException {
        //todo сконвертировать текста в юникод.
        createDirectories(path.getParent());
        Files.writeString(path, text, WINDOWS_1251);
    }

    public static void renameFileSilently(Path source, Path target) {
        try {
            renameFile(source, target);
        } catch (IOException _) {
        }
    }

    public static void renameFile(Path source, Path target) throws IOException {
        // In Windows these paths are equal if only the letter case is different, and Files.move() does nothing
        if (source.equals(target)) {
            Path temp = source.resolveSibling(source.getFileName() + ".renaming");
            Files.move(source, temp);
            try {
                Files.move(temp, target);
            } catch (IOException e) {
                Files.move(temp, source);
                throw e;
            }
        } else {
            Files.move(source, target);
        }
    }

    public static void createDirectories(Path path) throws IOException {
        Files.createDirectories(path);
    }

    public static void deleteSilently(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException _) {
        }
    }
}
