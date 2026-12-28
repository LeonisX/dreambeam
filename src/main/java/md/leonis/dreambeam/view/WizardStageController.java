package md.leonis.dreambeam.view;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import md.leonis.dreambeam.model.SimpleListViewHandler;
import md.leonis.dreambeam.statik.Storage;
import md.leonis.dreambeam.utils.JavaFxUtils;
import md.leonis.dreambeam.utils.StringUtils;
import md.leonis.dreambeam.utils.Utils;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static md.leonis.dreambeam.statik.Config.str;

public class WizardStageController implements Closeable {

    public ListView<String> gamesListView;
    public RadioButton rusRadioButton;
    public RadioButton japRadioButton;
    public RadioButton gerRadioButton;
    public RadioButton multiRadioButton;
    public RadioButton engRadioButton;
    public RadioButton freRadioButton;
    public RadioButton spaRadioButton;
    public RadioButton nonRusRadioButton;

    public TitledPane translatorTitledPane;
    public RadioButton kudosRadioButton;
    public RadioButton vectorRadioButton;
    public RadioButton rgrRadioButton;
    public RadioButton paradoxRadioButton;
    public RadioButton studiaMaxRadioButton;
    public RadioButton redStationRadioButton;
    public RadioButton pinachetRadioButton;
    public RadioButton unknownTranslatorRadioButton;
    public RadioButton otherTranslatorRadioButton;
    public TextField translatorTextField;

    public TitledPane regionTitledPane;
    public RadioButton palRadioButton;
    public RadioButton ntscuRadioButton;
    public RadioButton ntscjRadioButton;
    public RadioButton ntscPalRadioButton;
    public RadioButton unknownRegionRadioButton;
    public TextField regionTextField;
    public TextField publisherTextField;

    public Spinner<Integer> disksSpinner;
    public Label diskLabel;
    public Spinner<Integer> diskSpinner;
    public CheckBox homebrewCheckBox;
    public CheckBox gdiCheckBox;
    public CheckBox badDumpCheckBox;

    public TextField titleTextField;
    public TextField disksTextField;
    public TextField tagsTextField;
    public Button okButton;

    public ToggleGroup languageToggleGroup;
    public ToggleGroup translatorToggleGroup;
    public ToggleGroup regionToggleGroup;

