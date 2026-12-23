package jp.pokepay.pokepaylib;

import org.junit.Test;

import jp.pokepay.pokepaylib.OAuthAPI.Token.ExchangeAuthCodeWithPKCE;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PKCEOAuthClientTest {
    private static String expectedBaseUrl(PKCEAuthorizationRequest request) {
        return "https://www-dev.pokepay.jp/oauth/authorize?client_id=id&response_type=code"
                + "&code_challenge=" + PKCE.codeChallenge(request.getCodeVerifier())
                + "&code_challenge_method=S256"
                + "&state=" + request.getState();
    }

    @Test
    public void authorizationUrlWithoutRedirectUriOrContact() {
        final PKCEAuthorizationRequest request = new Pokepay.PKCEOAuthClient("id").createAuthorizationRequest();
        assertEquals(expectedBaseUrl(request), request.getUrl());
        assertNull(request.getRedirectUri());
    }

    @Test
    public void authorizationUrlWithRedirectUri() {
        final PKCEAuthorizationRequest request =
                new Pokepay.PKCEOAuthClient("id", "myapp://oauth/callback").createAuthorizationRequest();
        assertEquals(expectedBaseUrl(request) + "&redirect_uri=myapp%3A%2F%2Foauth%2Fcallback", request.getUrl());
        assertEquals("myapp://oauth/callback", request.getRedirectUri());
    }

    @Test
    public void authorizationUrlWithContact() throws ProcessingError {
        final PKCEAuthorizationRequest request =
                new Pokepay.PKCEOAuthClient("id").createAuthorizationRequest("{}@foo.com");
        assertEquals(expectedBaseUrl(request) + "&contact=%7B%7D%40foo.com", request.getUrl());
    }

    @Test
    public void authorizationUrlWithRedirectUriAndContact() throws ProcessingError {
        final PKCEAuthorizationRequest request =
                new Pokepay.PKCEOAuthClient("id", "myapp://oauth/callback?a=1&b=2").createAuthorizationRequest("09012345678");
        assertEquals(expectedBaseUrl(request)
                        + "&redirect_uri=myapp%3A%2F%2Foauth%2Fcallback%3Fa%3D1%26b%3D2"
                        + "&contact=09012345678",
                request.getUrl());
    }

    @Test
    public void nullContactIsOmitted() throws ProcessingError {
        final PKCEAuthorizationRequest request = new Pokepay.PKCEOAuthClient("id").createAuthorizationRequest(null);
        assertEquals(expectedBaseUrl(request), request.getUrl());
    }

    @Test
    public void eachRequestHasFreshStateAndVerifier() {
        final Pokepay.PKCEOAuthClient client = new Pokepay.PKCEOAuthClient("id");
        final PKCEAuthorizationRequest first = client.createAuthorizationRequest();
        final PKCEAuthorizationRequest second = client.createAuthorizationRequest();
        assertNotEquals(first.getState(), second.getState());
        assertNotEquals(first.getCodeVerifier(), second.getCodeVerifier());
        assertNotEquals(first.getState(), first.getCodeVerifier());
        assertTrue(first.getState().matches("^[A-Za-z0-9_-]{43}$"));
        assertTrue(first.getCodeVerifier().matches("^[A-Za-z0-9_-]{43}$"));
    }

    @Test
    public void tokenRequestCarriesRedirectUriOnlyWhenClientHasOne() {
        final ExchangeAuthCodeWithPKCE withoutRedirect =
                new Pokepay.PKCEOAuthClient("id").exchangeAuthCodeRequest("the-code", "the-verifier");
        assertEquals("the-code", withoutRedirect.code);
        assertEquals("id", withoutRedirect.clientId);
        assertEquals("the-verifier", withoutRedirect.codeVerifier);
        assertNull(withoutRedirect.redirectUri);

        final ExchangeAuthCodeWithPKCE withRedirect = new Pokepay.PKCEOAuthClient("id", "myapp://oauth/callback")
                .exchangeAuthCodeRequest("the-code", "the-verifier");
        assertEquals("myapp://oauth/callback", withRedirect.redirectUri);
    }
}
