package com.lvyou.recommend.security;

import com.lvyou.recommend.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtService {

    private final SecretKey secretKey;
    private final AppProperties appProperties;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.secretKey = Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(String userId, String role, boolean includeRole) {
        long expires = appProperties.getJwt().getAccessTokenExpires();
        return createToken(userId, "access", expires, includeRole ? role : null);
    }

    public String createRefreshToken(String userId) {
        long expires = appProperties.getJwt().getRefreshTokenExpires();
        return createToken(userId, "refresh", expires, null);
    }

    private String createToken(String userId, String type, long expiresInSeconds, String role) {
        Instant now = Instant.now();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("fresh", false);
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("type", type);
        claims.put("sub", userId);
        claims.put("nbf", now.getEpochSecond());
        if (StringUtils.hasText(role)) {
            claims.put("role", role);
        }

        return Jwts.builder()
            .claims(claims)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(expiresInSeconds)))
            .signWith(secretKey, Jwts.SIG.HS256)
            .compact();
    }

    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public Claims parseTokenAllowExpired(String token) {
        try {
            return parseToken(token);
        } catch (ExpiredJwtException e) {
            return e.getClaims();
        }
    }

    public String extractToken(String authorizationHeader) {
        if (!StringUtils.hasText(authorizationHeader)) {
            return null;
        }

        String prefix = appProperties.getJwt().getHeaderPrefix();
        String normalized = prefix + " ";
        if (!authorizationHeader.startsWith(normalized)) {
            return null;
        }
        return authorizationHeader.substring(normalized.length()).trim();
    }
}
