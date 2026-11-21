package com.alphasoft.studyhub.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.function.Supplier;

/**
 * CSRF bootstrap endpoint.
 *
 * <p>Spring Security 6 uses lazy CSRF token generation: the XSRF-TOKEN cookie
 * is only written when something explicitly loads the token during a request.
 * Without this endpoint, unauthenticated or GET-only flows never receive the
 * cookie, so subsequent state-changing requests (POST with CSRF enforcement)
 * always fail with 401/403.
 *
 * <p>This endpoint forces the CSRF token to be resolved from its deferred supplier
 * (stored in the request attribute by {@code CsrfTokenRequestAttributeHandler}),
 * which causes {@code CookieCsrfTokenRepository} to write the {@code XSRF-TOKEN}
 * cookie in the response. The caller reads that cookie and sends its value in the
 * {@code X-XSRF-TOKEN} header on all subsequent state-changing requests.
 *
 * <p>Spring Security 6 note: {@code CsrfTokenRequestAttributeHandler} stores a
 * {@code Supplier<CsrfToken>} (not a {@code CsrfToken}) at the attribute key
 * {@code CsrfToken.class.getName()} to defer token generation until actually
 * needed. Calling {@code get()} on the supplier here triggers lazy generation
 * and cookie writing.
 *
 * <p>This endpoint is public (no authentication required) so it can be called
 * before login. It is CSRF-exempt (GET — read-only, no state change).
 *
 * <p>Effective URL: {@code GET /api/v1/csrf}
 */
@RestController
@RequestMapping("/v1/csrf")
public class CsrfController {

    /**
     * Returns the current CSRF token value and writes the XSRF-TOKEN cookie.
     *
     * <p>Spring Security 6's {@code CsrfTokenRequestAttributeHandler} stores a
     * {@code Supplier<CsrfToken>} at the request attribute key
     * {@code CsrfToken.class.getName()}. Calling {@code supplier.get()} here
     * forces the lazy token to be resolved and the XSRF-TOKEN cookie to be
     * written to the response before it is committed.
     */
    @SuppressWarnings("unchecked")
    @GetMapping
    public CsrfTokenResponse getCsrfToken(HttpServletRequest request) {
        // Spring Security 6: attribute holds a Supplier<CsrfToken>, not a CsrfToken directly.
        // Calling get() triggers lazy token generation and writes the XSRF-TOKEN cookie.
        Object attr = request.getAttribute(CsrfToken.class.getName());
        CsrfToken csrf = null;
        if (attr instanceof Supplier) {
            csrf = (CsrfToken) ((Supplier<?>) attr).get();
        } else if (attr instanceof CsrfToken) {
            // Fallback for older Spring Security behaviour
            csrf = (CsrfToken) attr;
        }
        String token = (csrf != null) ? csrf.getToken() : "";
        return new CsrfTokenResponse(token);
    }

    public record CsrfTokenResponse(String csrfToken) {}
}
