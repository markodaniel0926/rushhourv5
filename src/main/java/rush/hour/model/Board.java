package rush.hour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Rush Hour jataktabla, amelynek jarmuvei a palyafajlbol kerulnek betoltesre.
 */
public class Board {

    public static final int DEFAULT_ROWS = 6;
    public static final int DEFAULT_COLS = 6;
    public static final int SIZE = 6;
    public static final int EXIT_ROW = 2;
    public static final int EXIT_ROW_A = 2;
    public static final int EXIT_ROW_B = 4;

    private final int rows;
    private final int cols;
    private final List<Vehicle> vehicles;
    private boolean aiMode;

    /**
     * Ures 6x6-os jataktabla letrehozasa.
     */
    public Board() {
        this(DEFAULT_ROWS, DEFAULT_COLS);
    }

    /**
     * Ures NxM-es jataktabla letrehozasa.
     *
     * @param rows sorok szama (N)
     * @param cols oszlopok szama (M)
     */
    public Board(final int rows, final int cols) {
        if (rows < 1 || cols < 1) {
            throw new IllegalArgumentException("A tabla meretenek legalabb 1x1-esnek kell lennie.");
        }
        this.rows = rows;
        this.cols = cols;
        this.vehicles = new ArrayList<>();
        this.aiMode = false;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public boolean isAiMode() {
        return aiMode;
    }

    public void setAiMode(final boolean aiMode) {
        this.aiMode = aiMode;
    }

    /**
     * Jarmu hozzaadasa a tablahoz.
     *
     * @param vehicle hozzaadando jarmu
     */
    public void addVehicle(final Vehicle vehicle) {
        if (vehicle != null) {
            vehicles.add(vehicle);
        }
    }

    /**
     * Lecserel egy meglevo jarmuvet egy uj (pl. mozgatott) Vehicle peldanyra.
     *
     * @param currentVehicle a tablan levo jelenlegi jarmu
     * @param updatedVehicle az uj jarmuallapot
     * @return igaz, ha a csere sikeres volt
     */
    public boolean replaceVehicle(final Vehicle currentVehicle, final Vehicle updatedVehicle) {
        if (currentVehicle == null || updatedVehicle == null) {
            return false;
        }
        for (int i = 0; i < vehicles.size(); i++) {
            if (vehicles.get(i) == currentVehicle || vehicles.get(i).equals(currentVehicle)) {
                vehicles.set(i, updatedVehicle);
                return true;
            }
        }
        return false;
    }

    /**
     * A tablan levo jarmuvek nem modolithato listaja.
     *
     * @return jarmuvek listaja
     */
    public List<Vehicle> getVehicles() {
        return Collections.unmodifiableList(vehicles);
    }

    /**
     * Jarmu keresese azonosito alapjan.
     *
     * @param id jarmu azonosito
     * @return megtalalt jarmu vagy null
     */
    public Vehicle findVehicleById(final String id) {
        if (id == null) {
            return null;
        }
        for (Vehicle v : vehicles) {
            if (v.getId().equalsIgnoreCase(id)) {
                return v;
            }
        }
        return null;
    }

    /**
     * Megadja, hogy a megadott mezot foglalja-e barmelyik jarmu.
     *
     * @param row sorindex (0-alapu)
     * @param col oszlopindex (0-alapu)
     * @return igaz, ha foglalt
     */
    public boolean isOccupied(final int row, final int col) {
        return getVehicleAt(row, col) != null;
    }

    /**
     * Megadja, hogy a megadott mezot foglalja-e barmelyik jarmu, kiveve a megadott jarmuvet.
     *
     * @param row sorindex (0-alapu)
     * @param col oszlopindex (0-alapu)
     * @param excluded kihagyando jarmu
     * @return igaz, ha mas jarmu foglalja
     */
    public boolean isOccupiedExcluding(final int row, final int col, final Vehicle excluded) {
        Vehicle found = getVehicleAt(row, col);
        return found != null && found != excluded && !found.equals(excluded);
    }

    /**
     * Visszaadja az adott mezot elfoglalo jarmuvet, vagy null-t, ha szabad.
     *
     * @param row sorindex (0-alapu)
     * @param col oszlopindex (0-alapu)
     * @return foglalo jarmu vagy null
     */
    public Vehicle getVehicleAt(final int row, final int col) {
        for (Vehicle v : vehicles) {
            for (Position pos : v.getOccupiedPositions()) {
                if (pos.getRow() == row && pos.getCol() == col) {
                    return v;
                }
            }
        }
        return null;
    }

    /**
     * Megjelenitendo karakter egy adott cellan:
     * AI modban a 'B' balra nez (bal vege NAGYBETU),
     * a tobbi jarmu pozitiv (+) lepes iranyaba eso vege NAGYBETU.
     *
     * @param vehicle jarmu
     * @param row sorindex
     * @param col oszlopindex
     * @return megjelenitendo karakter
     */
    public String getCellSymbol(final Vehicle vehicle, final int row, final int col) {
        String base = vehicle.getId().toLowerCase();
        if (aiMode && "B".equalsIgnoreCase(vehicle.getId())) {
            boolean isLeftEnd = (row == vehicle.getRow()) && (col == vehicle.getCol());
            return isLeftEnd ? base.toUpperCase() : base;
        }
        boolean isPositiveEnd;
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            isPositiveEnd = (row == vehicle.getRow())
                    && (col == vehicle.getCol() + vehicle.getLength() - 1);
        } else {
            isPositiveEnd = (col == vehicle.getCol())
                    && (row == vehicle.getRow() + vehicle.getLength() - 1);
        }
        return isPositiveEnd ? base.toUpperCase() : base;
    }

