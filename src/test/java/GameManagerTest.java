import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import rush.hour.model.Vehicle;
import rush.hour.service.GameManager;

class GameManagerTest {

    @Test
    void testTwoPlayerModeAndStateSerialization() {
        GameManager manager = new GameManager();
        manager.loadInitialBoardFromResource("/map.txt");

        manager.configurePlayers(true, "Anna", "Bela");
        assertTrue(manager.isTwoPlayerMode());
        assertEquals("Anna", manager.getPlayer1Name());
        assertEquals("Bela", manager.getPlayer2Name());
        assertEquals("Anna", manager.getCurrentPlayerName());

        Vehicle movable = manager.getBoard().getVehicles().get(0);
        if (manager.applyMove(movable, 1) || manager.applyMove(movable, -1)) {
            assertEquals(2, manager.getCurrentPlayer());
            assertEquals("Bela", manager.getCurrentPlayerName());
        }

        String serialized = manager.serializeState();

        GameManager singleLoader = new GameManager();
        assertThrows(IllegalStateException.class, () -> singleLoader.deserializeState(serialized));

        GameManager twoPlayerLoader = new GameManager();
        twoPlayerLoader.setTwoPlayerMode(true);
        twoPlayerLoader.deserializeState(serialized);
        assertEquals("Anna", twoPlayerLoader.getPlayer1Name());
        assertEquals("Bela", twoPlayerLoader.getPlayer2Name());

        singleLoader.setTwoPlayerMode(false);
        String singleSerialized = singleLoader.serializeState();
        assertThrows(IllegalStateException.class,
                () -> twoPlayerLoader.deserializeState(singleSerialized));

        manager.configurePlayers(false, "  ", null);
        assertEquals("Jatekos1", manager.getPlayer1Name());
        assertEquals("", manager.getPlayer2Name());
    }

    @Test
    void testInvalidInputsAndEdgeCases() {
        GameManager manager = new GameManager();
        manager.loadInitialBoardFromResource("/nem_letezo_map.txt");
        assertNotNull(manager.getBoard());
        assertNotNull(manager.getBoard().findVehicleById("X"));

        assertThrows(IllegalArgumentException.class, () -> manager.deserializeState(null));
        assertThrows(IllegalArgumentException.class, () -> manager.deserializeState("   "));
        assertThrows(IllegalArgumentException.class,
                () -> manager.deserializeState("V;X;HORIZONTAL;2"));
        assertFalse(manager.applyMove(null, 1));
    }
}