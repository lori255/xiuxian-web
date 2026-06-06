package com.xiuxian.game.common.security;

import com.xiuxian.game.common.web.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final String issuer;
    private final Duration accessTokenTtl;
    private final SecretKey secretKey;

    public JwtService(
            @Value("${game.jwt.issuer}") String issuer,
            @Value("${game.jwt.secret}") String secret,
            @Value("${game.jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        this.issuer = issuer;
        this.accessTokenTtl = Duration.ofMinutes(accessTokenMinutes);
        byte[] rawSecret = secret.getBytes(StandardCharsets.UTF_8);
        if (rawSecret.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
        }
        this.secretKey = Keys.hmacShaKeyFor(rawSecret);
    }

    public String issueToken(Long playerId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setIssuer(issuer)
                .setSubject(String.valueOf(playerId))
                .claim("username", username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public Long requirePlayerId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("缺少登录令牌", "AUTH_MISSING");
        }
        return requirePlayerIdFromToken(authorizationHeader.substring("Bearer ".length()));
    }

    public Long requirePlayerIdFromToken(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("缺少登录令牌", "AUTH_MISSING");
        }
        try {
            Claims claims = Jwts.parserBuilder()
                    .requireIssuer(issuer)
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return Long.valueOf(claims.getSubject());
        } catch (Exception exception) {
            throw new UnauthorizedException("登录已失效", "AUTH_EXPIRED");
        }
    }
}
