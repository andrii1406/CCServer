package ccserver.util.jwt;

import ccserver.dto.jwt.UserDTO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import io.jsonwebtoken.JwtException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;

@Component
public class JwtUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private String jwtSecret;

    private final int jwtExpirationMs;

    public JwtUtils() {
        generateSecretKey();
        jwtExpirationMs = 6 * 3600 * 1000;
    }

    public void generateSecretKey() {
        byte[] secret = new byte[64];
        RANDOM.nextBytes(secret);
        jwtSecret = Base64.getEncoder().encodeToString(secret);
    }

    public String generateJwtToken(Authentication authentication) {

        UserDTO userPrincipal = (UserDTO) authentication.getPrincipal();

        if (userPrincipal == null) {
            throw new IllegalArgumentException("Authenticated user has no username");
        }

        Date now = new Date();

        return Jwts.builder()
                .subject(userPrincipal.getUsername())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + jwtExpirationMs))
                .signWith(
                        Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)),
                        Jwts.SIG.HS512)
                .compact();
    }

    public boolean validateJwtToken(String token) {
        try {
            parseJwsClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            System.err.println(e.getMessage());
            return false;
        }
    }

    public String getUserNameFromJwtToken(String token) {
        return parseJwsClaims(token).getPayload().getSubject();
    }

    private Jws<Claims> parseJwsClaims(String token) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(
                        Decoders.BASE64.decode(jwtSecret)))
                .build()
                .parseSignedClaims(token);
    }
}
