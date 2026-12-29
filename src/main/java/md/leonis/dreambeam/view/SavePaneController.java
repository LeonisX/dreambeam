package md.leonis.dreambeam.view;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import md.leonis.dreambeam.model.DiskImage;
import md.leonis.dreambeam.statik.Config;
import md.leonis.dreambeam.statik.Storage;
import md.leonis.dreambeam.utils.FileUtils;
import md.leonis.dreambeam.utils.JavaFxUtils;
import md.leonis.dreambeam.utils.StringUtils;

import java.io.Closeable;
import java.io.IOException;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static md.leonis.dreambeam.statik.Config.str;
import static md.leonis.dreambeam.statik.Config.strError;

public class SavePaneController implements Closeable {

    public Button closeButton;
    public HBox okHBox;
    public HBox nokHBox;
    public Button saveButton;
    public TextField titleTextField;
    public Button runWizardButton;
    public Button findSimilarButton;
    public Label okLabel;
    public Label wrongTitleLabel;
    public TableView<Diff> similarTableView;
    public TableColumn<Diff, String> titleTableColumn;
    public TableColumn<Diff, Double> diffTableColumn;
    public TableColumn<Diff, String> sourceTableColumn;

    String name;
    private boolean recognized;

    @FXML
    private void initialize() {
        List<String> titles = Storage.getBaseTitles(Storage.diskImage.getCrc32());
        name = chooseTitle(titles, Storage.baseHashes.get(Storage.diskImage.getCrc32()), Storage.userHashes.get(Storage.diskImage.getCrc32()));
        recognized = (name != null);
        boolean recognizedUser = false;

        if (!recognized) {
            name = Storage.userHashes.get(Storage.diskImage.getCrc32());
            recognized = (name != null);
            recognizedUser = (name != null);
        }

        if (recognized) {
            titleTextField.setText(name);
        }

        if (recognizedUser) {
            JavaFxUtils.log(String.format("@%s %s %s", str("save.disk.recognized.as"), name, str("save.user.database")));
        } else if (recognized) {
            JavaFxUtils.log(String.format("@%s %s", str("save.disk.recognized.as"), String.join(" == ", titles)));
        } else {
            JavaFxUtils.log(String.format("#%s", str("save.unknown.disk")));
        }

        saveButton.setDisable(!recognized);
        nokHBox.setVisible(!recognized);
        okLabel.setText(recognizedUser ? str("save.user.disk.recognized") : str("save.base.disk.recognized"));
        okHBox.setVisible(recognized);

        initTitleField();
        initSimilarTable();

        if (titles.size() > 1) { // The user selects a title in the table
            okLabel.setText(str("save.several.titles"));
            showSimilar(titles.stream().map(t -> new Diff(Storage.diskImage.getCrc32(), t, 100, Source.BASE)).toList());
        }

        if (Storage.diskImage.isError()) {
            findSimilarButtonClick();
        }
    }

    // If the disk is already saved with one of its titles, it is better to keep this title
    static String chooseTitle(List<String> titles, String baseTitle, String userTitle) {
        return titles.contains(userTitle) ? userTitle : baseTitle;
    }

    // The title is a file name: Windows doesn't accept some characters, Java doesn't accept spaces at the end
    void initTitleField() {
        titleTextField.textProperty().addListener((_, _, newValue) -> {
            name = newValue == null ? "" : newValue.trim();
            boolean valid = FileUtils.isValidFileName(name);
            saveButton.setDisable(!valid);
            wrongTitleLabel.setVisible(!valid && !name.isEmpty());
        });
    }

