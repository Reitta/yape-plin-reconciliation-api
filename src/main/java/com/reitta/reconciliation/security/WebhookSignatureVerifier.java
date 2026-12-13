package com.reitta.reconciliation.security;

import com.reitta.reconciliation.entity.Merchant;
import com.reitta.reconciliation.repository.MerchantRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int SIGNATURE_HEX_LENGTH = 64;

    private final MerchantRepository merchants;

    public WebhookSignatureVerifier(MerchantRepository merchants) {
        this.merchants = merchants;
    }

    public Long verify(String ruc, String signature, byte[] body) {
        if (!StringUtils.hasText(signature)) {
            throw new BadCredentialsException("Falta el encabezado X-Webhook-Signature.");
        }

        byte[] provided = parseSignature(signature);
        Merchant merchant = merchants.findByRucAndActiveTrue(ruc)
                .orElseThrow(WebhookSignatureVerifier::invalidSignature);
        byte[] expected = sign(merchant.getWebhookSecret(), body);
        if (!MessageDigest.isEqual(expected, provided)) {
            throw invalidSignature();
        }
        return merchant.getId();
    }

    private static byte[] parseSignature(String signature) {
        if (signature.length() != SIGNATURE_HEX_LENGTH) {
            throw invalidSignature();
        }
        try {
            return HexFormat.of().parseHex(signature);
        } catch (IllegalArgumentException exception) {
            throw invalidSignature();
        }
    }

    private static byte[] sign(String secret, byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return mac.doFinal(body);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No fue posible verificar la firma del webhook.", exception);
        }
    }

    private static BadCredentialsException invalidSignature() {
        return new BadCredentialsException("La firma X-Webhook-Signature es inválida.");
    }
}
