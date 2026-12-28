package md.leonis.dreambeam.utils;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import md.leonis.dreambeam.MainApp;
import md.leonis.dreambeam.statik.Config;
import md.leonis.dreambeam.view.MainStageController;

import java.io.Closeable;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.Predicate;

import static md.leonis.dreambeam.statik.Config.str;

public class JavaFxUtils {

    private static BorderPane rootLayout;
    private static MainStageController controller;

    private static final int sceneWidth = 900;
    private static final int sceneHeight = 700;

    private static final List<Integer> dimensions = List.of(16, 20, 24, 32, 40, 48, 64, 128, 256);

    public static Closeable currentPaneController;

    public static Stage currentStage;

    @SuppressWarnings("all")
    public static void showMainPane(Stage primaryStage) {
        primaryStage.setTitle("DreamBeam");
        try {
            FXMLLoader loader = createLoader("MainStage.fxml");
            rootLayout = loader.load();
            controller = loader.getController();
            Scene scene = new Scene(rootLayout, sceneWidth, sceneHeight);
            scene.getStylesheets().add(MainApp.class.getResource("/css.css").toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.setOnHiding(_ -> {
                try {
                    controller.saveLogsAndClose();
                    currentPaneController.close();
                } catch (Exception _) {
                }
            });

            setIcons(primaryStage);
            showPrimaryPanel();

            primaryStage.show();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static FXMLLoader createLoader(String resource) {
        return new FXMLLoader(MainApp.class.getResource(FileUtils.resourcePath + resource), loadBundle());
    }

    private static ResourceBundle loadBundle() {
        return ResourceBundle.getBundle("languages", Config.locale);
    }

    public static void showPrimaryPanel() {
        showPane("PrimaryPane.fxml");
    }

    public static void showViewPanel() {
        showPane("ViewPane.fxml");
    }

    public static void showSavePanel() {
        showPane("SavePane.fxml");
    }

    @SuppressWarnings("all")
    public static void showPane(String resource) {
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = createLoader(resource);
                Region innerPane = loader.load();
                if (currentPaneController != null) {
                    currentPaneController.close(); // Stop background work of the previous pane
                }
                currentPaneController = loader.getController();
                //if (controller instanceof SubPane) ((SubPane) controller).init();
                ((BorderPane) rootLayout.getCenter()).setCenter(((BorderPane) innerPane).getCenter());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @SuppressWarnings("all")
    private static void setIcons(Stage stage) {
        try {
            dimensions.forEach(i -> stage.getIcons()
                    .add(new Image(MainApp.class.getResourceAsStream(String.format("/icons/icon%s.png", i)))));
        } catch (Exception _) {
        }
    }

    public static void showWizardWindow() {
        showWizardWindow(() -> {
        });
    }

    public static void showWizardWindow(Runnable onClosed) {
        showWindow("WizardStage.fxml", str("wizard.title"), 900, 600, onClosed);
    }

    public static void showCompareWindow() {
        showWindow("CompareStage.fxml", str("compare.title"), 900, 600);
    }

    public static void showStatsWindow() {
        showWindow("StatsStage.fxml", str("stats.title"), 900, 600);
    }

    public static void showBaseWindow() {
        showWindow("BaseStage.fxml", str("base.title"), 900, 600);
    }

    public static void showAuditWindow() {
        showWindow("AuditStage.fxml", str("audit.title"), 900, 600);
    }

    public static void showAboutWindow() {
        showWindow("AboutStage.fxml", str("about.title"), 320, 280);
    }

    public static void showSettingsWindow() {
        showWindow("SettingsStage.fxml", str("settings.title"), 320, 280);
    }

    public static void showBatchWindow() {
        showWindow("BatchStage.fxml", str("batch.title"), 900, 600);
    }

    public static void showWindow(String resource, String title, int width, int height) {
        showWindow(resource, title, width, height, () -> {
        });
    }

    @SuppressWarnings("all")
    public static void showWindow(String resource, String title, int width, int height, Runnable onClosed) {
        Platform.runLater(() -> {
            try {
                currentStage = new Stage();
                currentStage.setTitle(title);
                setIcons(currentStage);
                FXMLLoader loader = createLoader(resource);
                Parent root = loader.load();
                Scene scene = new Scene(root, width, height);
                scene.getStylesheets().add(MainApp.class.getResource("/css.css").toExternalForm());
                currentStage.setScene(scene);
                currentStage.setOnHidden(_ -> { // Any way of closing, the cross in the title too
                    if (loader.getController() instanceof Closeable windowController) {
                        closeSilently(windowController);
                    }
                    onClosed.run();
                });
                currentStage.showAndWait();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void closeSilently(Closeable closeable) {
        try {
            closeable.close();
        } catch (IOException _) {
        }
    }

    public static void showAlert(String title, String header, String text, Alert.AlertType alertType) {
        Platform.runLater(() -> {
            Alert alert = new Alert(alertType);
            alert.setTitle(title);
            alert.setHeaderText(header);

            //TextArea textArea = new TextArea(text);
            //textArea.setEditable(false);
            //textArea.setWrapText(true);

        /*textArea.setMinWidth(720);
        textArea.setMinHeight(600);
        textArea.setMaxWidth(Double.MAX_VALUE);
        textArea.setMaxHeight(Double.MAX_VALUE);*/

            //alert.getDialogPane().setContent(textArea);

            //alert.setResizable(true);
            alert.setContentText(text);
            //alert.setWidth(800);
            //alert.getDialogPane().setPrefSize(880, 320);
            //alert.getDialogPane().getChildren().stream().filter(node -> node instanceof Label).forEach(node -> ((Label) node).setMinHeight(Region.USE_PREF_SIZE));
            alert.showAndWait();
        });
    }

    public static void showAlert(String title, String header, Alert.AlertType alertType) {
        Platform.runLater(() -> {
            Alert alert = new Alert(alertType);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.showAndWait();
        });
    }

    public static Optional<ButtonType> showConfirmation(String title, String header, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(text);

        return alert.showAndWait();
    }

    public static Optional<String> showInputDialog(String title, String header, String content, Predicate<String> validator) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText(content);
        // Wrong text can't be entered, but the dialog can always be cancelled
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty().bind(
                Bindings.createBooleanBinding(() -> !validator.test(dialog.getEditor().getText()), dialog.getEditor().textProperty()));

        return dialog.showAndWait();
    }

    public static void closeStage(ActionEvent actionEvent) {
        Node source = (Node) actionEvent.getSource();
        Stage stage = (Stage) source.getScene().getWindow();
        stage.close();
    }

    public static void log(String message) {
        controller.log(message);
    }
}
