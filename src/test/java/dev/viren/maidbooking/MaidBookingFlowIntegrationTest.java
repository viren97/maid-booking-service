package dev.viren.maidbooking;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.viren.maidbooking.support.FixedClockConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The copy-paste walkthrough in docs/API.md, step for step, over HTTP. If this passes, the docs are right. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
class MaidBookingFlowIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions pay(String bookingId, String key, String vpa) throws Exception {
        return mvc.perform(post("/api/v1/bookings/" + bookingId + "/payments").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", key)
                .content("{\"instrument\": {\"method\": \"UPI\", \"vpa\": \"" + vpa + "\"}}"));
    }

    private static String id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void onboardSearchBookPayCancel() throws Exception {
        String locality = "Koramangala-" + UUID.randomUUID();   // keeps search results to this test's maid

        // 1. Onboard a maid (Mon–Sat 08:00–14:00)
        String maid = id(postJson("/api/v1/maids", """
                {"name": "Asha", "gender": "FEMALE", "locality": "%s", "rating": 4.6, "skills": ["deep-cleaning"],
                 "services": [{"serviceType": "CLEANING", "hourlyRate": "300.00"},
                              {"serviceType": "COOKING", "hourlyRate": "400.00"}],
                 "availability": [{"day": "MONDAY", "from": "08:00", "to": "14:00"},
                                  {"day": "TUESDAY", "from": "08:00", "to": "14:00"},
                                  {"day": "WEDNESDAY", "from": "08:00", "to": "14:00"},
                                  {"day": "THURSDAY", "from": "08:00", "to": "14:00"},
                                  {"day": "FRIDAY", "from": "08:00", "to": "14:00"},
                                  {"day": "SATURDAY", "from": "08:00", "to": "14:00"}]}
                """.formatted(locality)).andExpect(status().isCreated()));

        // 2. Search: free on 9 Dec 10:00–11:00
        mvc.perform(get("/api/v1/maids").param("locality", locality).param("serviceType", "CLEANING")
                        .param("startAt", "2026-12-09T10:00:00+05:30").param("durationMinutes", "60").param("minRating", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(maid));

        // 3. Another customer books 9 Dec 10:00–11:00
        String scheduled = id(postJson("/api/v1/bookings", """
                {"type": "SCHEDULED", "customerId": "cust-7", "maidId": "%s", "serviceType": "CLEANING",
                 "startAt": "2026-12-09T10:00:00+05:30", "durationMinutes": 60}
                """.formatted(maid)).andExpect(status().isCreated()));

        // 4. Mondays + Wednesdays clashes on 9 Dec: nothing booked
        String recurring = """
                {"type": "RECURRING", "customerId": "cust-42", "maidId": "%s", "serviceType": "CLEANING",
                 "recurrence": {"daysOfWeek": [%s], "startTime": "09:00", "durationMinutes": 120,
                                "fromDate": "2026-12-07", "untilDate": "2026-12-30"}}
                """;
        postJson("/api/v1/bookings", recurring.formatted(maid, "\"MONDAY\", \"WEDNESDAY\""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflicts[0].startAt").value("2026-12-09T09:00:00+05:30"));

        // 5. Mondays only: 4 visits at ₹600
        String booking = id(postJson("/api/v1/bookings", recurring.formatted(maid, "\"MONDAY\""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.occurrences.length()").value(4))
                .andExpect(jsonPath("$.totalAmount").value("2400.00")));

        // 6. Pay every unpaid visit by UPI
        String payment = id(pay(booking, "pay-recurring-1", "cust42@okicici")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.amount").value("2400.00")));

        // 7. Same request again: 200, same payment
        pay(booking, "pay-recurring-1", "cust42@okicici")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(payment));

        // 8. Declined payment for the scheduled booking: visit stays pending
        pay(scheduled, "pay-scheduled-1", "fail@upi")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAILED"));
        mvc.perform(get("/api/v1/bookings/" + scheduled)).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));

        // 9. Cancel 14 Dec: full refund (more than 24h away)
        String visit = JsonPath.read(mvc.perform(get("/api/v1/bookings/" + booking)).andReturn().getResponse()
                .getContentAsString(), "$.occurrences[1].id");
        mvc.perform(post("/api/v1/bookings/" + booking + "/occurrences/" + visit + "/cancellations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cancelledOccurrenceIds[0]").value(visit))
                .andExpect(jsonPath("$.refunds[0].amount").value("600.00"))
                .andExpect(jsonPath("$.refunds[0].status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.bookingStatus").value("CONFIRMED"));

        // 10. Cancel the rest of the series
        mvc.perform(post("/api/v1/bookings/" + booking + "/cancellations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cancelledOccurrenceIds.length()").value(3))
                .andExpect(jsonPath("$.refunds[*].amount", everyItem(is("600.00"))))
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"));

        // The freed Monday slots show the maid as available again
        mvc.perform(get("/api/v1/maids").param("locality", locality).param("serviceType", "CLEANING")
                        .param("startAt", "2026-12-14T09:00:00+05:30").param("durationMinutes", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(maid)));
    }
}
