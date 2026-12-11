package rush.hour.service;

import rush.hour.model.Board;
import rush.hour.model.Orientation;
import rush.hour.model.Position;
import rush.hour.model.Vehicle;

/**
 * Jarmumozgasok szabalyossagat ellenorzo osztaly.
 */
public class MovementValidator {

    /**
     * Ellenorzi, hogy a jarmu elmozdithato-e a megadott lepesszammal.
     *
     * @param board jatektabla
     * @param vehicle mozgatando jarmu
     * @param steps lepesszam (pozitiv vagy negativ)
     * @return igaz, ha a lepes szabalyos
     */
    public boolean isValidMove(final Board board, final Vehicle vehicle, final int steps) {
        if (board == null || vehicle == null || steps == 0) {
            return false;
        }

        int deltaRow = 0;
        int deltaCol = 0;
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            deltaCol = steps;
        } else {
            deltaRow = steps;
        }

        int newRow = vehicle.getRow() + deltaRow;
        int newCol = vehicle.getCol() + deltaCol;
        int endRow = newRow + (vehicle.getOrientation() == Orientation.VERTICAL
                ? vehicle.getLength() - 1 : 0);
        int endCol = newCol + (vehicle.getOrientation() == Orientation.HORIZONTAL
                ? vehicle.getLength() - 1 : 0);

        if (newRow < 0 || newCol < 0 || endRow >= board.getRows() || endCol >= board.getCols()) {
            return false;
        }

        int stepDir = steps > 0 ? 1 : -1;
        for (int s = 1; s <= Math.abs(steps); s++) {
            int checkRow = vehicle.getRow()
                    + (vehicle.getOrientation() == Orientation.VERTICAL ? s * stepDir : 0);
            int checkCol = vehicle.getCol()
                    + (vehicle.getOrientation() == Orientation.HORIZONTAL ? s * stepDir : 0);

            int targetRow = checkRow + (vehicle.getOrientation() == Orientation.VERTICAL
                    ? (steps > 0 ? vehicle.getLength() - 1 : 0) : 0);
            int targetCol = checkCol + (vehicle.getOrientation() == Orientation.HORIZONTAL
                    ? (steps > 0 ? vehicle.getLength() - 1 : 0) : 0);

            Position checkPos = new Position(targetRow, targetCol);
            for (Vehicle other : board.getVehicles()) {
                if (other == vehicle) {
                    continue;
                }
                if (other.getOccupiedPositions().contains(checkPos)) {
                    return false;
                }
            }
        }
        return true;
    }
}