    void initSimilarTable() {
        diffTableColumn.setSortType(TableColumn.SortType.DESCENDING); // The most similar images are first
        similarTableView.getSortOrder().add(diffTableColumn);
        similarTableView.getSelectionModel().selectedItemProperty().addListener((_, _, newValue) -> {
            if (newValue != null) { // null - the selection is cleared, for example by a new search. Keep the title
                titleTextField.setText(newValue.title);
            }
        });

        titleTableColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(cellData.getValue().title()));
        diffTableColumn.setCellValueFactory(cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue().diff())); // Number, to sort it properly
        diffTableColumn.setCellFactory(_ -> new TableCell<>() {
            @Override
            protected void updateItem(Double diff, boolean empty) {
                super.updateItem(diff, empty);
                setText(empty || diff == null ? null : String.format("%.2f%%", diff));
            }
        });
        sourceTableColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(cellData.getValue().source().equals(Source.BASE) ? str("save.source.base") : str("save.source.user")));
    }

    public void closeButtonClick() {
        JavaFxUtils.showPrimaryPanel();
    }

    public void saveButtonClick() {
        boolean existsInBase = FileUtils.exists(FileUtils.getBaseGamesFile(name));
        if (existsInBase && (!recognized || Config.admin && Storage.isOtherImageInBase(name))) {
            JavaFxUtils.showAlert(str("save.base.image.exists"), str("save.alt.version"), String.format("%s, %s (Alt)", str("save.for.example"), name), Alert.AlertType.WARNING);

        } else if (FileUtils.exists(FileUtils.getUserFile(name))) {
            var buttonType = JavaFxUtils.showConfirmation(str("save.user.image.exists"), str("save.overwrite"), name);
            if (buttonType.filter(ButtonType.OK::equals).isPresent()) {
                saveToBase();
                logSave();
                saveAndClose();
            }

        } else {
            saveToBase();
            logSave();
            saveAndClose();
        }
    }

    private void logSave() {
        JavaFxUtils.log(str("save.image.saved.log"));
        JavaFxUtils.log(Storage.HR);
    }

    private void saveToBase() {
        try {
            if (Config.admin) {
                Storage.saveUserFileToBase(name);
            }
        } catch (Exception e) {
            showFileAlert(e, name);
        }
    }

    private void saveAndClose() {
        try {
            Storage.saveUserFile(name);
            JavaFxUtils.showPrimaryPanel();
        } catch (Exception e) {
            showFileAlert(e, name);
        }
    }

    private void showFileAlert(Exception e, String name) {
        JavaFxUtils.showAlert(strError(), String.format("%s: %s", str("save.file.save.error"), name), e.getClass().getSimpleName() + ": " + e.getMessage(), Alert.AlertType.ERROR);
    }

    public void runWizardButtonClick() {
        Storage.wizardName = null;
        JavaFxUtils.showWizardWindow(this::applyWizardName);
    }

    private void applyWizardName() {
        String wizardName = Storage.takeWizardName();
        if (StringUtils.isNotBlank(wizardName)) { // Blank - the wizard is closed without the "Ready!" button
            titleTextField.setText(wizardName);
            JavaFxUtils.log(str("save.image.name.log"));
            JavaFxUtils.log(wizardName);
        }
    }

    public void findSimilarButtonClick() {
        List<Diff> diffList = calculateDiffPoints(Storage.baseFiles.values(), Storage.baseHashes, Source.BASE);
        diffList.addAll(calculateDiffPoints(Storage.userFiles.values().stream().filter(f -> !Storage.baseHashes.containsKey(f.getCrc32())).toList(), Storage.userHashes, Source.USER));

        showSimilar(diffList);

        if (diffList.isEmpty()) {
            JavaFxUtils.showAlert("", "Something unique...", "", Alert.AlertType.INFORMATION);
        }
    }

    void showSimilar(List<Diff> diffList) {
        SortedList<Diff> sortedData = new SortedList<>(FXCollections.observableList(diffList));
        sortedData.comparatorProperty().bind(similarTableView.comparatorProperty());
        similarTableView.setItems(sortedData);
    }

    public List<Diff> calculateDiffPoints(Collection<DiskImage> files, Map<String, String> hashes, Source source) {
        return files.parallelStream().map(diskImage ->
                new Diff(diskImage.getCrc32(), hashes.get(diskImage.getCrc32()), Storage.diskImage.calculateDiffPoints(Storage.diskImage, diskImage), source))
                .filter(r -> r.diff() > 0).sorted(Comparator.comparingDouble(Diff::diff).reversed()).collect(Collectors.toList());
    }

    @Override
    public void close() throws IOException {
    }

    public record Diff(String crc32, String title, double diff, Source source) {
    }

    public enum Source {
        BASE, USER
    }
}
