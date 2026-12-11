package rush.hour.persistence;

import java.time.LocalDateTime;

/**
 * Egy nyertes eredmeny rekordja.
 *
 * @param id rekord azonosito
 * @param playerName nyertes jatekos neve
 * @param mode jatekmod (1P, 2P, AI)
 * @param moves a jatekos lepesszama
 * @param wonAt gyozelem idopontja
 */
public record HighScoreEntry(
        int id,
        String playerName,
        String mode,
        int moves,
        LocalDateTime wonAt) {
}