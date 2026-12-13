package cl.duoc.gamerhub.security;

import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokensTest {
    @Test
    void acceptsItsOwnTokenWithExpectedLifetime() throws Exception {
        var tokens = new JwtTokens();
        var signed = tokens.issue("ale@example.test");
        var claims = SignedJWT.parse(signed).getJWTClaimsSet();

        assertEquals("ale@example.test", tokens.subject(signed).orElseThrow());
        assertEquals(900_000L, claims.getExpirationTime().getTime() - claims.getIssueTime().getTime());
        assertTrue(new JwtTokens().subject(signed).isEmpty());
    }
}
