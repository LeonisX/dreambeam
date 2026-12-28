package md.leonis.dreambeam.statik;

import md.leonis.dreambeam.MainApp;
import md.leonis.dreambeam.model.Version;
import md.leonis.dreambeam.utils.StringUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Properties;

public class VersionConfig {

    private static final String FILE_NAME = "version.properties";
    private static final String REMOTE = "https://raw.githubusercontent.com/LeonisX/dreambeam/refs/heads/main/src/main/resources/";

    private static String version;
    private static String date;
    private static String description; // todo short descr
    private static String remote;

    public static void load() {
        try (InputStream inputStream = MainApp.class.getResourceAsStream("/" + FILE_NAME)) {
            Properties properties = readProperties(inputStream);
            Version versionRecord = toVersion(properties);
            remote = properties.getProperty("remote", REMOTE);
            version = versionRecord.version();
            date = versionRecord.date();
            description = versionRecord.description();
        } catch (Exception _) {
        }
    }

    public static Version loadRemote() throws Exception {
        return loadRemote(getRemoteURL());
    }

    // Must not change the fields of this class: they describe the running program
    static Version loadRemote(URL url) throws Exception {
        try (InputStream inputStream = url.openStream()) {
            return toVersion(readProperties(inputStream));
        }
    }

    private static Properties readProperties(InputStream inputStream) throws Exception {
        Properties properties = new Properties();
        properties.load(inputStream);

        return properties;
    }

    private static Version toVersion(Properties properties) {
        return new Version(properties.getProperty("version", "@!#?@!"), properties.getProperty("date", ""), null);
    }

    // The user needs to know about every version only once, and doesn't need to know about the running one
    public static boolean isNewVersion(String remoteVersion, String notifiedVersion) {
        return !remoteVersion.equals(version) && !remoteVersion.equals(notifiedVersion);
    }

    public static String getVersion() {
        return version;
    }

    public static String getDate() {
        return date;
    }

    public static String getAboutDate() {
        return StringUtils.isBlank(date) ? date : String.format("(%s)", date);
    }

    public static String getDescription() {
        return description;
    }

    public static URL getRemoteURL() throws Exception {
        return URI.create(remote + FILE_NAME).toURL();
    }
}
