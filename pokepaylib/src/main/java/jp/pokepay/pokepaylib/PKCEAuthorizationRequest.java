package jp.pokepay.pokepaylib;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.util.Objects;

/**
 * What the app must keep from opening {@link #getUrl()} until the browser redirects back.
 * The SDK keeps no state of its own, so this is Serializable and rebuildable from its four strings.
 */
public final class PKCEAuthorizationRequest implements Serializable {
    // Pinned so a request persisted by one SDK version still deserializes after an upgrade
    private static final long serialVersionUID = 1L;

    @NonNull
    private final String url;
    @NonNull
    private final String state;
    @NonNull
    private final String codeVerifier;
    @Nullable
    private final String redirectUri;

    public PKCEAuthorizationRequest(@NonNull String url, @NonNull String state, @NonNull String codeVerifier,
                                    @Nullable String redirectUri) {
        this.url = url;
        this.state = state;
        this.codeVerifier = codeVerifier;
        this.redirectUri = redirectUri;
    }

    @NonNull
    public String getUrl() {
        return url;
    }

    @NonNull
    public String getState() {
        return state;
    }

    @NonNull
    public String getCodeVerifier() {
        return codeVerifier;
    }

    @Nullable
    public String getRedirectUri() {
        return redirectUri;
    }

    /**
     * Returns the authorization code from the URL the browser redirected to.
     * A null or unparseable callback is a STATE_MISMATCH: nothing shows it answers this request.
     */
    @NonNull
    public String getAuthorizationCode(String callbackUrl) throws PKCECallbackError {
        if (callbackUrl == null) {
            throw new PKCECallbackError(PKCECallbackError.Reason.STATE_MISMATCH, null);
        }
        final URI uri;
        try {
            uri = new URI(callbackUrl);
        } catch (URISyntaxException e) {
            throw new PKCECallbackError(PKCECallbackError.Reason.STATE_MISMATCH, null);
        }
        // Errors are checked before state because the server omits state on every error redirect
        final String fragmentError = parameter(uri.getRawFragment(), "error");
        if (fragmentError != null) {
            throw authorizationError(fragmentError);
        }
        final String query = uri.getRawQuery();
        final String queryError = parameter(query, "error");
        if (queryError != null) {
            throw authorizationError(queryError);
        }
        if (!state.equals(parameter(query, "state"))) {
            throw new PKCECallbackError(PKCECallbackError.Reason.STATE_MISMATCH, null);
        }
        final String code = parameter(query, "code");
        if (code == null || code.isEmpty()) {
            throw new PKCECallbackError(PKCECallbackError.Reason.MISSING_CODE, null);
        }
        return code;
    }

    private static PKCECallbackError authorizationError(String error) {
        final PKCECallbackError.Reason reason = "access_denied".equals(error)
                ? PKCECallbackError.Reason.ACCESS_DENIED
                : PKCECallbackError.Reason.AUTHORIZATION_ERROR;
        return new PKCECallbackError(reason, error);
    }

    private static String parameter(String rawQuery, String name) {
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            final int eq = pair.indexOf('=');
            if (name.equals(decode(eq < 0 ? pair : pair.substring(0, eq)))) {
                return eq < 0 ? "" : decode(pair.substring(eq + 1));
            }
        }
        return null;
    }

    // URLDecoder alone would turn '+' into a space, but the server appends code and state
    // without form-encoding them. java.net.URI has already rejected malformed %XX escapes.
    private static String decode(String value) {
        try {
            return URLDecoder.decode(value.replace("+", "%2B"), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("Broken VM does not support UTF-8");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PKCEAuthorizationRequest)) return false;
        final PKCEAuthorizationRequest that = (PKCEAuthorizationRequest) o;
        return Objects.equals(url, that.url)
                && Objects.equals(state, that.state)
                && Objects.equals(codeVerifier, that.codeVerifier)
                && Objects.equals(redirectUri, that.redirectUri);
    }

    @Override
    public int hashCode() {
        return Objects.hash(url, state, codeVerifier, redirectUri);
    }
}
