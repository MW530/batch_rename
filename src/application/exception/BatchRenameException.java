package application.exception;

public class BatchRenameException extends Exception {
    
    public BatchRenameException(String message) {
        super(message);
    }
    
    public BatchRenameException(String message, Throwable cause) {
        super(message, cause);
    }
}