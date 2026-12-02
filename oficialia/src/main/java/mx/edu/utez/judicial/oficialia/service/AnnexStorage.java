package mx.edu.utez.judicial.oficialia.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Year;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the PDF of each annex on disk (DFR 3.3), in OFICIALIA_UPLOAD_DIR, or in the temporary folder when it is
 * not set. Each file gets a random name, so the name the clerk chose never reaches the disk; the database keeps
 * the path relative to the folder, so the folder can be moved.
 */
public class AnnexStorage {

    private static final AnnexStorage DEFAULT = new AnnexStorage(defaultFolder());

    private final Path folder;

    public AnnexStorage(Path folder) {
        this.folder = folder.toAbsolutePath().normalize();
    }

    public static AnnexStorage getDefault() {
        return DEFAULT;
    }

    /**
     * Copies the file into the folder.
     *
     * @return the path to save with the annex, relative to the folder
     */
    public String save(InputStream content) {
        String relative = Year.now().getValue() + "/" + UUID.randomUUID() + ".pdf";
        Path target = folder.resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not keep the annex file", e);
        }
        return relative;
    }

    /** The file of a saved annex, or empty when it is missing or the path points outside the folder. */
    public Optional<Path> find(String storedPath) {
        if (storedPath == null) {
            return Optional.empty();
        }
        Path file = folder.resolve(storedPath).normalize();
        return file.startsWith(folder) && Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    /** Removes a file saved for a request that in the end was not registered. Errors are ignored. */
    public void delete(String storedPath) {
        find(storedPath).ifPresent(file -> {
            try {
                Files.deleteIfExists(file);
            } catch (IOException e) {
                // A leftover file does no harm: no annex points to it
            }
        });
    }

    static Path defaultFolder() {
        String configured = System.getenv("OFICIALIA_UPLOAD_DIR");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        return Path.of(System.getProperty("java.io.tmpdir"), "oficialia-uploads");
    }
}