    /**
     * Megadja, hogy egy adott jarmu elerte-e a jobb szeli kijaratot a megadott sorban.
     *
     * @param vehicleId jarmu azonosito
     * @param exitRow kijarati sor (0-alapu)
     * @return igaz, ha kijutott
     */
    public boolean isVehicleAtRightExit(final String vehicleId, final int exitRow) {
        Vehicle target = findVehicleById(vehicleId);
        if (target == null) {
            return false;
        }
        for (Position pos : target.getOccupiedPositions()) {
            if (pos.getRow() == exitRow && pos.getCol() == cols - 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * Megadja, hogy egy adott jarmu elerte-e a bal szeli kijaratot a megadott sorban.
     *
     * @param vehicleId jarmu azonosito
     * @param exitRow kijarati sor (0-alapu)
     * @return igaz, ha kijutott
     */
    public boolean isVehicleAtLeftExit(final String vehicleId, final int exitRow) {
        Vehicle target = findVehicleById(vehicleId);
        if (target == null) {
            return false;
        }
        for (Position pos : target.getOccupiedPositions()) {
            if (pos.getRow() == exitRow && pos.getCol() == 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Megadja, hogy AI modban az ember (A jarmu, jobb szel) kijutott-e.
     *
     * @return igaz, ha A kijutott
     */
    public boolean isPlayerWonAiMode() {
        return isVehicleAtRightExit("A", EXIT_ROW_A);
    }

    /**
     * Megadja, hogy AI modban az AI (B jarmu, bal szel) kijutott-e.
     *
     * @return igaz, ha B kijutott
     */
    public boolean isAiWon() {
        return isVehicleAtLeftExit("B", EXIT_ROW_B);
    }

    /**
     * Akkor van vege a jateknak, ha:
     * - AI modban az ember (A) vagy az AI (B) kijutott,
     * - 1P/2P modban az 'X' jarmu elerte a kijaratot.
     *
     * @return igaz, ha megoldott / befejezett
     */
    public boolean isSolved() {
        if (aiMode) {
            return isPlayerWonAiMode() || isAiWon();
        }
        return isVehicleAtRightExit("X", EXIT_ROW);
    }

    /**
     * Konzolos megjelenites az aktualis jarmupoziciokkal:
     * betus oszlopok (a, b, c...) es 1..N sorszamlalas.
     *
     * @return formazott tabla szoveg
     */
    public String render() {
        StringBuilder sb = new StringBuilder();
        sb.append("            ");
        for (int c = 0; c < cols; c++) {
            char colLabel = (char) ('a' + c);
            sb.append(colLabel);
            if (c < cols - 1) {
                sb.append(" ");
            }
        }
        sb.append("\n");

        for (int r = 0; r < rows; r++) {
            if (aiMode && r == EXIT_ROW_B) {
                sb.append("KI (B) <= ");
            } else {
                sb.append("          ");
            }
            sb.append(r + 1).append(" ");
            for (int c = 0; c < cols; c++) {
                Vehicle v = getVehicleAt(r, c);
                sb.append(v != null ? getCellSymbol(v, r, c) : ".");
                if (c < cols - 1) {
                    sb.append(" ");
                }
            }
            if (aiMode && r == EXIT_ROW_A) {
                sb.append(" => KI (A)");
            } else if (!aiMode && r == EXIT_ROW) {
                sb.append(" => KI (X)");
            }
            if (r < rows - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }
}