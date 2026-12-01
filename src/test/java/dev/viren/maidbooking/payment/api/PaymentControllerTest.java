package dev.viren.maidbooking.payment.api;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.viren.maidbooking.maid.MaidRepository;
import dev.viren.maidbooking.support.FixedClockConfig;
import dev.viren.maidbooking.support.TestData;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
class PaymentControllerTest {

    private static final String UPI = "{\"instrument\": {\"method\": \"UPI\", \"vpa\": \"cust42@okicici\"}}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MaidRepository maids;

    private String bookingId;

    @BeforeEach
    void bookMondays() throws Exception {
        String maidId = maids.save(TestData.maid("asha-" + UUID.randomUUID())).id();
        String body = mvc.perform(post("/api/v1/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                        {"type": "RECURRING", "customerId": "cust-42", "maidId": "%s", "serviceType": "CLEANING",
                         "recurrence": {"daysOfWeek": ["MONDAY"], "startTime": "09:00", "durationMinutes": 120,
                                        "fromDate": "2026-12-07", "untilDate": "2026-12-30"}}
                        """.formatted(maidId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        bookingId = JsonPath.read(body, "$.id");
    }

    private ResultActions pay(String key, String json) throws Exception {
        return mvc.perform(post("/api/v1/bookings/" + bookingId + "/payments")
                .contentType(MediaType.APPLICATION_JSON).header("Idempotency-Key", key).content(json));
    }

    @Test
    void pay_returns201AndBookingBecomesConfirmed() throws Exception {
        String key = UUID.randomUUID().toString();
        String body = pay(key, UPI)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/payments/")))
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.amount").value("2400.00"))
                .andExpect(jsonPath("$.method").value("UPI"))
                .andExpect(jsonPath("$.occurrenceIds.length()").value(4))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(get("/api/v1/bookings/" + bookingId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.occurrences[0].paymentId").value((String) JsonPath.read(body, "$.id")));
        mvc.perform(get("/api/v1/payments/" + JsonPath.read(body, "$.id")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId));
    }

    @Test
    void pay_sameKeyTwice_secondIs200WithSamePayment() throws Exception {
        String key = UUID.randomUUID().toString();
        String first = pay(key, UPI).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        pay(key, UPI)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((String) JsonPath.read(first, "$.id")));
    }

    @Test
    void pay_sameKeyDifferentBody_returns422() throws Exception {
        String key = UUID.randomUUID().toString();
        pay(key, UPI).andExpect(status().isCreated());

        pay(key, UPI.replace("cust42@okicici", "other@okicici"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void pay_declined_returns201WithFailedStatus() throws Exception {
        pay(UUID.randomUUID().toString(), UPI.replace("cust42@okicici", "fail@upi"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureReason").value("Declined by mock gateway"));
        mvc.perform(get("/api/v1/bookings/" + bookingId)).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void pay_withoutIdempotencyKey_returns400() throws Exception {
        mvc.perform(post("/api/v1/bookings/" + bookingId + "/payments").contentType(MediaType.APPLICATION_JSON).content(UPI))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void pay_cardWithoutToken_returns400() throws Exception {
        pay(UUID.randomUUID().toString(), "{\"instrument\": {\"method\": \"CARD\"}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("instrument.cardToken"));
    }

    @Test
    void pay_alreadyPaid_returns409() throws Exception {
        pay(UUID.randomUUID().toString(), UPI).andExpect(status().isCreated());

        pay(UUID.randomUUID().toString(), UPI)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ILLEGAL_STATE_TRANSITION"));
    }
}
