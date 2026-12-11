package rush.hour.command;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.persistence.GameSaveException;
import rush.hour.persistence.HighScoreRepository;
import rush.hour.persistence.SaveCleaner;
import rush.hour.persistence.SqliteHighScoreRepository;
import rush.hour.service.GameManager;

/**
 * Mentesek, logok es toplista torleset vegrehajto parancs (clean es clear).
 */
public class CleanCommand implements Command {

    private static final Pattern CLEAN_PATTERN =
            Pattern.compile("^clean(?:\\s+(\\S+))?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLEAR_PATTERN =
            Pattern.compile("^clear\\s+(save|saves|log|logs|highscore|highscores)$",
                    Pattern.CASE_INSENSITIVE);

    private final GameManager gameManager;
    private final SaveCleaner saveCleaner;
    private final HighScoreRepository highScoreRepository;
    private final GameEventPublisher eventPublisher;

    /**
     * Konstruktor alapertelmezett toplista taroloval.
     *
     * @param gameManager jatekkezelo
     * @param saveCleaner takarito komponens
     * @param eventPublisher esemenykuldo
     */
    public CleanCommand(
            final GameManager gameManager,
            final SaveCleaner saveCleaner,
            final GameEventPublisher eventPublisher) {
        this(gameManager, saveCleaner, new SqliteHighScoreRepository(), eventPublisher);
    }

    /**
     * Teljes konstruktor egyedi toplista taroloval.
     *
     * @param gameManager jatekkezelo
     * @param saveCleaner takarito komponens
     * @param highScoreRepository toplista tarolo
     * @param eventPublisher esemenykuldo
     */
    public CleanCommand(
            final GameManager gameManager,
            final SaveCleaner saveCleaner,
            final HighScoreRepository highScoreRepository,
            final GameEventPublisher eventPublisher) {
        this.gameManager = Objects.requireNonNull(
                gameManager, "gameManager must not be null");
        this.saveCleaner = Objects.requireNonNull(
                saveCleaner, "saveCleaner must not be null");
        this.highScoreRepository = Objects.requireNonNull(
                highScoreRepository, "highScoreRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "eventPublisher must not be null");
    }

    @Override
    public boolean canProcess(final String input) {
        if (input == null) {
            return false;
        }
        String trimmed = input.trim();
        return CLEAN_PATTERN.matcher(trimmed).matches()
                || CLEAR_PATTERN.matcher(trimmed).matches();
    }

    @Override
    public void process(final String input) {
        if (input == null) {
            return;
        }
        String trimmed = input.trim();
        Matcher clearMatcher = CLEAR_PATTERN.matcher(trimmed);
        if (clearMatcher.matches()) {
            handleClear(clearMatcher.group(1).toLowerCase(Locale.ROOT));
            return;
        }

        Matcher cleanMatcher = CLEAN_PATTERN.matcher(trimmed);
        if (!cleanMatcher.matches()) {
            return;
        }
        String arg = cleanMatcher.group(1);
        String target = (arg == null) ? "all" : arg.toLowerCase(Locale.ROOT);
        try {
            String summary = executeClean(target, arg);
            if (!"all".equals(target) && !"log".equals(target) && !"logs".equals(target)) {
                gameManager.log("Takaritas (" + target + "): " + summary);
            }
            eventPublisher.publish(new GameEvent(GameEventType.GAME_SAVED, summary));
        } catch (GameSaveException e) {
            gameManager.log("Takaritasi hiba (" + target + "): " + e.getMessage());
            eventPublisher.publish(new GameEvent(GameEventType.ERROR, e.getMessage()));
        }
    }

    private void handleClear(final String subCommand) {
        try {
            switch (subCommand) {
                case "save", "saves" -> {
                    int count = saveCleaner.deleteAllSaves();
                    String msg = "Torolt mentesek szama: " + count;
                    gameManager.log("Clear (" + subCommand + "): " + msg);
                    eventPublisher.publish(new GameEvent(GameEventType.GAME_SAVED, msg));
                }
                case "log", "logs" -> {
                    boolean removed = saveCleaner.deleteLog();
                    String msg = removed ? "log.txt torolve." : "Nem volt torolheto log.txt.";
                    eventPublisher.publish(new GameEvent(GameEventType.GAME_SAVED, msg));
                }
                case "highscore", "highscores" -> {
                    highScoreRepository.clearScores();
                    String msg = "Toplista torolve (ures).";
                    gameManager.log("Clear (" + subCommand + "): " + msg);
                    eventPublisher.publish(new GameEvent(GameEventType.GAME_SAVED, msg));
                }
                default -> {
                }
            }
        } catch (GameSaveException | IllegalStateException e) {
            gameManager.log("Clear hiba (" + subCommand + "): " + e.getMessage());
            eventPublisher.publish(new GameEvent(GameEventType.ERROR, e.getMessage()));
        }
    }

    private String executeClean(final String target, final String rawArg) {
        if ("all".equals(target)) {
            int count = saveCleaner.deleteAllSavesAndLog();
            return "Torolve (mentesek + log): " + count + " fajl";
        }
        if ("saves".equals(target) || "save".equals(target)) {
            int count = saveCleaner.deleteAllSaves();
            return "Torolt mentesek szama: " + count;
        }
        if ("log".equals(target) || "logs".equals(target)) {
            boolean removed = saveCleaner.deleteLog();
            return removed ? "log.txt torolve." : "Nem volt torolheto log.txt.";
        }
        int removed = saveCleaner.deleteSaveFile(rawArg);
        return removed > 0
                ? "Mentes torolve: " + rawArg
                : "Nem talalhato mentes: " + rawArg;
    }
}