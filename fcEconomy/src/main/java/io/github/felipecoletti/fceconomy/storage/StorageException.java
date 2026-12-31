package io.github.felipecoletti.fceconomy.storage;

/** The database failed, so what was asked did not happen. */
public final class StorageException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public StorageException(Throwable cause) {
        super("The economy database failed", cause);
    }
}
