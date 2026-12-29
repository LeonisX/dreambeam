package md.leonis.dreambeam.view;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import md.leonis.dreambeam.model.SimpleListViewHandler;
import md.leonis.dreambeam.statik.Storage;
import md.leonis.dreambeam.utils.FileUtils;
import md.leonis.dreambeam.utils.JavaFxUtils;
import md.leonis.dreambeam.utils.StringUtils;
import md.leonis.dreambeam.utils.Utils;

import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static md.leonis.dreambeam.statik.Config.str;
import static md.leonis.dreambeam.statik.Config.strError;

public class BaseStageController implements Closeable {

    public Button closeButton;
    public ListView<String> gamesListView;
    public TextArea textArea;

    private String prevText = "";
    private int prevListIndex = -1; // Nothing is selected
    private List<String> list;
    private final List<String> hashes = new ArrayList<>();

    @FXML
    private void initialize() {
        JavaFxUtils.currentStage.setOnHiding(_ -> showText(""));

        gamesListView.setCellFactory(Utils::colorSimpleLines);
        //навигация набором букв
        var handler = new SimpleListViewHandler<>(gamesListView, null);
        gamesListView.setOnKeyPressed(handler::handle);

        MainStageController.loadTexts();

        initGames();
    }

    void initGames() {
        gamesListView.getSelectionModel().selectedItemProperty().addListener((_, _, newValue) -> showText(newValue));
        textArea.setDisable(true); // Until a game is selected
        showGames();
        gamesListView.getSelectionModel().selectFirst();
    }

    private void showText(String line) {
        boolean needToSave = !getTextAreaText().equals(prevText);
        prevText = getTextAreaText(); // The marks are changed while saving, this can call the method again
        saveText(needToSave);

        prevListIndex = gamesListView.getSelectionModel().getSelectedIndex();
        textArea.setDisable(line == null); // Nothing is selected, the text belongs to no game
        // Don't look at the mark: the line can be another title of the disk, which has just got the text
        if (line != null && !line.isEmpty() && hasText(hashes.get(prevListIndex))) {
            String hash = hashes.get(prevListIndex);
            textArea.setText(Storage.textMap.get(hash));
            prevText = Storage.textMap.get(hash);
        } else {
            textArea.clear();
            prevText = "";
        }
    }

    private String getTextAreaText() {
        return StringUtils.isBlank(textArea.getText()) ? "" : textArea.getText();
    }

    void saveText(boolean needToSave) {
        if (needToSave && prevListIndex >= 0) {
            String hash = hashes.get(prevListIndex);
            Path path = FileUtils.getTextFile(hash).normalize().toAbsolutePath();
            if (StringUtils.isNotBlank(textArea.getText())) {
                try {
                    Storage.textMap.put(hash, textArea.getText());
                    FileUtils.writeToRussianFile(path, textArea.getText());
                } catch (IOException e) {
                    JavaFxUtils.showAlert(strError(), String.format(str("base.error.save.text"), path), e.getClass().getSimpleName() + ": " + e.getMessage(), Alert.AlertType.ERROR);
                }
            } else {
                Storage.textMap.remove(hash);
                FileUtils.deleteSilently(path);
            }

            updateTextMarks(hash);
        }
    }

    // All titles of the disk have the same text
    private void updateTextMarks(String hash) {
        for (int i = 0; i < list.size(); i++) {
            if (hashes.get(i).equals(hash)) {
                String title = list.get(i).startsWith("+") ? list.get(i).substring(1) : list.get(i);
                list.set(i, hasText(hash) ? addTextMark(title) : title);
            }
        }
    }

    private void showGames() {
        textArea.clear();
        list = Storage.baseHashes.keySet().stream()
                .flatMap(hash -> Storage.getBaseTitles(hash).stream().map(title -> Map.entry(hash, title)))
                .sorted(Map.Entry.comparingByValue()).map(e -> {
                    hashes.add(e.getKey());
                    return addTextMark(e);
                }).collect(Collectors.toList());
        gamesListView.setItems(FXCollections.observableList(list));
    }

    private String addTextMark(Map.Entry<String, String> entry) {
        return hasText(entry.getKey()) ? addTextMark(entry.getValue()) : entry.getValue();
    }

    private String addTextMark(String value) {
        return '+' + value;
    }

    private boolean hasText(String hash) {
        return Storage.textMap.containsKey(hash);
    }

    public void closeButtonClick(ActionEvent actionEvent) {
        saveText(true);
        JavaFxUtils.closeStage(actionEvent);
    }

    @Override
    public void close() throws IOException {
    }
}
