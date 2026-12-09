package com.campusmind.common;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * token = base64url("userId:role:exp") + "." + hex(HMAC-SHA256("userId:role:exp", SECRET))
 * 有效期 7 天, exp 为 epoch 秒。
 */
@Component
public class TokenUtil {

    private static final String SECRET = "campusmind-secret-2026";
    private static final long EXPIRE_SECONDS = 7L * 24 * 3600;

    public String generate(int userId, String role) {
        long exp = System.currentTimeMillis() / 1000 + EXPIRE_SECONDS;
        String payload = userId + ":" + role + ":" + exp;
        String b64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return b64 + "." + hmacHex(payload);
    }

    public LoginUser verify(String token) {
        try {
            int dot = token.indexOf('.');
            if (dot <= 0 || dot == token.length() - 1) {
                throw new BizException(401, "登录凭证无效");
            }
            String payloadB64 = token.substring(0, dot);
            String sig = token.substring(dot + 1);
            String payload = new String(Base64.getUrlDecoder().decode(payloadB64), StandardCharsets.UTF_8);
            String expect = hmacHex(payload);
            if (!MessageDigest.isEqual(expect.getBytes(StandardCharsets.UTF_8), sig.getBytes(StandardCharsets.UTF_8))) {
                throw new BizException(401, "登录凭证无效");
            }
            String[] parts = payload.split(":");
            if (parts.length != 3) {
                throw new BizException(401, "登录凭证无效");
            }
            long exp = Long.parseLong(parts[2]);
            if (exp < System.currentTimeMillis() / 1000) {
                throw new BizException(401, "登录已过期，请重新登录");
            }
            return new LoginUser(Integer.parseInt(parts[0]), parts[1]);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(401, "登录凭证无效");
        }
    }

    private String hmacHex(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }
}
