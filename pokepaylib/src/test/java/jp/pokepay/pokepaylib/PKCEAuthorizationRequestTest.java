package jp.pokepay.pokepaylib;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

public class PKCEAuthorizationRequestTest {
    private static final String CALLBACK = "myapp://oauth/callback";
    private final PKCEAuthorizationRequest request = new PKCEAuthorizationRequest(
            "https://www-dev.pokepay.jp/oauth/authorize?client_id=id", "the-state", "the-verifier", CALLBACK);

    private void assertRejected(String callbackUrl, PKCECallbackError.Reason reason, String error) {
        try {
            final String code = request.getAuthorizationCode(callbackUrl);
            fail("expected " + reason + " but got code " + code);
        } catch (PKCECallbackError e) {
            assertEquals(reason, e.getReason());
            assertEquals(error, e.getError());
        }
    }

    @Test
    public void fragmentErrorIsAnAuthorizationError() {
        assertRejected(CALLBACK + "#error=invalid_request",
                PKCECallbackError.Reason.AUTHORIZATION_ERROR, "invalid_request");
    }

    @Test
    public void fragmentAccessDeniedIsAccessDenied() {
        assertRejected(CALLBACK + "#error=access_denied", PKCECallbackError.Reason.ACCESS_DENIED, "access_denied");
    }

    @Test
    public void fragmentErrorWinsOverAValidQuery() {
        assertRejected(CALLBACK + "?code=abc&state=the-state#error=invalid_request",
                PKCECallbackError.Reason.AUTHORIZATION_ERROR, "invalid_request");
    }

    @Test
    public void queryErrorIsAnAuthorizationErrorWithoutStateCheck() {
        assertRejected(CALLBACK + "?error=server_error", PKCECallbackError.Reason.AUTHORIZATION_ERROR, "server_error");
        assertRejected(CALLBACK + "?error=server_error&state=other",
                PKCECallbackError.Reason.AUTHORIZATION_ERROR, "server_error");
    }

    @Test
    public void queryAccessDeniedWithoutStateIsAccessDenied() {
        assertRejected(CALLBACK + "?error=access_denied", PKCECallbackError.Reason.ACCESS_DENIED, "access_denied");
    }

    @Test
    public void queryErrorWinsOverACode() {
        assertRejected(CALLBACK + "?code=abc&state=the-state&error=access_denied",
                PKCECallbackError.Reason.ACCESS_DENIED, "access_denied");
    }

    @Test
    public void differentStateIsAStateMismatch() {
        assertRejected(CALLBACK + "?code=abc&state=other", PKCECallbackError.Reason.STATE_MISMATCH, null);
    }

    @Test
    public void missingStateIsAStateMismatch() {
        assertRejected(CALLBACK + "?code=abc", PKCECallbackError.Reason.STATE_MISMATCH, null);
        assertRejected(CALLBACK, PKCECallbackError.Reason.STATE_MISMATCH, null);
    }

    @Test
    public void stateMismatchIsReportedBeforeAMissingCode() {
        assertRejected(CALLBACK + "?state=other", PKCECallbackError.Reason.STATE_MISMATCH, null);
    }

    @Test
    public void missingOrEmptyCodeIsMissingCode() {
        assertRejected(CALLBACK + "?state=the-state", PKCECallbackError.Reason.MISSING_CODE, null);
        assertRejected(CALLBACK + "?code=&state=the-state", PKCECallbackError.Reason.MISSING_CODE, null);
        assertRejected(CALLBACK + "?code&state=the-state", PKCECallbackError.Reason.MISSING_CODE, null);
    }

    @Test
    public void unparseableCallbackIsAStateMismatch() {
        assertRejected(null, PKCECallbackError.Reason.STATE_MISMATCH, null);
        assertRejected(CALLBACK + "?code=a b&state=the-state", PKCECallbackError.Reason.STATE_MISMATCH, null);
        assertRejected(CALLBACK + "?code=%zz&state=the-state", PKCECallbackError.Reason.STATE_MISMATCH, null);
    }

    @Test
    public void returnsTheCode() throws PKCECallbackError {
        assertEquals("abc", request.getAuthorizationCode(CALLBACK + "?code=abc&state=the-state"));
        assertEquals("abc", request.getAuthorizationCode(CALLBACK + "?state=the-state&code=abc"));
    }

    @Test
    public void percentEscapesInTheCodeAreDecodedButPlusIsKept() throws PKCECallbackError {
        assertEquals("a/b+c d", request.getAuthorizationCode(CALLBACK + "?code=a%2Fb%2Bc%20d&state=the-state"));
        assertEquals("a+b", request.getAuthorizationCode(CALLBACK + "?code=a+b&state=the-state"));
    }

    @Test
    public void survivesJavaSerialization() throws Exception {
        final PKCEAuthorizationRequest restored = roundTrip(request);
        assertNotSame(request, restored);
        assertEquals(request, restored);
        assertEquals("the-state", restored.getState());
        assertEquals("the-verifier", restored.getCodeVerifier());
        assertEquals(CALLBACK, restored.getRedirectUri());
        assertEquals("abc", restored.getAuthorizationCode(CALLBACK + "?code=abc&state=the-state"));

        final PKCEAuthorizationRequest withoutRedirect = new Pokepay.PKCEOAuthClient("id").createAuthorizationRequest();
        final PKCEAuthorizationRequest restoredWithoutRedirect = roundTrip(withoutRedirect);
        assertEquals(withoutRedirect, restoredWithoutRedirect);
        assertNull(restoredWithoutRedirect.getRedirectUri());
    }

    @Test
    public void rebuildsFromItsFourStrings() throws PKCECallbackError {
        final PKCEAuthorizationRequest original =
                new Pokepay.PKCEOAuthClient("id", CALLBACK).createAuthorizationRequest();
        final PKCEAuthorizationRequest rebuilt = new PKCEAuthorizationRequest(
                original.getUrl(), original.getState(), original.getCodeVerifier(), original.getRedirectUri());
        assertEquals(original, rebuilt);
        assertEquals(original.hashCode(), rebuilt.hashCode());
        assertEquals("abc", rebuilt.getAuthorizationCode(CALLBACK + "?code=abc&state=" + original.getState()));
    }

    private static PKCEAuthorizationRequest roundTrip(PKCEAuthorizationRequest value)
            throws IOException, ClassNotFoundException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(value);
        out.close();
        final ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        return (PKCEAuthorizationRequest) in.readObject();
    }
}
