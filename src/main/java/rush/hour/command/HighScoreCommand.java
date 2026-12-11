package rush.hour.command;

import java.util.List;
import java.util.Objects;
import rush.hour.persistence.HighScoreEntry;
import rush.hour.persistence.HighScoreRepository;

/**
 * Toplista megjelenitese gyozelmek szama szerint rendezve.
 */
public class HighScoreCommand implements Command {

    private static final int DEFAULT_LIMIT = 10;

    private final HighScoreRepository repository;
    private final int limit;

    /**
     * Alapertelmezett konstruktor.
     *
     * @param repository toplista tarolo
     */
    public HighScoreCommand(final HighScoreRepository repository) {
        this(repository, DEFAULT_LIMIT);
    }

    /**
     * Konstruktor egyedi sorlimittel.
     *
     * @param repository toplista tarolo
     * @param limit maximalis megjelenitett sorok szama
     */
    public HighScoreCommand(final HighScoreRepository repository, final int limit) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.limit = Math.max(1, limit);
    }

    @Override
    public boolean canProcess(final String input) {
        if (input == null) {
            return false;
        }
        String trimmed = input.trim();
        return "highscore".equalsIgnoreCase(trimmed) || "highscores".equalsIgnoreCase(trimmed);
    }

    @Override
    public void process(final String input) {
        if (!canProcess(input)) {
            return;
        }
        List<HighScoreEntry> scores = repository.getTopScores(limit);
        if (scores.isEmpty()) {
            System.out.println("Meg nincs rogzitett gyozelmi eredmeny.");
            return;
        }
        System.out.println("--- Toplista (gyozelmek szerint) ---");
        int rank = 1;
        for (HighScoreEntry entry : scores) {
            int wins = repository.getWinCount(entry.playerName(), entry.mode());
            System.out.println(rank++ + ". " + entry.playerName()
                    + " [" + entry.mode() + "] - " + wins + " gyozelem"
                    + " (legjobb: " + entry.moves() + " lepes)");
        }
    }
}