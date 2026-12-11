package rush.hour;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;
import rush.hour.command.CleanCommand;
import rush.hour.command.Command;
import rush.hour.command.DefaultCommand;
import rush.hour.command.ExitCommand;
import rush.hour.command.HighScoreCommand;
import rush.hour.command.InputHandler;
import rush.hour.command.LoadCommand;
import rush.hour.command.MoveCommand;
import rush.hour.command.SaveCommand;
import rush.hour.event.ConsoleEventListener;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.model.Board;
import rush.hour.persistence.FileGameRepository;
import rush.hour.persistence.GameRepository;
import rush.hour.persistence.HighScoreRepository;
import rush.hour.persistence.SaveCleaner;
import rush.hour.persistence.SqliteHighScoreRepository;
import rush.hour.service.GameManager;

/**
 * Alkalmazas belepesi pontja.
 */
public final class Main {

    private Main() {
    }

    /**
     * Program inditasa.
     *
     * @param args parancssori argumentumok
     */
    public static void main(final String[] args) {
        GameManager gameManager = new GameManager();
        GameRepository repository = new FileGameRepository();
        HighScoreRepository highScoreRepository = new SqliteHighScoreRepository();
        SaveCleaner saveCleaner = new SaveCleaner();
        GameEventPublisher publisher = new GameEventPublisher();
        publisher.subscribe(new ConsoleEventListener());

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        String modeInput;
        while (true) {
            System.out.println("Valassz modot (1 = 1 jatekos, 2 = 2 jatekos, 3 = AI ellen):");
            modeInput = readLineSafe(scanner, "1").trim();
            if ("1".equals(modeInput) || "2".equals(modeInput) || "3".equals(modeInput)) {
                break;
            }
            System.out.println("Ervenytelen mod! Kerlek 1, 2 vagy 3-at adj meg.");
        }
        boolean twoPlayers = "2".equals(modeInput);
        boolean aiMode = "3".equals(modeInput);

        System.out.print("1. jatekos neve: ");
        String p1 = readLineSafe(scanner, "Jatekos1");
        String p2 = "";
        if (twoPlayers) {
            System.out.print("2. jatekos neve: ");
            p2 = readLineSafe(scanner, "Jatekos2");
        } else if (aiMode) {
            p2 = "AI";
        }
        gameManager.configurePlayers(twoPlayers, p1, p2);
        gameManager.setAiMode(aiMode);

        String mapResource = aiMode ? "/map_ai.txt" : "/map.txt";
        gameManager.loadInitialBoardFromResource(mapResource);
        Board board = gameManager.getBoard();
        board.setAiMode(aiMode);
        publisher.publish(new GameEvent(
                GameEventType.MAP_LOADED,
                "Palya betoltve (" + mapResource + ")."));

        AtomicBoolean running = new AtomicBoolean(true);
        List<Command> commands = new ArrayList<>();
        Game game = new Game(
                scanner,
                null,
                publisher,
                running::get,
                () -> System.out.println(gameManager.getBoard().render()));
        game.setBoard(board);
        game.setGameManager(gameManager);
        game.setAiMode(aiMode);

        commands.add(new MoveCommand(
                gameManager,
                publisher,
                () -> running.set(false),
                game,
                highScoreRepository));
        commands.add(new HighScoreCommand(highScoreRepository));
        commands.add(new CleanCommand(
                gameManager,
                saveCleaner,
                highScoreRepository,
                publisher));
        commands.add(new SaveCommand(gameManager, repository, publisher));
        commands.add(new LoadCommand(gameManager, repository, publisher));
        commands.add(new ExitCommand(() -> running.set(false)));
        commands.add(new DefaultCommand(publisher));

        InputHandler inputHandler = new InputHandler(commands);
        game.setInputHandler(inputHandler);

        game.start();
    }

    private static String readLineSafe(final Scanner scanner, final String fallback) {
        if (!scanner.hasNextLine()) {
            return fallback;
        }
        return scanner.nextLine();
    }
}