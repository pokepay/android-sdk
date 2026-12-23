package jp.pokepay.pokepaylib.OAuthAPI.Token;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

import jp.pokepay.pokepaylib.OAuthAPI.OAuthRequest;
import jp.pokepay.pokepaylib.OAuthAPI.OAuthRequestError;
import jp.pokepay.pokepaylib.ProcessingError;
import jp.pokepay.pokepaylib.Request;
import jp.pokepay.pokepaylib.Responses.AccessToken;

/**
 * Separate from {@link ExchangeAuthCode} because the server's PKCE path rejects a client_secret key,
 * even an empty one.
 */
public class ExchangeAuthCodeWithPKCE extends OAuthRequest {
    @NonNull
    public String code;
    @NonNull
    public String grantType = "authorization_code";
    @NonNull
    public String clientId;
    @NonNull
    public String codeVerifier;
    @Nullable
    public String redirectUri;

    public ExchangeAuthCodeWithPKCE(@NonNull String code, @NonNull String clientId, @NonNull String codeVerifier,
                                    @Nullable String redirectUri) {
        this.code = code;
        this.clientId = clientId;
        this.codeVerifier = codeVerifier;
        this.redirectUri = redirectUri;
    }

    protected final String path() {
        return "/oauth/token";
    }

    protected final Request.Method method() {
        return Request.Method.POST;
    }

    @Override
    protected final Map<String, Object> parameters() {
        final Map<String, Object> parameters = new HashMap<String, Object>();
        parameters.put("code", code);
        parameters.put("grant_type", grantType);
        parameters.put("client_id", clientId);
        parameters.put("code_verifier", codeVerifier);
        if (redirectUri != null) {
            parameters.put("redirect_uri", redirectUri);
        }
        return parameters;
    }

    public final AccessToken send() throws ProcessingError, OAuthRequestError {
        return super.send(AccessToken.class);
    }
}
