package jp.pokepay.pokepaylib.OAuthAPI.Token;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import jp.pokepay.pokepaylib.Request;

import static org.junit.Assert.assertEquals;

public class PKCETokenRequestsTest {
    @Test
    public void exchangeSendsNoSecretAndNoRedirectUriWhenUnset() {
        final ExchangeAuthCodeWithPKCE request = new ExchangeAuthCodeWithPKCE("the-code", "id", "the-verifier", null);
        final Map<String, Object> expected = new HashMap<String, Object>();
        expected.put("grant_type", "authorization_code");
        expected.put("client_id", "id");
        expected.put("code", "the-code");
        expected.put("code_verifier", "the-verifier");
        assertEquals(expected, request.parameters());
        assertEquals("/oauth/token", request.path());
        assertEquals(Request.Method.POST, request.method());
    }

    @Test
    public void exchangeSendsRedirectUriWhenSet() {
        final ExchangeAuthCodeWithPKCE request =
                new ExchangeAuthCodeWithPKCE("the-code", "id", "the-verifier", "myapp://oauth/callback");
        final Map<String, Object> expected = new HashMap<String, Object>();
        expected.put("grant_type", "authorization_code");
        expected.put("client_id", "id");
        expected.put("code", "the-code");
        expected.put("code_verifier", "the-verifier");
        expected.put("redirect_uri", "myapp://oauth/callback");
        assertEquals(expected, request.parameters());
    }

    @Test
    public void refreshSendsNoSecret() {
        final RefreshPKCEAccessToken request = new RefreshPKCEAccessToken("the-refresh-token", "id");
        final Map<String, Object> expected = new HashMap<String, Object>();
        expected.put("grant_type", "refresh_token");
        expected.put("client_id", "id");
        expected.put("refresh_token", "the-refresh-token");
        assertEquals(expected, request.parameters());
        assertEquals("/oauth/token", request.path());
        assertEquals(Request.Method.POST, request.method());
    }
}
