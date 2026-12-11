package rush.hour.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rush.hour.Game;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.model.Board;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;
import rush.hour.persistence.HighScoreEntry;
import rush.hour.persistence.HighScoreRepository;
import rush.hour.persistence.SqliteHighScoreRepository;
import rush.hour.service.GameManager;

/**
 * Jarmumozgatas parancs feldolgozasa.
 */
public class MoveCommand implements Command {

    private static final int TOP_LIMIT = 5;
    private static final Pattern MOVE_PATTERN = Pattern.compile(
            "^\\s*move\\s+([A-Za-z])\\s+(up|down|left|right)(?:\\s+(\\d+))?\\s*$",
            Pattern.CASE_INSENSITIVE);

    private final GameManager gameManager;
    private final GameEventPublisher eventPublisher;
    private final Runnable onWinAction;
    private final Game game;
    private final HighScoreRepository highScoreRepository;

    /**
     * Konstruktor Game es repository nelkul.
     *
     * @param gameManager jatekmenedzser
     * @param eventPublisher esemenypublikalo
     * @param onWinAction gyozelemkor futtatando muvelet
     */
    public MoveCommand(
            final GameManager gameManager,
            final GameEventPublisher eventPublisher,
            final Runnable onWinAction) {
        this(gameManager, eventPublisher, onWinAction, null, new SqliteHighScoreRepository());
    }

    /**
     * Konstruktor Game referenciaval.
     *
     * @param gameManager jatekmenedzser
     * @param eventPublisher esemenypublikalo
     * @param onWinAction gyozelemkor futtatando muvelet
     * @param game jatek peldany
     */
    public MoveCommand(
            final GameManager gameManager,
            final GameEventPublisher eventPublisher,
            final Runnable onWinAction,
            final Game game) {
        this(gameManager, eventPublisher, onWinAction, game, new SqliteHighScoreRepository());
    }

