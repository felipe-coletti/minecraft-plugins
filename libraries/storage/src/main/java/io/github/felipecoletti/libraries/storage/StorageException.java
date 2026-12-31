package io.github.felipecoletti.libraries.storage;

/** The database failed, so what was asked did not happen. */
public final class StorageException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public StorageException(String message) {
        super(message);
    }

    StorageException(Throwable cause) {
        super("The database failed", cause);
    }
}
