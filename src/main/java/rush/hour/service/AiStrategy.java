package rush.hour.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import rush.hour.model.Board;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;

/**
 * AI strategia: injektalhato Random-mal valaszt legalis lepest ('A' nelkul),
 * es celzottan a 'B' jarmu bal szeli kijutasara (col == 0) jatszik.
 */
public class AiStrategy implements PlayerStrategy {

    private record LegalMove(Vehicle vehicle, int delta, String direction, int weight) {
    }

    private static final int MAX_VEHICLE_ATTEMPTS = 64;

    private final Random random;
    private final MovementValidator validator;

    /**
     * Alapertelmezett konstruktor.
     */
    public AiStrategy() {
        this(new Random(), new MovementValidator());
    }

    /**
     * Injektalhato Random-mal letrehozott AI strategia.
     *
     * @param random veletlenszam-generator a determinisztikus teszteleshez
     */
    public AiStrategy(final Random random) {
        this(random, new MovementValidator());
    }

    /**
     * Teljes konstruktor.
     *
     * @param random veletlenszam-generator
     * @param validator lepesellenorzo
     */
    public AiStrategy(final Random random, final MovementValidator validator) {
        this.random = Objects.requireNonNull(random, "random must not be null");
        this.validator = Objects.requireNonNull(validator, "validator must not be null");
    }

    @Override
    public String executeTurn(final Board board, final GameManager gameManager) {
        if (board == null || gameManager == null) {
            return null;
        }

        // Ha a 'B' elott tiszta az ut a bal szelig (col == 0), azonnal menjunk ki egy lepesben
        Vehicle carB = board.findVehicleById("B");
        if (carB != null && carB.getOrientation() == Orientation.HORIZONTAL) {
            int stepsToLeftExit = carB.getCol();
            if (stepsToLeftExit > 0 && validator.isValidMove(board, carB, -stepsToLeftExit)) {
                if (gameManager.applyAiMove(carB, -stepsToLeftExit)) {
                    return "B left (" + stepsToLeftExit + ")";
                }
            }
        }

        List<Vehicle> candidates = new ArrayList<>();
        for (Vehicle v : board.getVehicles()) {
            if (!"A".equalsIgnoreCase(v.getId())) {
                candidates.add(v);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }

        for (int attempt = 0; attempt < MAX_VEHICLE_ATTEMPTS; attempt++) {
            Vehicle chosen = candidates.get(random.nextInt(candidates.size()));
            List<LegalMove> moves = collectWeightedMoves(board, chosen);
            if (!moves.isEmpty()) {
                LegalMove picked = pickWeightedMove(moves);
                if (gameManager.applyAiMove(picked.vehicle(), picked.delta())) {
                    return picked.vehicle().getId().toUpperCase()
                            + " " + picked.direction() + " (" + Math.abs(picked.delta()) + ")";
                }
            }
        }

        List<LegalMove> fallbackMoves = new ArrayList<>();
        for (Vehicle v : candidates) {
            fallbackMoves.addAll(collectWeightedMoves(board, v));
        }
        if (fallbackMoves.isEmpty()) {
            return null;
        }
        LegalMove picked = pickWeightedMove(fallbackMoves);
        if (gameManager.applyAiMove(picked.vehicle(), picked.delta())) {
            return picked.vehicle().getId().toUpperCase()
                    + " " + picked.direction() + " (" + Math.abs(picked.delta()) + ")";
        }
        return null;
    }

    private LegalMove pickWeightedMove(final List<LegalMove> moves) {
        int totalWeight = 0;
        for (LegalMove m : moves) {
            totalWeight += Math.max(1, m.weight());
        }
        int roll = random.nextInt(totalWeight);
        int cumulative = 0;
        for (LegalMove m : moves) {
            cumulative += Math.max(1, m.weight());
            if (roll < cumulative) {
                return m;
            }
        }
        return moves.get(moves.size() - 1);
    }

    private List<LegalMove> collectWeightedMoves(final Board board, final Vehicle vehicle) {
        List<LegalMove> moves = new ArrayList<>();
        int maxSteps = Board.SIZE - 1;
        for (int steps = 1; steps <= maxSteps; steps++) {
            if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
                if (validator.isValidMove(board, vehicle, steps)) {
                    moves.add(new LegalMove(vehicle, steps, "right",
                            computeWeight(vehicle, steps)));
                }
                if (validator.isValidMove(board, vehicle, -steps)) {
                    moves.add(new LegalMove(vehicle, -steps, "left",
                            computeWeight(vehicle, -steps)));
                }
            } else {
                if (validator.isValidMove(board, vehicle, steps)) {
                    moves.add(new LegalMove(vehicle, steps, "down",
                            computeWeight(vehicle, steps)));
                }
                if (validator.isValidMove(board, vehicle, -steps)) {
                    moves.add(new LegalMove(vehicle, -steps, "up",
                            computeWeight(vehicle, -steps)));
                }
            }
        }
        return moves;
    }

    private int computeWeight(final Vehicle vehicle, final int delta) {
        int weight = 1;
        if ("B".equalsIgnoreCase(vehicle.getId()) && vehicle.getOrientation() == Orientation.HORIZONTAL) {
            if (delta < 0) {
                weight += 40;
            } else {
                weight = 1;
            }
        }
        if (blocksRowB(vehicle) && delta != 0) {
            weight += 12;
        }
        return weight;
    }

    private boolean blocksRowB(final Vehicle vehicle) {
        if ("B".equalsIgnoreCase(vehicle.getId())) {
            return false;
        }
        for (var pos : vehicle.getOccupiedPositions()) {
            if (pos.getRow() == Board.EXIT_ROW_B) {
                return true;
            }
        }
        return false;
    }
}