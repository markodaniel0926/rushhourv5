package rush.hour.persistence;

import java.util.List;

/**
 * Gyozelmek es toplista perzisztencia interfesz.
 */
public interface HighScoreRepository {

    /**
     * Rogzit egy gyozelmet.
     *
     * @param playerName jatekos neve
     * @param mode jatekmod
     * @param moves a nyert jatszma lepesszama
     */
    void recordWin(String playerName, String mode, int moves);

    /**
     * Visszaadja a jatekosokat gyozelmek szama szerint rendezve.
     *
     * @param limit maximalis sorok szama
     * @return rendezett toplista
     */
    List<HighScoreEntry> getTopScores(int limit);

    /**
     * Visszaadja az adott jatekos es mod osszesitett gyozelmeinek szamat.
     *
     * @param playerName jatekos neve
     * @param mode jatekmod
     * @return gyozelmek szama
     */
    default int getWinCount(final String playerName, final String mode) {
        return 1;
    }

    /**
     * Torli az osszes mentett gyozelmi rekordot.
     */
    void clearScores();
}