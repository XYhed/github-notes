package com.foodie.explore.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量 JWT（HS256）实现：签发、校验、解析登录用户。
 */
@Component
public class JwtUtil {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HEADER = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");

    private final byte[] secret;
    private final long expire;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire}") long expire) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expire = expire;
    }

    public String createToken(LoginUser user) {
        try {
            long now = System.currentTimeMillis() / 1000;
            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", String.valueOf(user.getId()));
            claims.put("username", user.getUsername());
            claims.put("nickname", user.getNickname());
            claims.put("role", user.getRole());
            claims.put("iat", now);
            claims.put("exp", now + expire / 1000);
            String payload = encode(MAPPER.writeValueAsString(claims));
            String content = HEADER + "." + payload;
            return content + "." + sign(content);
        } catch (Exception e) {
            throw new IllegalStateException("签发令牌失败", e);
        }
    }

    /**
     * 校验并解析令牌，非法或过期返回 null。
     */
    @SuppressWarnings("unchecked")
    public LoginUser parseToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String expected = sign(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            Map<String, Object> claims = MAPPER.readValue(DECODER.decode(parts[1]), Map.class);
            long exp = ((Number) claims.get("exp")).longValue();
            if (exp < System.currentTimeMillis() / 1000) {
                return null;
            }
            return new LoginUser(
                    Long.valueOf(String.valueOf(claims.get("sub"))),
                    String.valueOf(claims.get("username")),
                    String.valueOf(claims.get("nickname")),
                    String.valueOf(claims.get("role")));
        } catch (Exception e) {
            return null;
        }
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return ENCODER.encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    private static String encode(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}