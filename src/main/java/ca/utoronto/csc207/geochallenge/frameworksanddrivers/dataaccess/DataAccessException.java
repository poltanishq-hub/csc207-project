package ca.utoronto.csc207.geochallenge.frameworksanddrivers.dataaccess;

/**
 * Unchecked exception thrown when a database or external API operation fails.
 *
 * <p>Messages should describe the failure safely without exposing API keys, access tokens, or raw
 * SQL errors.
 */
public class DataAccessException extends RuntimeException {
  /** Creates a data access failure with a caller-facing message. */
  public DataAccessException(String message) {
    super(message);
  }

  /** Preserves the underlying cause alongside a caller-facing message. */
  public DataAccessException(String message, Throwable cause) {
    super(message, cause);
  }
}
