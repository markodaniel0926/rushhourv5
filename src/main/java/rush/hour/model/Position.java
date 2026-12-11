package rush.hour.model;

import java.util.Objects;

/**
 * Racsbeli koordinata (sor es oszlop).
 */
public final class Position {
    private final int row;
    private final int col;

    /**
     * Pozicio letrehozasa.
     *
     * @param row sor index
     * @param col oszlop index
     */
    public Position(final int row, final int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Position other)) {
            return false;
        }
        return row == other.row && col == other.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return "Position{row=" + row + ", col=" + col + "}";
    }
}