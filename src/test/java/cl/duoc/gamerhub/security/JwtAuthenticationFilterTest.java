package cl.duoc.gamerhub.security;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    @Test
    void setsAuthenticatedIdentityBeforeContinuingTheRequest() throws Exception {
        var tokens = new JwtTokens();
        var users = mock(UserDetailsService.class);
        when(users.loadUserByUsername("ale@example.test")).thenReturn(
            User.withUsername("ale@example.test").password("hash").roles("USER").build());
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokens.issue("ale@example.test"));

        try {
            new JwtAuthenticationFilter(tokens, users).doFilter(request, new MockHttpServletResponse(),
                (incoming, outgoing) -> assertEquals("ale@example.test",
                    SecurityContextHolder.getContext().getAuthentication().getName()));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
