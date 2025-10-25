import javafx.application.Application;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.*;

@SuppressWarnings("deprecation")
public class CryptogramGUIView extends Application implements java.util.Observer {
    private CryptogramModel model;
    private CryptogramController controller;

    private GridPane board;
    private final List<TextField> cells = new ArrayList<>();
    private final List<Label> cipherLabels = new ArrayList<>();

    private TableView<FreqRow> freqTable;
    private CheckBox freqToggle;
    private Button newBtn, hintBtn;

    @Override
    public void start(Stage stage) {
        this.model = new CryptogramModel();
        this.controller = new CryptogramController(model);
        this.model.addObserver(this);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(10));

        board = new GridPane();
        board.setHgap(6);
        board.setVgap(10);
        root.setCenter(board);

        VBox rightPanel = new VBox(10);
        rightPanel.setAlignment(Pos.TOP_CENTER);
        rightPanel.setPadding(new Insets(0,0,0,8));

        newBtn = new Button("New Puzzle");
        newBtn.setOnAction(e -> controller.newPuzzle());

        hintBtn = new Button("Hint");
        hintBtn.setOnAction(e -> controller.hint());

        freqToggle = new CheckBox("Show letter frequencies");
        freqToggle.selectedProperty().addListener((obs, was, is) -> updateFreqVisibility(is));

        freqTable = makeFreqTable();
        freqTable.setVisible(false);
        freqTable.setManaged(false);

        rightPanel.getChildren().addAll(newBtn, hintBtn, new Separator(), freqToggle, freqTable);
        root.setRight(rightPanel);

        Scene scene = new Scene(root, 1100, 600);
        stage.setTitle("Cryptogram");
        stage.setScene(scene);
        stage.show();

        rebuildBoardFull();
    }

    private TableView<FreqRow> makeFreqTable() {
        TableView<FreqRow> tv = new TableView<>();
        tv.setPrefHeight(400);
        TableColumn<FreqRow, String> colL = new TableColumn<>("Letter");
        TableColumn<FreqRow, Integer> colF = new TableColumn<>("Count");
        colL.setCellValueFactory(c -> c.getValue().letterProperty());
        colF.setCellValueFactory(c -> c.getValue().countProperty().asObject());
        tv.getColumns().addAll(colL, colF);
        refreshFreqTable();
        return tv;
    }

    private void updateFreqVisibility(boolean visible) {
        freqTable.setVisible(visible);
        freqTable.setManaged(visible);
        if (visible) refreshFreqTable();
    }

    private void refreshFreqTable() {
        if (freqTable == null) return;
        freqTable.getItems().clear();
        for (Map.Entry<Character,Integer> e : controller.frequencies().entrySet()) {
            if (e.getValue() > 0) freqTable.getItems().add(new FreqRow(e.getKey(), e.getValue()));
        }
    }

    private void rebuildBoardFull() {
        board.getChildren().clear();
        cells.clear();
        cipherLabels.clear();

        String cipher = controller.cipherQuote();
        int col = 0, row = 0;

        for (int i = 0; i < cipher.length(); i++) {
            if (col == CryptogramModel.MAX_COLS) { col = 0; row++; }

            char c = cipher.charAt(i);
            VBox cell = new VBox(4);
            cell.setAlignment(Pos.CENTER);

            TextField tf = new TextField();
            tf.setPrefColumnCount(1);
            tf.setAlignment(Pos.CENTER);
            tf.setMaxWidth(36);

            Label lbl = new Label(String.valueOf(c));
            lbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");

            if (!Character.isLetter(c)) {
                tf.setText(String.valueOf(c));
                tf.setDisable(true);
            } else {
                Character g = controller.getGuesses().get(c);
                if (g != null) tf.setText(String.valueOf(g));

                tf.addEventFilter(KeyEvent.KEY_TYPED, evt -> {
                    if (model.isLocked()) { evt.consume(); return; }
                    String ch = evt.getCharacter();
                    if (ch == null || ch.isEmpty()) { evt.consume(); return; }
                    char typed = ch.charAt(0);
                    // Backspace/Delete in typed stream
                    if (typed == '\b' || typed == '\u007F') {
                        controller.guess(c, null);
                        evt.consume();
                        return;
                    }
                    if (!Character.isLetter(typed)) { evt.consume(); return; }
                    controller.guess(c, Character.toUpperCase(typed));
                    evt.consume(); // eat so the TextField doesn’t also insert
                });
            }

            cell.getChildren().addAll(tf, lbl);
            board.add(cell, col, row);
            GridPane.setHalignment(cell, HPos.CENTER);

            cells.add(tf);
            cipherLabels.add(lbl);

            col++;
        }

        refreshFreqTable();
    }

    @Override
    public void update(java.util.Observable o, Object arg) {
        if (arg == null) { // full rebuild
            rebuildBoardFull();
            return;
        }
        if (arg instanceof CryptogramModel.WinUpdate) {
            lockInputs(true);
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("You Win!");
            a.setHeaderText("Solved!");
            a.setContentText("Quote:\n\n" + controller.plainQuote());
            a.initOwner(board.getScene().getWindow());
            a.showAndWait();
            return;
        }
        if (arg instanceof CryptogramModel.GuessUpdate) {
            CryptogramModel.GuessUpdate g = (CryptogramModel.GuessUpdate) arg;
            char targetCipher = g.cipher;
            Map<Character,Character> guesses = controller.getGuesses();
            Character now = guesses.get(targetCipher);
            String nowStr = now == null ? "" : String.valueOf(now);

            String cipher = controller.cipherQuote();
            for (int i = 0; i < cipher.length(); i++) {
                if (cipher.charAt(i) == targetCipher) {
                    TextField tf = cells.get(i);
                    if (!tf.isDisable()) tf.setText(nowStr);
                }
            }
        }
    }

    private void lockInputs(boolean lock) {
        for (TextField tf : cells) {
            if (!tf.isDisable()) tf.setEditable(!lock);
        }
    }

    // tiny bean for the frequency table
    public static class FreqRow {
        private final javafx.beans.property.SimpleStringProperty letter;
        private final javafx.beans.property.SimpleIntegerProperty count;
        public FreqRow(char letter, int count) {
            this.letter = new javafx.beans.property.SimpleStringProperty(String.valueOf(letter));
            this.count  = new javafx.beans.property.SimpleIntegerProperty(count);
        }
        public javafx.beans.property.SimpleStringProperty letterProperty() { return letter; }
        public javafx.beans.property.SimpleIntegerProperty countProperty()  { return count; }
    }
}
