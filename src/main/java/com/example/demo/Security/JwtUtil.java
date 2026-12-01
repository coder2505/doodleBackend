package com.example.demo.Security;

import com.example.demo.Models.User;
import io.github.cdimascio.dotenv.Dotenv;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

public class JwtUtil {

    public static String generateToken(User user) {

        return Jwts.builder()
                .subject(user.getUser_id().toString())
                .expiration(new Date(System.currentTimeMillis() + 900_000)) // 15 minutes.
                .signWith(getSigningKey())
                .compact();

    }

    public static String generateRefreshToken(User user) {

           LocalDate date =
                   LocalDate.now().plusDays(365);
           ZoneId defaultZoneId = ZoneId.systemDefault();

        return Jwts.builder()
                .subject(user.getUser_id().toString())
                .expiration(Date.from(date.atStartOfDay(defaultZoneId).toInstant())) // 365 days
                .signWith(getSigningKey())
                .compact();

    }

    public static Claims getClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

    }

    public static boolean isTokenValid(String token) {
        return !isExpired(token);
    }

    private static boolean isExpired(String token) {

        return getClaims(token).getExpiration()
                .before(new Date());

    }

    private record CachedKey(String raw, SecretKey key) {}

    private static volatile CachedKey cachedKey;

    public static SecretKey getSigningKey() {
        String rawKey = resolveSigningKey();
        CachedKey current = cachedKey;
        if (current != null && current.raw().equals(rawKey)) {
            return current.key();
        }
        byte[] array = Decoders.BASE64.decode(rawKey);
        SecretKey key = Keys.hmacShaKeyFor(array);
        cachedKey = new CachedKey(rawKey, key);
        return key;
    }

    private static String resolveSigningKey() {
        String key = System.getenv("SIGNING_KEY");
        if (key == null || key.isBlank()) {
            key = System.getProperty("SIGNING_KEY");
        }
        if (key == null || key.isBlank()) {
            key = Dotenv.configure()
                    .ignoreIfMissing()
                    .load()
                    .get("SIGNING_KEY");
        }
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "SIGNING_KEY is not configured in environment variables, system properties, or .env"
            );
        }
        return key;
    }

}
