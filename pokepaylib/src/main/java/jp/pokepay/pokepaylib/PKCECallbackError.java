package jp.pokepay.pokepaylib;

/**
 * Thrown when a PKCE authorization callback carries no code that can be used for the request.
 */
public class PKCECallbackError extends Exception {
    public enum Reason {
        ACCESS_DENIED,
        AUTHORIZATION_ERROR,
        STATE_MISMATCH,
        MISSING_CODE
    }

    private final Reason reason;
    private final String error;

    PKCECallbackError(Reason reason, String error) {
        super(error == null ? reason.name() : reason.name() + ": " + error);
        this.reason = reason;
        this.error = error;
    }

    public Reason getReason() {
        return reason;
    }

    /**
     * The {@code error} value the server put in the callback, or null when it sent none.
     */
    public String getError() {
        return error;
    }
}
