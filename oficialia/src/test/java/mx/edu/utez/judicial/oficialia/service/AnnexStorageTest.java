package mx.edu.utez.judicial.oficialia.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnnexStorageTest {

    @TempDir
    Path folder;

    @Test
    void keepsTheFileUnderARandomNameAndFindsItAgain() throws Exception {
        AnnexStorage storage = new AnnexStorage(folder);
        byte[] pdf = "%PDF-1.4 escrito".getBytes(StandardCharsets.US_ASCII);

        String storedPath = storage.save(new ByteArrayInputStream(pdf));

        assertTrue(storedPath.matches("\\d{4}/[0-9a-f-]{36}\\.pdf"));
        assertArrayEquals(pdf, Files.readAllBytes(storage.find(storedPath).orElseThrow()));
    }

    @Test
    void neverFindsAFileOutsideItsFolder() throws Exception {
        Path outside = Files.writeString(folder.resolve("secreto.txt"), "no");
        AnnexStorage storage = new AnnexStorage(folder.resolve("anexos"));

        assertTrue(Files.exists(outside));
        assertFalse(storage.find("../secreto.txt").isPresent());
        assertFalse(storage.find(outside.toString()).isPresent());
        assertFalse(storage.find(null).isPresent());
    }

    @Test
    void deletesAFileThatWasNotRegistered() {
        AnnexStorage storage = new AnnexStorage(folder);
        String storedPath = storage.save(new ByteArrayInputStream("%PDF".getBytes(StandardCharsets.US_ASCII)));

        storage.delete(storedPath);

        assertFalse(storage.find(storedPath).isPresent());
    }
}
