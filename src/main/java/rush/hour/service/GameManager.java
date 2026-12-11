package rush.hour.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rush.hour.model.Board;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;

/**
 * Jatekallapot, palyabetoltes es logolas kezelese.
 */
public class GameManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameManager.class);
    private static final int MAX_BOARD_DIMENSION = 26;

    private Board board;
    private final MovementValidator validator;
    private boolean twoPlayerMode;
    private boolean aiMode;
    private int currentPlayer;
    private String player1Name;
    private String player2Name;
    private int moveCount;
    private int playerMoveCount;

    /**
     * Alapertelmezett konstruktor.
     */
    public GameManager() {
        this(new MovementValidator());
    }

    /**
     * Konstruktor egyedi validátorral (pl. Mockito tesztekhez).
     *
     * @param validator lepesvalidalo
     */
    public GameManager(final MovementValidator validator) {
        this.board = new Board();
        this.validator = validator != null ? validator : new MovementValidator();
        this.twoPlayerMode = false;
        this.aiMode = false;
        this.currentPlayer = 1;
        this.player1Name = "Player1";
        this.player2Name = "Player2";
        this.moveCount = 0;
        this.playerMoveCount = 0;
    }

    public Board getBoard() {
        return board;
    }

    public boolean isTwoPlayerMode() {
        return twoPlayerMode;
    }

    /**
     * Ketjatekos mod beallitasa.
     *
     * @param twoPlayerMode igaz, ha 2 jatekos mod aktiv
     */
    public void setTwoPlayerMode(final boolean twoPlayerMode) {
        this.twoPlayerMode = twoPlayerMode;
        if (twoPlayerMode) {
            this.aiMode = false;
        } else {
            this.currentPlayer = 1;
        }
        log("Mod beallitva: " + (twoPlayerMode ? "2 jatekos" : "1 jatekos"));
    }

    public boolean isAiMode() {
        return aiMode;
    }

    /**
     * AI ellenfeles mod beallitasa.
     *
     * @param aiMode igaz, ha AI elleni mod aktiv
     */
    public void setAiMode(final boolean aiMode) {
        this.aiMode = aiMode;
        if (aiMode) {
            this.twoPlayerMode = false;
        }
        log("AI mod beallitva: " + (aiMode ? "BE" : "KI"));
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public void setCurrentPlayer(final int currentPlayer) {
        this.currentPlayer = currentPlayer;
    }

    public String getPlayer1Name() {
        return player1Name;
    }

    public String getPlayer2Name() {
        return player2Name;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public int getPlayerMoveCount() {
        return playerMoveCount;
    }

    /**
     * Jatekosnevek beallitasa az aktualis modhoz.
     *
     * @param twoPlayers igaz, ha 2 jatekos mod
     * @param p1 elso jatekos neve
     * @param p2 masodik jatekos neve
     */
    public void configurePlayers(final boolean twoPlayers, final String p1, final String p2) {
        this.twoPlayerMode = twoPlayers;
        this.currentPlayer = 1;
        this.player1Name = sanitizeLabel(p1, "Jatekos1");
        if (twoPlayers) {
            this.aiMode = false;
            this.player2Name = sanitizeLabel(p2, "Jatekos2");
            log("2 jatekos mod inditva | P1: " + player1Name + " | P2: " + player2Name);
        } else if (aiMode) {
            this.player2Name = sanitizeLabel(p2, "AI");
            log("AI mod inditva | Jatekos: " + player1Name + " | AI: " + player2Name);
        } else {
            this.player2Name = "";
            log("1 jatekos mod inditva | Jatekos: " + player1Name);
        }
    }

    /**
     * Aktualis jatekos kijelzett neve.
     *
     * @return az aktiv jatekos neve
     */
    public String getCurrentPlayerName() {
        if ((!twoPlayerMode && !aiMode) || currentPlayer == 1) {
            return player1Name;
        }
        return player2Name;
    }

    /**
     * Modhoz es jatekosnev(ek)hez kotott mentesi fajlnev.
     *
     * @return a generalt mentesi fajlnev
     */
    public String buildSaveFileName() {
        String n1 = sanitizeFilePart(player1Name, "jatekos1");
        if (twoPlayerMode) {
            String n2 = sanitizeFilePart(player2Name, "jatekos2");
            return "save_2p_" + n1 + "_" + n2 + ".txt";
        }
        if (aiMode) {
            return "save_ai_" + n1 + ".txt";
        }
        return "save_1p_" + n1 + ".txt";
    }

    /**
     * Palya betoltese classpath resource-bol. Hianyzo vagy hibas fajl eseten
     * alapertelmezett palyara esik vissza, nem okoz crasht.
     *
     * @param resourcePath az eroforras utvonala
     */
    public void loadInitialBoardFromResource(final String resourcePath) {
        this.moveCount = 0;
        this.playerMoveCount = 0;
        this.currentPlayer = 1;

        if (resourcePath == null || resourcePath.isBlank()) {
            this.board = createFallbackBoard();
            log("Hianyzo palyautvonal, alapertelmezett palya betoltve.");
            return;
        }

        InputStream in = GameManager.class.getResourceAsStream(resourcePath);
        if (in == null) {
            this.board = createFallbackBoard();
            log("Nem talalhato eroforras (" + resourcePath
                    + "), alapertelmezett palya betoltve.");
            return;
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    lines.add(trimmed);
                }
            }
        } catch (IOException e) {
            this.board = createFallbackBoard();
            log("Hiba a palya olvasasa kozben (" + resourcePath
                    + "), alapertelmezett palya betoltve: " + e.getMessage());
            return;
        }

        try {
            Board parsed = parseBoardLines(lines);
            if (parsed.getVehicles().isEmpty()) {
                this.board = createFallbackBoard();
                log("Ures vagy hibas palyafajl (" + resourcePath
                        + "), alapertelmezett palya betoltve.");
            } else {
                this.board = parsed;
                log("Palya betoltve: " + resourcePath + " (" + board.getRows() + "x"
                        + board.getCols() + ", jarmuvek: " + board.getVehicles().size() + ")");
            }
        } catch (RuntimeException e) {
            this.board = createFallbackBoard();
            log("Hibasan formazott palyafajl (" + resourcePath
                    + "), alapertelmezett palya betoltve: " + e.getMessage());
        }
    }

    private Board createFallbackBoard() {
        Board fallback = new Board(Board.DEFAULT_ROWS, Board.DEFAULT_COLS);
        fallback.addVehicle(new Vehicle("X", Board.EXIT_ROW, 1, 2, Orientation.HORIZONTAL));
        return fallback;
    }

    private Board parseBoardLines(final List<String> lines) {
        int rows = Board.DEFAULT_ROWS;
        int cols = Board.DEFAULT_COLS;
        int startIndex = 0;

        if (!lines.isEmpty()) {
            String first = lines.get(0).trim();
            if (first.toUpperCase(Locale.ROOT).startsWith("SIZE=")) {
                String[] dims = first.substring("SIZE=".length()).trim().split("[xX,;\\s]+");
                if (dims.length >= 2) {
                    rows = Integer.parseInt(dims[0].trim());
                    cols = Integer.parseInt(dims[1].trim());
                    startIndex = 1;
                }
            } else if (first.matches("^\\d+\\s*[xX,; ]\\s*\\d+$")) {
                String[] dims = first.split("[xX,;\\s]+");
                rows = Integer.parseInt(dims[0].trim());
                cols = Integer.parseInt(dims[1].trim());
                startIndex = 1;
            }
        }

        if (rows < 1 || cols < 1 || rows > MAX_BOARD_DIMENSION || cols > MAX_BOARD_DIMENSION) {
            throw new IllegalArgumentException("Ervenytelen tabkameret: " + rows + "x" + cols);
        }

        Board newBoard = new Board(rows, cols);
        for (int i = startIndex; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(";");
            if (parts.length != 5) {
                continue;
            }
            String id = parts[0].trim();
            Orientation orientation = Orientation.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
            int row = Integer.parseInt(parts[2].trim());
            int col = Integer.parseInt(parts[3].trim());
            int rawLength = Integer.parseInt(parts[4].trim());

            int length = Math.max(1, rawLength);
            if (orientation == Orientation.HORIZONTAL) {
                length = Math.min(length, cols - col);
            } else {
                length = Math.min(length, rows - row);
            }
            if (row >= 0 && row < rows && col >= 0 && col < cols && length >= 1) {
                newBoard.addVehicle(new Vehicle(id, row, col, length, orientation));
            }
        }
        return newBoard;
    }

    /**
     * Jatekos lepese: ellenorzi, vegrehajtja es szamolja a jatekos lepeset.
     */
    public boolean applyMove(final Vehicle vehicle, final int delta) {
        return applyMoveInternal(vehicle, delta, true);
    }

    /**
     * AI lepese: ellenorzi es vegrehajtja, de nem szamolja bele a jatekos lepesszamaba.
     */
    public boolean applyAiMove(final Vehicle vehicle, final int delta) {
        return applyMoveInternal(vehicle, delta, false);
    }

    private boolean applyMoveInternal(
            final Vehicle vehicle,
            final int delta,
            final boolean countAsPlayerMove) {
        if (vehicle == null || !validator.isValidMove(board, vehicle, delta)) {
            log("Ervenytelen lepes | Jatekos: " + getCurrentPlayerName()
                    + " | Jarmu: " + (vehicle != null ? vehicle.getId() : "?")
                    + " | Lepes: " + delta);
            return false;
        }
        Vehicle movedVehicle = vehicle.movedBy(delta);
        board.replaceVehicle(vehicle, movedVehicle);

        moveCount++;
        if (countAsPlayerMove) {
            playerMoveCount++;
        }
        String actor = countAsPlayerMove ? getCurrentPlayerName() : "AI";
        String modeLabel = twoPlayerMode ? "2P" : (aiMode ? "AI" : "1P");
        log("Lepes | Mod: " + modeLabel
                + " | Jatekos: " + actor
                + " | Jarmu: " + movedVehicle.getId()
                + " | Delta: " + delta
                + " | Jatekos lepes: " + playerMoveCount);

        if (twoPlayerMode && !board.isSolved()) {
            currentPlayer = (currentPlayer == 1) ? 2 : 1;
        }
        return true;
    }

    /**
     * Aktualis jatekallas szoveges szerializalasa a perzisztencia reteghez.
     *
     * @return a szerializalt jatekallas
     */
    public String serializeState() {
        List<String> out = new ArrayList<>();
        String modeValue = twoPlayerMode ? "2P" : (aiMode ? "AI" : "1P");
        out.add("MODE=" + modeValue);
        out.add("CURRENT_PLAYER=" + currentPlayer);
        out.add("PLAYER1=" + player1Name);
        out.add("PLAYER2=" + player2Name);
        out.add("MOVES=" + playerMoveCount);
        for (Vehicle v : board.getVehicles()) {
            out.add("V;" + v.getId() + ";" + v.getOrientation().name()
                    + ";" + v.getRow() + ";" + v.getCol() + ";" + v.getLength());
        }
        return String.join(System.lineSeparator(), out) + System.lineSeparator();
    }

    /**
     * Szoveges mentesi tartalom visszatoltese a jatekallapotba.
     *
     * @param rawContent a beolvasott mentesi fajl tartalma
     */
    public void deserializeState(final String rawContent) {
        if (rawContent == null || rawContent.isBlank()) {
            throw new IllegalArgumentException("Ures mentesi tartalom.");
        }
        List<String> lines = Arrays.asList(rawContent.split("\\R"));
        String fileMode = null;
        int loadedCurrentPlayer = 1;
        String loadedP1 = "";
        String loadedP2 = "";
        int loadedMoves = 0;
        Board loadedBoard = new Board();

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("MODE=")) {
                fileMode = line.substring("MODE=".length()).trim();
            } else if (line.startsWith("CURRENT_PLAYER=")) {
                loadedCurrentPlayer = Integer.parseInt(
                        line.substring("CURRENT_PLAYER=".length()).trim());
            } else if (line.startsWith("PLAYER1=")) {
                loadedP1 = line.substring("PLAYER1=".length()).trim();
            } else if (line.startsWith("PLAYER2=")) {
                loadedP2 = line.substring("PLAYER2=".length()).trim();
            } else if (line.startsWith("MOVES=")) {
                loadedMoves = Integer.parseInt(line.substring("MOVES=".length()).trim());
            } else if (line.startsWith("V;")) {
                String[] parts = line.split(";");
                if (parts.length != 6) {
                    throw new IllegalArgumentException(
                            "Ervenytelen jarmusor a mentesben: " + line);
                }
                loadedBoard.addVehicle(new Vehicle(
                        parts[1].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),
                        Integer.parseInt(parts[5].trim()),
                        Orientation.valueOf(parts[2].trim().toUpperCase(Locale.ROOT))));
            }
        }

        if ("2P".equals(fileMode) && !twoPlayerMode) {
            throw new IllegalStateException(
                    "Ez egy 2 jatekos mentes, jelenlegi modban nem toltheto be!");
        }
        if ("1P".equals(fileMode) && (twoPlayerMode || aiMode)) {
            throw new IllegalStateException(
                    "Ez egy 1 jatekos mentes, jelenlegi modban nem toltheto be!");
        }
        if ("AI".equals(fileMode) && !aiMode) {
            throw new IllegalStateException(
                    "Ez egy AI modos mentes, jelenlegi modban nem toltheto be!");
        }

        this.board = loadedBoard;
        this.moveCount = loadedMoves;
        this.playerMoveCount = loadedMoves;
        this.currentPlayer = loadedCurrentPlayer;
        if (!loadedP1.isEmpty()) {
            this.player1Name = loadedP1;
        }
        if (("2P".equals(fileMode) || "AI".equals(fileMode)) && !loadedP2.isEmpty()) {
            this.player2Name = loadedP2;
        }
        String modeLabel = twoPlayerMode ? "2P" : (aiMode ? "AI" : "1P");
        log("Betoltes sikeres | Mod: " + modeLabel
                + " | Aktualis jatekos: " + getCurrentPlayerName());
    }

    /**
     * Esemeny naplozasa SLF4J/Logback-en keresztul.
     *
     * @param message a naplozando uzenet
     */
    public void log(final String message) {
        LOGGER.info(message);
    }

    private String sanitizeLabel(final String raw, final String fallback) {
        if (raw == null) {
            return fallback;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private String sanitizeFilePart(final String raw, final String fallback) {
        if (raw == null) {
            return fallback;
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return cleaned.isEmpty() ? fallback : cleaned;
    }
}