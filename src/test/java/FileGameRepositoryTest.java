import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import rush.hour.persistence.FileGameRepository;
import rush.hour.persistence.SaveCleaner;

class FileGameRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void testRepositoryInstantiation() {
        FileGameRepository repository = new FileGameRepository();
        assertNotNull(repository);
    }

    @Test
    void testCleanupLogsAndSaves() throws Exception {
        Path log = tempDir.resolve("log.txt");
        Path save = tempDir.resolve("save_cleanup_test.txt");
        Files.writeString(log, "log");
        Files.writeString(save, "save");

        int deleted = new SaveCleaner(tempDir).deleteAllSavesAndLog();

        assertEquals(2, deleted);
        assertFalse(Files.exists(log));
        assertFalse(Files.exists(save));
        assertTrue(Files.isDirectory(tempDir));
    }
}