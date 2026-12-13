package com.reitta.reconciliation.controller;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.reitta.reconciliation.dto.PaymentWebhookRequest;
import com.reitta.reconciliation.dto.ReconciliationResultResponse;
import com.reitta.reconciliation.security.WebhookSignatureVerifier;
import com.reitta.reconciliation.service.ReconciliationService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private final ReconciliationService reconciliation;
    private final WebhookSignatureVerifier signatures;
    private final ObjectReader paymentReader;
    private final Validator validator;

    public WebhookController(
            ReconciliationService reconciliation, WebhookSignatureVerifier signatures,
            ObjectMapper mapper, Validator validator) {
        this.reconciliation = reconciliation;
        this.signatures = signatures;
        this.paymentReader = mapper.readerFor(PaymentWebhookRequest.class)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.validator = validator;
    }

    @PostMapping(value = "/payments", consumes = MediaType.APPLICATION_JSON_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true, content = @Content(schema = @Schema(implementation = PaymentWebhookRequest.class)))
    public ReconciliationResultResponse receivePayment(
            @RequestHeader(name = "X-Webhook-Signature", required = false) String signature,
            @RequestHeader(name = "X-Merchant-Ruc", defaultValue = "${app.webhook.default-merchant-ruc}") String ruc,
            @RequestBody(required = false) byte[] rawBody) throws JsonProcessingException {
        byte[] body = rawBody == null ? new byte[0] : rawBody;
        Long merchantId = signatures.verify(ruc, signature, body);
        String payload = new String(body, StandardCharsets.UTF_8);
        PaymentWebhookRequest request = paymentReader.readValue(payload);
        if (request == null) {
            throw MismatchedInputException.from((JsonParser) null, PaymentWebhookRequest.class,
                    "El cuerpo debe contener un pago.");
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        return reconciliation.processWebhook(request, payload, merchantId);
    }
}
