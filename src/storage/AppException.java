package storage;

/**
 * Clean business/validation/authorization exception used to display friendly messages
 * to users without exposing raw Java stack traces.
 */
public class AppException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
