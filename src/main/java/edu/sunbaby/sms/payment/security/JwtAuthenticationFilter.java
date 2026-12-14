package edu.sunbaby.sms.payment.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Date;
import java.util.List;

/**
 * Validates RS256 Bearer JWTs against the Student Service JWKS endpoint
 * and populates SecurityContext with UserPrincipal (roles + linkedStudentIds).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final String jwksUri;
    private volatile ConfigurableJWTProcessor<SecurityContext> jwtProcessor;

    public JwtAuthenticationFilter(@Value("${sunbaby.security.jwks-uri:http://localhost:8081/.well-known/jwks.json}") String jwksUri) {
        this.jwksUri = jwksUri;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                JWTClaimsSet claims = getProcessor().process(token, null);
                if (claims.getExpirationTime() == null || claims.getExpirationTime().before(new Date())) {
                    throw new IllegalArgumentException("JWT expired");
                }
                List<String> roles = claims.getStringListClaim("roles");
                List<String> studentIds = claims.getStringListClaim("studentIds");
                UserPrincipal principal = new UserPrincipal(
                        claims.getSubject(),
                        claims.getStringClaim("email"),
                        roles != null ? roles : List.of(),
                        studentIds != null ? studentIds : List.of()
                );
                List<SimpleGrantedAuthority> authorities = principal.roles().stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList();
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, authorities));
            } catch (Exception ex) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private ConfigurableJWTProcessor<SecurityContext> getProcessor() throws Exception {
        if (jwtProcessor == null) {
            synchronized (this) {
                if (jwtProcessor == null) {
                    JWKSource<SecurityContext> keySource = JWKSourceBuilder
                            .create(URI.create(jwksUri).toURL())
                            .build();
                    ConfigurableJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
                    processor.setJWSKeySelector(new JWSVerificationKeySelector<>(JWSAlgorithm.RS256, keySource));
                    jwtProcessor = processor;
                }
            }
        }
        return jwtProcessor;
    }
}
