package rush.hour.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A palyan szereplo jarmuvek immutabilis reprezentacioja.
 */
public final class Vehicle {

    private final String id;
    private final int row;
    private final int col;
    private final int length;
    private final Orientation orientation;

    /**
     * Jarmu letrehozasa.
     */
    public Vehicle(
            final String id,
            final int row,
            final int col,
            final int length,
            final Orientation orientation) {
        this.id = Objects.requireNonNull(id, "id nem lehet null");
        this.row = row;
        this.col = col;
        this.length = length;
        this.orientation = Objects.requireNonNull(orientation, "orientation nem lehet null");
    }

    public String getId() {
        return id;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getLength() {
        return length;
    }

    public Orientation getOrientation() {
        return orientation;
    }

    /**
     * Uj Vehicle peldanyt ad vissza megadott sorral.
     *
     * @param newRow az uj sorindex
     * @return uj Vehicle peldany
     */
    public Vehicle withRow(final int newRow) {
        if (newRow == this.row) {
            return this;
        }
        return new Vehicle(this.id, newRow, this.col, this.length, this.orientation);
    }

    /**
     * Uj Vehicle peldanyt ad vissza megadott oszloppal.
     *
     * @param newCol az uj oszlopindex
     * @return uj Vehicle peldany
     */
    public Vehicle withCol(final int newCol) {
        if (newCol == this.col) {
            return this;
        }
        return new Vehicle(this.id, this.row, newCol, this.length, this.orientation);
    }

    /**
     * Uj Vehicle peldanyt ad vissza eltolt pozicioval.
     *
     * @param delta eltolas merteke
     * @return uj Vehicle peldany
     */
    public Vehicle movedBy(final int delta) {
        if (delta == 0) {
            return this;
        }
        if (this.orientation == Orientation.HORIZONTAL) {
            return withCol(this.col + delta);
        }
        return withRow(this.row + delta);
    }

    /**
     * A jarmu altal elfoglalt mezok listaja.
     */
    public List<Position> getOccupiedPositions() {
        List<Position> positions = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            if (orientation == Orientation.HORIZONTAL) {
                positions.add(new Position(row, col + i));
            } else {
                positions.add(new Position(row + i, col));
            }
        }
        return positions;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Vehicle other)) {
            return false;
        }
        return row == other.row
                && col == other.col
                && length == other.length
                && id.equals(other.id)
                && orientation == other.orientation;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, row, col, length, orientation);
    }

    @Override
    public String toString() {
        return "Vehicle{id='" + id + "', row=" + row + ", col=" + col
                + ", length=" + length + ", orientation=" + orientation + "}";
    }
}