    /**
     * Teljes konstruktor egyedi repository-val.
     *
     * @param gameManager jatekmenedzser
     * @param eventPublisher esemenypublikalo
     * @param onWinAction gyozelemkor futtatando muvelet
     * @param game jatek peldany
     * @param highScoreRepository toplista tarolo
     */
    public MoveCommand(
            final GameManager gameManager,
            final GameEventPublisher eventPublisher,
            final Runnable onWinAction,
            final Game game,
            final HighScoreRepository highScoreRepository) {
        this.gameManager = Objects.requireNonNull(
                gameManager, "gameManager must not be null");
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "eventPublisher must not be null");
        this.onWinAction = onWinAction;
        this.game = game;
        this.highScoreRepository = Objects.requireNonNull(
                highScoreRepository, "highScoreRepository must not be null");
    }

    @Override
    public boolean canProcess(final String input) {
        return input != null && MOVE_PATTERN.matcher(input).matches();
    }

    @Override
    public void process(final String input) {
        if (input == null) {
            return;
        }
        Matcher matcher = MOVE_PATTERN.matcher(input.trim());
        if (!matcher.matches()) {
            return;
        }
        String vehicleId = matcher.group(1).toUpperCase(Locale.ROOT);
        String direction = matcher.group(2).toLowerCase(Locale.ROOT);
        int steps = matcher.group(3) != null ? Integer.parseInt(matcher.group(3)) : 1;

        Board board = gameManager.getBoard();
        boolean isAi = gameManager.isAiMode()
                || board.isAiMode()
                || (game != null && game.isAiMode());

        if (isAi && "B".equals(vehicleId)) {
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    "AI modban a B jarmu az AI celjarmuve, azzal nem lephetsz!"));
            return;
        }

        Vehicle vehicle = board.findVehicleById(vehicleId);
        if (vehicle == null) {
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    "Nem letezo jarmu: " + vehicleId));
            return;
        }

        int delta = toDelta(vehicle.getOrientation(), direction, steps);
        if (delta == 0) {
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    "Ervenytelen irany (" + direction + ") a "
                            + vehicle.getOrientation() + " jarmuhoz: " + vehicleId));
            return;
        }

        boolean moved = gameManager.applyMove(vehicle, delta);
        if (!moved) {
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    "Ervenytelen lepes: " + vehicleId + " " + direction + " (" + steps + ")"));
            return;
        }

        eventPublisher.publish(new GameEvent(
                GameEventType.MOVE_MADE,
                "Lepes: " + vehicleId + " " + direction + " (" + steps + ")"));

        if (checkAndHandleWin()) {
            return;
        }

        if (isAi && game != null) {
            if (game.performAiMove()) {
                String aiDesc = game.getLastAiMoveDescription() != null
                        ? game.getLastAiMoveDescription()
                        : "AI lepes";
                eventPublisher.publish(new GameEvent(
                        GameEventType.MOVE_MADE,
                        "AI lepett: " + aiDesc));
                checkAndHandleWin();
            } else {
                eventPublisher.publish(new GameEvent(
                        GameEventType.MOVE_MADE,
                        "AI nem tudott lepni."));
            }
        }
    }

    private boolean checkAndHandleWin() {
        Board board = gameManager.getBoard();
        boolean isAi = gameManager.isAiMode()
                || board.isAiMode()
                || (game != null && game.isAiMode());
        boolean aiWon = isAi && board.isAiWon();
        boolean playerWonAi = isAi && board.isPlayerWonAiMode();
        boolean solved = board.isSolved() || aiWon || playerWonAi;
        if (!solved) {
            return false;
        }

        int steps = gameManager.getPlayerMoveCount();
        String winMessage;
        if (isAi) {
            if (aiWon) {
                winMessage = "Az AI nyert! A B jarmu kijutott "
                        + steps + " lepesbol!";
                highScoreRepository.recordWin("AI", "AI", steps);
            } else {
                winMessage = "Gratulalunk! Kijutottal az A jarmuvel "
                        + steps + " lepesbol!";
                highScoreRepository.recordWin(gameManager.getPlayer1Name(), "AI", steps);
            }
        } else if (gameManager.isTwoPlayerMode()) {
            String winner = gameManager.getCurrentPlayerName();
            winMessage = "Gratulalunk " + winner + "! Az X jarmu kijutott "
                    + steps + " lepesbol!";
            highScoreRepository.recordWin(winner, "2P", steps);
        } else {
            winMessage = "Gratulalunk! Az X jarmu kijutott "
                    + steps + " lepesbol!";
            highScoreRepository.recordWin(gameManager.getPlayer1Name(), "1P", steps);
        }

        eventPublisher.publish(new GameEvent(
                GameEventType.GAME_OVER,
                winMessage));
        printTopScores();
        if (onWinAction != null) {
            onWinAction.run();
        }
        return true;
    }

    private void printTopScores() {
        List<HighScoreEntry> top = highScoreRepository.getTopScores(TOP_LIMIT);
        if (top.isEmpty()) {
            return;
        }
        System.out.println("--- Toplista (gyozelmek szerint) ---");
        int rank = 1;
        for (HighScoreEntry entry : top) {
            int wins = highScoreRepository.getWinCount(entry.playerName(), entry.mode());
            System.out.println(rank++ + ". " + entry.playerName()
                    + " [" + entry.mode() + "] - " + wins + " gyozelem"
                    + " (legjobb: " + entry.moves() + " lepes)");
        }
    }

    private int toDelta(final Orientation orientation, final String direction, final int steps) {
        if (orientation == Orientation.HORIZONTAL) {
            if ("right".equals(direction)) {
                return steps;
            }
            if ("left".equals(direction)) {
                return -steps;
            }
            return 0;
        }
        if ("down".equals(direction)) {
            return steps;
        }
        if ("up".equals(direction)) {
            return -steps;
        }
        return 0;
    }
}