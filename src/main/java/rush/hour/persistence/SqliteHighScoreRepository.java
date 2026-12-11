package rush.hour.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * SQLite alapu gyozelmi elozmeny es toplista tarolo.
 */
public class SqliteHighScoreRepository implements HighScoreRepository {

    private static final String DEFAULT_JDBC_URL = "jdbc:sqlite:rushhour_scores.db";
    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS high_scores (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                player_name TEXT NOT NULL,
                mode TEXT NOT NULL,
                moves INTEGER NOT NULL,
                won_at TIMESTAMP NOT NULL
            )
            """;
    private static final String INSERT_WIN_SQL = """
            INSERT INTO high_scores (player_name, mode, moves, won_at)
            VALUES (?, ?, ?, ?)
            """;
    private static final String SELECT_RANKED_BY_WINS_SQL = """
            SELECT
                MAX(h.id) AS id,
                h.player_name,
                h.mode,
                MIN(h.moves) AS best_moves,
                MAX(h.won_at) AS last_won_at,
                COUNT(*) AS win_count
            FROM high_scores h
            GROUP BY h.player_name, h.mode
            ORDER BY win_count DESC, best_moves ASC, h.player_name ASC
            LIMIT ?
            """;
    private static final String SELECT_WIN_COUNT_SQL = """
            SELECT COUNT(*)
            FROM high_scores
            WHERE player_name = ? AND mode = ?
            """;
    private static final String CLEAR_SCORES_SQL = "DELETE FROM high_scores";

    private final String jdbcUrl;

    /**
     * Alapertelmezett SQLite fajlkapcsolat.
     */
    public SqliteHighScoreRepository() {
        this(DEFAULT_JDBC_URL);
    }

    /**
     * Egyedi JDBC URL (pl. tesztekhez jdbc:sqlite::memory:).
     *
     * @param jdbcUrl JDBC kapcsolati string
     */
    public SqliteHighScoreRepository(final String jdbcUrl) {
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl must not be null");
        initSchema();
    }

    private void initSchema() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute(CREATE_TABLE_SQL);
        } catch (SQLException e) {
            throw new IllegalStateException("Nem sikerult inicializalni az adatbazist", e);
        }
    }

    @Override
    public void recordWin(final String playerName, final String mode, final int moves) {
        String cleanName = (playerName == null || playerName.isBlank()) ? "Player" : playerName.trim();
        String cleanMode = (mode == null || mode.isBlank()) ? "1P" : mode.trim();
        int validMoves = Math.max(1, moves);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());

        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(INSERT_WIN_SQL)) {
            ps.setString(1, cleanName);
            ps.setString(2, cleanMode);
            ps.setInt(3, validMoves);
            ps.setTimestamp(4, now);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Nem sikerult menteni a gyozelmet", e);
        }
    }

    @Override
    public List<HighScoreEntry> getTopScores(final int limit) {
        int safeLimit = Math.max(1, limit);
        List<HighScoreEntry> result = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(SELECT_RANKED_BY_WINS_SQL)) {
            ps.setInt(1, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("last_won_at");
                    LocalDateTime wonAt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                    result.add(new HighScoreEntry(
                            rs.getInt("id"),
                            rs.getString("player_name"),
                            rs.getString("mode"),
                            rs.getInt("best_moves"),
                            wonAt));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Nem sikerult lekerdezni a toplistat", e);
        }
        return result;
    }

    @Override
    public int getWinCount(final String playerName, final String mode) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             PreparedStatement ps = conn.prepareStatement(SELECT_WIN_COUNT_SQL)) {
            ps.setString(1, playerName);
            ps.setString(2, mode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Nem sikerult lekerdezni a gyozelmek szamat", e);
        }
    }

    @Override
    public void clearScores() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(CLEAR_SCORES_SQL);
        } catch (SQLException e) {
            throw new IllegalStateException("Nem sikerult torolni a toplistat", e);
        }
    }
}