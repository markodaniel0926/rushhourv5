package rush.hour;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Scanner;
import java.util.function.BooleanSupplier;
import rush.hour.command.InputHandler;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.model.Board;
import rush.hour.service.AiStrategy;
import rush.hour.service.GameManager;
import rush.hour.service.PlayerStrategy;

/**
 * Interaktiv jatek-ciklus es AI ellenfel kezelese (ember celjarmu: A, AI celjarmu: B).
 */
public class Game {

    private final Scanner scanner;
    private InputHandler inputHandler;
    private final GameEventPublisher eventPublisher;
    private final BooleanSupplier runningSupplier;
    private final Runnable boardPrinter;
    private PlayerStrategy aiStrategy;
    private Board board;
    private GameManager gameManager;
    private boolean aiMode;
    private String lastAiMoveDescription;

    /**
     * Jatek peldany letrehozasa kozos Scannerrel es InputHandlerrel.
     *
     * @param scanner kozos bemeneti olvaso
     * @param inputHandler bemenetkezelo
     * @param eventPublisher esemenypublikalo
     * @param runningSupplier futasi allapot vizsgalo
     * @param boardPrinter tabla kirajzolo
     */
    public Game(
            final Scanner scanner,
            final InputHandler inputHandler,
            final GameEventPublisher eventPublisher,
            final BooleanSupplier runningSupplier,
            final Runnable boardPrinter) {
        this(scanner, inputHandler, eventPublisher, runningSupplier, boardPrinter, new AiStrategy());
    }

    /**
     * Jatek peldany letrehozasa kozos Scannerrel, InputHandlerrel es egyedi AI strategiaval.
     *
     * @param scanner kozos bemeneti olvaso
     * @param inputHandler bemenetkezelo
     * @param eventPublisher esemenypublikalo
     * @param runningSupplier futasi allapot vizsgalo
     * @param boardPrinter tabla kirajzolo
     * @param aiStrategy AI strategia
     */
    public Game(
            final Scanner scanner,
            final InputHandler inputHandler,
            final GameEventPublisher eventPublisher,
            final BooleanSupplier runningSupplier,
            final Runnable boardPrinter,
            final PlayerStrategy aiStrategy) {
        this.scanner = scanner != null
                ? scanner
                : new Scanner(System.in, StandardCharsets.UTF_8);
        this.inputHandler = inputHandler;
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "eventPublisher must not be null");
        this.runningSupplier = Objects.requireNonNull(
                runningSupplier, "runningSupplier must not be null");
        this.boardPrinter = boardPrinter;
        this.aiStrategy = Objects.requireNonNull(
                aiStrategy, "aiStrategy must not be null");
    }

    /**
     * Kompatibilitasi konstruktor InputHandlerrel (alapertelmezett Scannerrel).
     *
     * @param inputHandler bemenetkezelo
     * @param eventPublisher esemenypublikalo
     * @param runningSupplier futasi allapot vizsgalo
     * @param boardPrinter tabla kirajzolo
     */
    public Game(
            final InputHandler inputHandler,
            final GameEventPublisher eventPublisher,
            final BooleanSupplier runningSupplier,
            final Runnable boardPrinter) {
        this(null, inputHandler, eventPublisher, runningSupplier, boardPrinter, new AiStrategy());
    }

    public void setInputHandler(final InputHandler inputHandler) {
        this.inputHandler = inputHandler;
    }

    public void setAiStrategy(final PlayerStrategy aiStrategy) {
        this.aiStrategy = Objects.requireNonNull(aiStrategy, "aiStrategy must not be null");
    }

    public void setBoard(final Board board) {
        this.board = board;
    }

    public Board getBoard() {
        return board;
    }

    public void setGameManager(final GameManager gameManager) {
        this.gameManager = gameManager;
    }

    public void setAiMode(final boolean aiMode) {
        this.aiMode = aiMode;
    }

    public boolean isAiMode() {
        return aiMode;
    }

    public String getLastAiMoveDescription() {
        return lastAiMoveDescription;
    }

    /**
     * AI ellenfel lepese a kivalasztott strategia alapjan.
     *
     * @return igaz, ha tortent AI lepes
     */
    public boolean performAiMove() {
        lastAiMoveDescription = null;
        if (!aiMode) {
            return false;
        }
        Board targetBoard = gameManager != null ? gameManager.getBoard() : board;
        if (targetBoard == null || gameManager == null) {
            return false;
        }
        String desc = aiStrategy.executeTurn(targetBoard, gameManager);
        if (desc == null) {
            return false;
        }
        lastAiMoveDescription = desc;
        return true;
    }

    /**
     * Parancsok beolvasasa es feldolgozasa a jatek vegeig a kozos Scannerrel.
     */
    public void start() {
        System.out.println(
                "Rush Hour - Parancsok: move <A-Z> <up|down|left|right> [lepesszam]"
                        + " | save <fajl> | load <fajl> | highscore"
                        + " | clear save | clear log | clear highscore | clean | exit");
        if (boardPrinter != null) {
            boardPrinter.run();
        }
        try {
            while (runningSupplier.getAsBoolean()) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine();
                if (inputHandler != null) {
                    inputHandler.handleInput(line);
                }
                if (boardPrinter != null && runningSupplier.getAsBoolean()) {
                    boardPrinter.run();
                }
            }
        } catch (RuntimeException e) {
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    "Nem sikerult beolvasni a bemenetet: " + e.getMessage()));
        }
    }
}