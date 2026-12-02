package mx.edu.utez.judicial.oficialia.model;

/**
 * File attached to a demand request when it was registered (writ, ID, certificates).
 */
public class Annex {

    private final String fileName;
    private final int sizeKb;
    private final String storedPath;

    /** An annex known only by its name and size, as the ones saved before the files were kept. */
    public Annex(String fileName, int sizeKb) {
        this(fileName, sizeKb, null);
    }

    /**
     * @param storedPath where its PDF is kept, relative to the upload folder; null when the file was not kept
     */
    public Annex(String fileName, int sizeKb, String storedPath) {
        this.fileName = fileName;
        this.sizeKb = sizeKb;
        this.storedPath = storedPath;
    }

    public String getFileName() {
        return fileName;
    }

    public int getSizeKb() {
        return sizeKb;
    }

    public String getStoredPath() {
        return storedPath;
    }

    /** Whether its PDF was kept, so it can be opened (DFR 3.3). */
    public boolean isStored() {
        return storedPath != null;
    }

    public String getSizeText() {
        if (sizeKb < 1024) {
            return sizeKb + " KB";
        }
        return String.format("%.1f MB", sizeKb / 1024.0);
    }
}
