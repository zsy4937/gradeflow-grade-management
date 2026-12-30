package com.zhiji.gradeflow.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Service
public class JwtService {
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final String ISSUER = "gradeflow";
    private static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DEC = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long ttlSeconds;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.ttl-hours:12}") long ttlHours
    ) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlHours * 3600;
    }

    public record JwtPayload(Long uid, String sub, String role, String name, String iss, long iat, long exp) {
    }

    public String create(AuthUser user) {
        long now = Instant.now().getEpochSecond();
        JwtPayload payload = new JwtPayload(user.userId(), user.username(), user.role(), user.realName(),
                ISSUER, now, now + ttlSeconds);
        try {
            String head = ENC.encodeToString(HEADER.getBytes(StandardCharsets.UTF_8));
            String body = ENC.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = head + "." + body;
            return signingInput + "." + ENC.encodeToString(sign(signingInput));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to issue token", e);
        }
    }

    public JwtPayload parse(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("malformed token");
            }
            String signingInput = parts[0] + "." + parts[1];
            byte[] supplied = DEC.decode(parts[2]);
            if (!MessageDigest.isEqual(sign(signingInput), supplied)) {
                throw new IllegalArgumentException("bad signature");
            }
            String json = new String(DEC.decode(parts[1]), StandardCharsets.UTF_8);
            JwtPayload payload = objectMapper.readValue(json, JwtPayload.class);
            if (!ISSUER.equals(payload.iss()) || payload.uid() == null || payload.sub() == null
                    || payload.exp() <= Instant.now().getEpochSecond()) {
                throw new IllegalArgumentException("expired or invalid token");
            }
            return payload;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    private byte[] sign(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to sign token", e);
        }
    }
}
