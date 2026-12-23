package jp.pokepay.pokepaylib;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PKCETest {
    @Test
    public void codeChallengeMatchesRfc7636AppendixB() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                PKCE.codeChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"));
    }

    @Test
    public void randomValuesAre43Base64UrlCharactersAndDistinct() {
        final Set<String> seen = new HashSet<String>();
        for (int i = 0; i < 200; i++) {
            final String value = PKCE.randomBase64Url();
            assertTrue(value, value.matches("^[A-Za-z0-9_-]{43}$"));
            seen.add(value);
        }
        assertEquals(200, seen.size());
    }
}
