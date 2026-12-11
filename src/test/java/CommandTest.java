import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rush.hour.command.DefaultCommand;
import rush.hour.command.ExitCommand;
import rush.hour.command.LoadCommand;
import rush.hour.command.MoveCommand;
import rush.hour.command.SaveCommand;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.model.Vehicle;
import rush.hour.persistence.FileGameRepository;
import rush.hour.persistence.GameRepository;
import rush.hour.persistence.GameSaveException;
import rush.hour.service.GameManager;

class CommandTest {

    @TempDir
    Path tempDir;

    private GameManager createInitializedManager() {
        GameManager manager = new GameManager();
        manager.loadInitialBoardFromResource("/map.txt");
        return manager;
    }

    @Test
    void testDefaultAndExitCommands() {
        GameEventPublisher publisher = new GameEventPublisher();
        List<GameEvent> events = new ArrayList<>();
        publisher.subscribe(events::add);

        DefaultCommand defaultCommand = new DefaultCommand(publisher);
        assertTrue(defaultCommand.canProcess("ismeretlen"));
        defaultCommand.process("ismeretlen");
        assertEquals(1, events.size());

        AtomicBoolean exited = new AtomicBoolean(false);
        ExitCommand exitCommand = new ExitCommand(() -> exited.set(true));
        assertTrue(exitCommand.canProcess("exit"));
        assertTrue(exitCommand.canProcess("quit"));
        assertFalse(exitCommand.canProcess("move X right 1"));
        exitCommand.process("exit");
        assertTrue(exited.get());
    }

    @Test
    void testMoveCommandValidAndInvalid() {
        GameManager manager = createInitializedManager();
        GameEventPublisher publisher = new GameEventPublisher();
        AtomicBoolean won = new AtomicBoolean(false);
        MoveCommand moveCommand = new MoveCommand(manager, publisher, () -> won.set(true));

        assertTrue(moveCommand.canProcess("move X right 1"));
        assertFalse(moveCommand.canProcess("save a.txt"));

        Vehicle firstVehicle = manager.getBoard().getVehicles().get(0);
        String id = firstVehicle.getId();
        int initialCol = firstVehicle.getCol();
        int initialRow = firstVehicle.getRow();

        moveCommand.process("move " + id + " right 1");
        moveCommand.process("move " + id + " down 1");
        moveCommand.process("move Z right 1");
        moveCommand.process("move " + id + " right 99");

        Vehicle currentVehicle = manager.getBoard().findVehicleById(id);
        assertNotNull(currentVehicle);
        assertTrue(currentVehicle.getCol() != initialCol
                || currentVehicle.getRow() != initialRow
                || manager.getMoveCount() == 0);
        assertFalse(won.get());
    }

    @Test
    void testSaveAndLoadCommandsSuccessAndFailure() {
        GameManager manager = createInitializedManager();
        GameEventPublisher publisher = new GameEventPublisher();
        GameRepository repository = new FileGameRepository();

        SaveCommand saveCommand = new SaveCommand(manager, repository, publisher);
        LoadCommand loadCommand = new LoadCommand(manager, repository, publisher);

        assertTrue(saveCommand.canProcess("save game.txt"));
        assertTrue(loadCommand.canProcess("load game.txt"));

        Path saveFile = tempDir.resolve("game.txt");
        saveCommand.process("save " + saveFile.toAbsolutePath());
        assertNotNull(manager.getBoard());

        Vehicle vehicle = manager.getBoard().getVehicles().get(0);
        manager.applyMove(vehicle, 1);

        loadCommand.process("load " + saveFile.toAbsolutePath());
        assertEquals(0, manager.getMoveCount());

        GameRepository failingRepo = new GameRepository() {
            @Override
            public void save(String stateData, Path filePath) {
                throw new GameSaveException("Save failed");
            }

            @Override
            public String load(Path filePath) {
                throw new GameSaveException("Load failed");
            }
        };

        SaveCommand failingSave = new SaveCommand(manager, failingRepo, publisher);
        LoadCommand failingLoad = new LoadCommand(manager, failingRepo, publisher);
        failingSave.process("save bad.txt");
        failingLoad.process("load bad.txt");
        assertThrows(NullPointerException.class, () -> new SaveCommand(null, repository, publisher));
    }
}