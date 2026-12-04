package ca.utoronto.csc207.geochallenge.frameworks_and_drivers.data_access;

/**
 * Unchecked exception thrown when a database or external API operation fails.
 *
 * <p>Messages should describe the failure safely without exposing API keys,
 * access tokens, or raw SQL errors.</p>
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
