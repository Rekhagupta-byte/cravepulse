package com.cravepulse.payment;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class RazorpaySignatureVerifier {

    public boolean verifyCheckoutSignature(String razorpayOrderId, String razorpayPaymentId,
                                           String providedSignature, String keySecret) {
        if (razorpayOrderId == null || razorpayPaymentId == null || providedSignature == null) {
            return false;
        }
        String payload = razorpayOrderId + "|" + razorpayPaymentId;
        String expected = hmacSha256Hex(payload, keySecret);
        return constantTimeEquals(expected, providedSignature);
    }

    public boolean verifyWebhookSignature(String rawBody, String providedSignature, String webhookSecret) {
        if (rawBody == null || providedSignature == null || webhookSecret == null) {
            return false;
        }
        String expected = hmacSha256Hex(rawBody, webhookSecret);
        return constantTimeEquals(expected, providedSignature);
    }

    public String hmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec spec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(spec);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 calculation failed", ex);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8));
    }
}
