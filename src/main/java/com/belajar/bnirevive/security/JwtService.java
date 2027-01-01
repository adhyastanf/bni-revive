package com.belajar.bnirevive.security;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JwtService {
    private static final String ISSUER = "bni-revive";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Value("${app.token.secret}")
    private String secret;

    @Value("${app.token.expiration-seconds:3600}")
    private long expirationSeconds;

    @Value("${app.token.refresh-expiration-seconds:2592000}")
    private long refreshExpirationSeconds;

    @PostConstruct
    void validateConfiguration() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("APP_TOKEN_SECRET must contain at least 32 bytes");
        }
        if (expirationSeconds < 60) {
            throw new IllegalStateException("app.token.expiration-seconds must be at least 60");
        }
        if (refreshExpirationSeconds < 60) {
            throw new IllegalStateException("app.token.refresh-expiration-seconds must be at least 60");
        }
    }

    public IssuedToken issueEmployee(UserPrincipal principal) {
        return issueEmployee(principal, TokenPurpose.ACCESS);
    }

    public IssuedToken issueEmployeeRefresh(UserPrincipal principal) {
        return issueEmployee(principal, TokenPurpose.REFRESH);
    }

    private IssuedToken issueEmployee(UserPrincipal principal, TokenPurpose purpose) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "EMPLOYEE");
        claims.put("employeeId", principal.employeeId());
        claims.put("username", principal.username());
        claims.put("role", principal.role());
        claims.put("branchId", principal.branchId());
        return issue(claims, purpose);
    }

    public IssuedToken issueMerchant(MerchantPrincipal principal) {
        return issueMerchant(principal, TokenPurpose.ACCESS);
    }

    public IssuedToken issueMerchantRefresh(MerchantPrincipal principal) {
        return issueMerchant(principal, TokenPurpose.REFRESH);
    }

    private IssuedToken issueMerchant(MerchantPrincipal principal, TokenPurpose purpose) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "MERCHANT");
        claims.put("merchantId", principal.merchantId());
        claims.put("username", principal.username());
        claims.put("merchantCode", principal.merchantCode());
        return issue(claims, purpose);
    }

    public ParsedToken parseAndValidateAccess(String token) {
        ParsedToken parsed = parseAndValidate(token);
        if (parsed.purpose() != TokenPurpose.ACCESS) {
            throw new InvalidTokenException("Access token required", null);
        }
        return parsed;
    }

    public ParsedToken parseAndValidateRefresh(String token) {
        ParsedToken parsed = parseAndValidate(token);
        if (parsed.purpose() != TokenPurpose.REFRESH) {
            throw new InvalidTokenException("Refresh token required", null);
        }
        return parsed;
    }

    private ParsedToken parseAndValidate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) throw new IllegalArgumentException("Malformed JWT");

            Map<String, Object> header = objectMapper.readValue(DECODER.decode(parts[0]), new TypeReference<>() {});
            if (!"HS256".equals(header.get("alg")) || !"JWT".equals(header.get("typ"))) {
                throw new IllegalArgumentException("Unsupported JWT header");
            }

            byte[] expected = sign(parts[0] + "." + parts[1]);
            byte[] actual = DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) throw new IllegalArgumentException("Invalid JWT signature");

            Map<String, Object> claims = objectMapper.readValue(DECODER.decode(parts[1]), new TypeReference<>() {});
            long now = clock.instant().getEpochSecond();
            if (!ISSUER.equals(claims.get("iss")) || !(claims.get("exp") instanceof Number exp) || exp.longValue() <= now) {
                throw new IllegalArgumentException("Expired or invalid JWT");
            }
            if (!(claims.get("iat") instanceof Number issuedAt) || issuedAt.longValue() > now + 60) {
                throw new IllegalArgumentException("Invalid JWT issued-at time");
            }

            String type = stringClaim(claims, "type");
            String username = stringClaim(claims, "username");
            TokenPurpose purpose = TokenPurpose.valueOf(stringClaim(claims, "purpose"));
            if ("EMPLOYEE".equals(type)) {
                return new ParsedToken(type, username,
                        new UserPrincipal(longClaim(claims, "employeeId"), username,
                                stringClaim(claims, "role"), nullableLongClaim(claims, "branchId")), null,
                        exp.longValue(), purpose);
            }
            if ("MERCHANT".equals(type)) {
                return new ParsedToken(type, username, null,
                        new MerchantPrincipal(longClaim(claims, "merchantId"), username,
                                stringClaim(claims, "merchantCode")), exp.longValue(), purpose);
            }
            throw new IllegalArgumentException("Unknown principal type");
        } catch (Exception e) {
            throw new InvalidTokenException("Invalid bearer token", e);
        }
    }

    private IssuedToken issue(Map<String, Object> claims, TokenPurpose purpose) {
        try {
            long issuedAt = clock.instant().getEpochSecond();
            long expiresAt = issuedAt + (purpose == TokenPurpose.ACCESS
                    ? expirationSeconds : refreshExpirationSeconds);
            claims.put("purpose", purpose.name());
            claims.put("iss", ISSUER);
            claims.put("iat", issuedAt);
            claims.put("exp", expiresAt);
            String header = ENCODER.encodeToString(objectMapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = ENCODER.encodeToString(objectMapper.writeValueAsBytes(claims));
            String signingInput = header + "." + payload;
            String token = signingInput + "." + ENCODER.encodeToString(sign(signingInput));
            return new IssuedToken(token, expiresAt);
        } catch (Exception e) {
            throw new IllegalStateException("Could not issue JWT", e);
        }
    }

    private byte[] sign(String input) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
        return mac.doFinal(input.getBytes(StandardCharsets.US_ASCII));
    }

    private static String stringClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        if (!(value instanceof String text) || text.isBlank()) throw new IllegalArgumentException("Missing JWT claim " + name);
        return text;
    }

    private static Long longClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        if (!(value instanceof Number number)) throw new IllegalArgumentException("Missing JWT claim " + name);
        return number.longValue();
    }

    private static Long nullableLongClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        return value == null ? null : value instanceof Number number ? number.longValue() : null;
    }

    public enum TokenPurpose { ACCESS, REFRESH }
    public record IssuedToken(String value, long expiresAtEpochSecond) {}
    public record ParsedToken(String type, String username, UserPrincipal userPrincipal,
                              MerchantPrincipal merchantPrincipal, long expiresAtEpochSecond,
                              TokenPurpose purpose) {}

    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message, Throwable cause) { super(message, cause); }
    }
}
