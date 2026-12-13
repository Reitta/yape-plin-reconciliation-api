package com.reitta.reconciliation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reitta.reconciliation.repository.PaymentTransactionRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reconciliation-integration",
        "app.security.jwt.secret=integration-test-signing-key-32-bytes-minimum"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ReconciliationIntegrationTest {

    private static final String RUC = "20601234567";
    private static final String DEMO_SECRET = "dev-webhook-secret";
    private static final String ORDERS = "/api/v1/orders";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private PaymentTransactionRepository transactions;
    @Autowired private Flyway flyway;

    private String bearer;

    @BeforeEach
    void login() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content("""
                        {"ruc":"%s","apiKey":"%s"}
                        """.formatted(RUC, DEMO_SECRET)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        bearer = "Bearer " + mapper.readTree(body).get("token").asText();
    }

    @Test
    void ordersRequireJwtAndSignedYapePaymentMarksOrderPaid() throws Exception {
        assertThat(flyway.info().applied()).hasSizeGreaterThanOrEqualTo(2);
        mvc.perform(get(ORDERS)).andExpect(status().isUnauthorized());
        mvc.perform(get(ORDERS).header(AUTHORIZATION, bearer)).andExpect(status().isOk());
        String order = createOrder();

        sendWebhook(payment(order, UUID.randomUUID().toString(), "25.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconciliationStatus").value("MATCHED"))
                .andExpect(jsonPath("$.idempotentReplay").value(false));

        assertOrderStatus(order, "PAID");
    }

    @Test
    void replayReturnsSameTransactionWithoutInsertingAnother() throws Exception {
        String order = createOrder();
        String operation = UUID.randomUUID().toString();
        byte[] payment = payment(order, operation, "25.50");
        String original = sendWebhook(payment)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconciliationStatus").value("MATCHED"))
                .andReturn().getResponse().getContentAsString();
        long transactionId = mapper.readTree(original).get("transactionId").asLong();
        long transactionCount = transactions.count();

        sendWebhook(payment)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconciliationStatus").value("DUPLICATE"))
                .andExpect(jsonPath("$.idempotentReplay").value(true))
                .andExpect(jsonPath("$.transactionId").value(is(transactionId), Long.class));

        assertThat(transactions.count()).isEqualTo(transactionCount);
        assertOrderStatus(order, "PAID");
    }

    @Test
    void differentAmountPersistsDiscrepancy() throws Exception {
        String order = createOrder();

        sendWebhook(payment(order, UUID.randomUUID().toString(), "24.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reconciliationStatus").value("AMOUNT_MISMATCH"))
                .andExpect(jsonPath("$.idempotentReplay").value(false));

        assertOrderStatus(order, "DISCREPANCY");
    }

    private String createOrder() throws Exception {
        String body = mvc.perform(post(ORDERS).header(AUTHORIZATION, bearer)
                        .contentType(APPLICATION_JSON).content("""
                        {"merchantRuc":"%s","customerName":"Cliente","expectedAmount":25.50,"currency":"PEN"}
                        """.formatted(RUC)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("orderCode").asText();
    }

    private byte[] payment(String order, String operation, String amount) {
        return """
                {"operationCode":"%s","provider":"YAPE","amount":%s,"senderName":"Cliente",
                 "orderCode":"%s","transactionDate":"2026-01-10T12:00:00"}
                """.formatted(operation, amount, order).getBytes(StandardCharsets.UTF_8);
    }

    private ResultActions sendWebhook(byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(DEMO_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(body));
        return mvc.perform(post("/api/v1/webhooks/payments").contentType(APPLICATION_JSON)
                .header("X-Merchant-Ruc", RUC).header("X-Webhook-Signature", signature).content(body));
    }

    private void assertOrderStatus(String order, String expectedStatus) throws Exception {
        mvc.perform(get(ORDERS + "/{orderCode}", order).header(AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }
}