    public SpinnerValueFactory<Integer> disksValueFactory = new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 16, 1);
    public SpinnerValueFactory<Integer> diskValueFactory = new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 16, 1);

    @FXML
    private void initialize() {
        rusRadioButton.setUserData("Rus");
        japRadioButton.setUserData("Jap");
        gerRadioButton.setUserData("Ger");
        multiRadioButton.setUserData("Multi");
        engRadioButton.setUserData("Eng");
        freRadioButton.setUserData("Fre");
        spaRadioButton.setUserData("Spa");
        nonRusRadioButton.setUserData("Non-Rus");

        kudosRadioButton.setUserData("Kudos");
        vectorRadioButton.setUserData("Vector");
        rgrRadioButton.setUserData("RGR");
        paradoxRadioButton.setUserData("Paradox");
        studiaMaxRadioButton.setUserData("Studia Max");
        redStationRadioButton.setUserData("Red Station");
        pinachetRadioButton.setUserData("Pinachet Game");
        unknownTranslatorRadioButton.setUserData("-");
        otherTranslatorRadioButton.setUserData("?");

        palRadioButton.setUserData("PAL-E");
        ntscuRadioButton.setUserData("NTSC-U");
        ntscjRadioButton.setUserData("NTSC-J");
        ntscPalRadioButton.setUserData("NTSC-U, PAL-E");
        unknownRegionRadioButton.setUserData("-");

        disksSpinner.setValueFactory(disksValueFactory);
        diskSpinner.setValueFactory(diskValueFactory);
        showDisks();

        //todo добавлять ещё свои свежие игры
        List<String> games = Utils.cleanAndSortGameNames(Storage.baseHashes.values());
        gamesListView.setItems(FXCollections.observableList(games));

        //todo было бы хорошо выводить предыдущие результаты
        languageToggleGroup.selectedToggleProperty().addListener((_, _, _) -> languageToggleGroupListen());
        translatorToggleGroup.selectedToggleProperty().addListener((_, _, _) -> updateTranslator());
        regionToggleGroup.selectedToggleProperty().addListener((_, _, _) -> updateRegion());

        homebrewCheckBox.selectedProperty().addListener((_, _, _) -> updateTags());
        gdiCheckBox.selectedProperty().addListener((_, _, _) -> updateTags());
        badDumpCheckBox.selectedProperty().addListener((_, _, _) -> updateTags());

        disksSpinner.valueProperty().addListener((_, _, _) -> updateDisks());
        diskSpinner.valueProperty().addListener((_, _, _) -> updateDisks());

        gamesListView.getSelectionModel().selectedItemProperty().addListener((_, _, _)
                -> titleTextField.setText(gamesListView.getSelectionModel().getSelectedItem()));

        //навигация набором букв
        var handler = new SimpleListViewHandler<>(gamesListView, null);
        gamesListView.setOnKeyPressed(handler::handle);

        // The wizard can be opened from the menu, when no disk is scanned yet
        badDumpCheckBox.setSelected(Storage.diskImage != null && Storage.diskImage.isError());

        translatorTextField.textProperty().addListener((_, _, _) -> updateTags());
        regionTextField.textProperty().addListener((_, _, _) -> updateTags());
        publisherTextField.textProperty().addListener((_, _, _) -> updateTags());

        languageToggleGroupListen();
    }

    private void languageToggleGroupListen() {
        translatorTitledPane.setVisible(isRussianRelease());
        translatorTitledPane.setText(str(nonRusRadioButton.isSelected() ? "wizard.studio.titled.pane" : "wizard.translator.titled.pane"));
        regionTitledPane.setVisible(!isRussianRelease());
        updateTags();
    }

    // Non-Rus is a disk released by a Russian studio without translation, often someone else's release with a new cover.
    // It is named like Rus: with a studio instead of a region and a publisher
    private boolean isRussianRelease() {
        return rusRadioButton.isSelected() || nonRusRadioButton.isSelected();
    }

    private void updateTranslator() {
        RadioButton translatorButton = (RadioButton) translatorToggleGroup.getSelectedToggle();
        if (!translatorButton.getUserData().equals("?")) {
            translatorTextField.setText(translatorButton.getUserData().toString());
        } else {
            translatorTextField.setText("");
        }

        updateTags();
    }

    private void updateRegion() {
        RadioButton regionButton = (RadioButton) regionToggleGroup.getSelectedToggle();
        regionTextField.setText(regionButton.getUserData().toString());

        updateTags();
    }

    private void updateTags() {
        List<String> tags = new ArrayList<>();
        RadioButton languageButton = (RadioButton) languageToggleGroup.getSelectedToggle();
        String language = languageButton.getUserData().toString();

        if (isRussianRelease()) {
            tags.add(language);
            tags.add(translatorTextField.getText());
        } else {
            tags.add(regionTextField.getText());
            tags.add(language);
            tags.add(publisherTextField.getText());
        }

        tags.addAll(getOtherTags(homebrewCheckBox.isSelected(), gdiCheckBox.isSelected(), badDumpCheckBox.isSelected()));

        tagsTextField.setText(formatTags(tags));
    }

    static List<String> getOtherTags(boolean homebrew, boolean gdi, boolean badDump) {
        List<String> tags = new ArrayList<>();

        if (homebrew) {
            tags.add("Homebrew");
        }

        if (gdi) {
            tags.add("GDI");
        }

        if (badDump) {
            tags.add("Bad");
        }

        return tags;
    }

    // Unknown translator, region or publisher is "(-)", as in the base
    static String formatTags(List<String> tags) {
        return tags.stream().map(t -> StringUtils.isBlank(t) ? "(-)" : "(" + t.trim() + ")").collect(Collectors.joining(" "));
    }

    private void updateDisks() {
        showDisks();

        disksTextField.setText(formatDisks(diskSpinner.getValue(), disksSpinner.getValue()));
    }

    // "Disc", not "Disk": all names in the base are written this way
    static String formatDisks(int disk, int disks) {
        return disks > 1 ? String.format("(Disc %s of %s)", disk, disks) : "";
    }

    private void showDisks() {
        diskLabel.setVisible(disksSpinner.getValue() > 1);
        diskSpinner.setVisible(disksSpinner.getValue() > 1);
    }

    public void okButtonClick(ActionEvent actionEvent) {
        Storage.wizardName = Stream.of(titleTextField, disksTextField, tagsTextField)
                .map(f -> f.getText().trim()).filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));
        close(actionEvent);
    }

    private void close(ActionEvent actionEvent) {
        JavaFxUtils.closeStage(actionEvent);
    }

    @Override
    public void close() throws IOException {
    }
}
