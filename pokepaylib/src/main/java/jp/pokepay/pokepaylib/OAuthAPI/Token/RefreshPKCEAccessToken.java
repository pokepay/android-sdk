package jp.pokepay.pokepaylib.OAuthAPI.Token;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.Map;

import jp.pokepay.pokepaylib.OAuthAPI.OAuthRequest;
import jp.pokepay.pokepaylib.OAuthAPI.OAuthRequestError;
import jp.pokepay.pokepaylib.ProcessingError;
import jp.pokepay.pokepaylib.Request;
import jp.pokepay.pokepaylib.Responses.AccessToken;

public class RefreshPKCEAccessToken extends OAuthRequest {
    @NonNull
    public String grantType = "refresh_token";
    @NonNull
    public String refreshToken;
    @NonNull
    public String clientId;

    public RefreshPKCEAccessToken(@NonNull String refreshToken, @NonNull String clientId) {
        this.refreshToken = refreshToken;
        this.clientId = clientId;
    }

    protected final String path() {
        return "/oauth/token";
    }

    protected final Request.Method method() {
        return Request.Method.POST;
    }

    @Override
    protected final Map<String, Object> parameters() {
        return new HashMap<String, Object>() {{
            put("refresh_token", refreshToken);
            put("grant_type", grantType);
            put("client_id", clientId);
        }};
    }

    public final AccessToken send() throws ProcessingError, OAuthRequestError {
        return super.send(AccessToken.class);
    }
}
