package model;

public class BoxNetException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BoxNetException(String message) {
        super(message);
    }

    public BoxNetException(String message, Throwable cause) {
        super(message, cause);
    }
}
