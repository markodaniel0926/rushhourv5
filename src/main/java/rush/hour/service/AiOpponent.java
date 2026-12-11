package rush.hour.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;

/**
 * Egyszeru AI ellenfel, amely az 'A' jarmuvet iranyitja, es a 'B' jarmuvet nem mozgatja.
 */
public class AiOpponent {

    private final GameManager gameManager;

    public AiOpponent(final GameManager gameManager) {
        this.gameManager = Objects.requireNonNull(
                gameManager, "gameManager must not be null");
    }

    /**
     * Vegrehajt egy ervenyes AI lepest, ha letezik ilyen.
     *
     * @return igaz, ha tortent lepes
     */
    public boolean performMove() {
        List<Vehicle> vehicles = gameManager.getBoard().getVehicles();

        Vehicle carA = gameManager.getBoard().findVehicleById("A");
        if (carA != null && tryMoveVehicle(carA, getPreferredDeltas(carA))) {
            return true;
        }

        List<Vehicle> others = new ArrayList<>();
        for (Vehicle v : vehicles) {
            if (!"A".equalsIgnoreCase(v.getId()) && !"B".equalsIgnoreCase(v.getId())) {
                others.add(v);
            }
        }
        for (Vehicle v : others) {
            if (tryMoveVehicle(v, getPreferredDeltas(v))) {
                return true;
            }
        }
        return false;
    }

    private int[] getPreferredDeltas(final Vehicle vehicle) {
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            return new int[] {1, -1};
        }
        return new int[] {1, -1};
    }

    private boolean tryMoveVehicle(final Vehicle vehicle, final int[] deltas) {
        for (int delta : deltas) {
            if (gameManager.applyMove(vehicle, delta)) {
                return true;
            }
        }
        return false;
    }
}