package dev.viren.maidbooking.booking.api;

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
class BookingControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MaidRepository maids;

    private String maidId;

    @BeforeEach
    void onboardFreshMaid() {
        maidId = maids.save(TestData.maid("asha-" + UUID.randomUUID())).id();
    }

    private ResultActions book(String json) throws Exception {
        return mvc.perform(post("/api/v1/bookings").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String recurring(String days) {
        return """
                {"type": "RECURRING", "customerId": "cust-42", "maidId": "%s", "serviceType": "CLEANING",
                 "recurrence": {"daysOfWeek": [%s], "startTime": "09:00", "durationMinutes": 120,
                                "fromDate": "2026-12-07", "untilDate": "2026-12-30"}}
                """.formatted(maidId, days);
    }

    private String scheduledOnDec9() {
        return """
                {"type": "SCHEDULED", "customerId": "cust-7", "maidId": "%s", "serviceType": "CLEANING",
                 "startAt": "2026-12-09T10:00:00+05:30", "durationMinutes": 60}
                """.formatted(maidId);
    }

    @Test
    void create_recurringMondaysAndWednesdays_returns201WithEightPricedVisits() throws Exception {
        book(recurring("\"MONDAY\", \"WEDNESDAY\""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/bookings/")))
                .andExpect(jsonPath("$.type").value("RECURRING"))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.totalAmount").value("4800.00"))
                .andExpect(jsonPath("$.occurrences.length()").value(8))
                .andExpect(jsonPath("$.occurrences[0].startAt").value("2026-12-07T09:00:00+05:30"))
                .andExpect(jsonPath("$.occurrences[0].price").value("600.00"))
                .andExpect(jsonPath("$.occurrences[0].status").value("PENDING_PAYMENT"));
    }

    @Test
    void create_recurringClashingWithScheduledVisit_returns409ListingTheDate() throws Exception {
        book(scheduledOnDec9()).andExpect(status().isCreated());

        book(recurring("\"MONDAY\", \"WEDNESDAY\""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"))
                .andExpect(jsonPath("$.conflicts.length()").value(1))
                .andExpect(jsonPath("$.conflicts[0].startAt").value("2026-12-09T09:00:00+05:30"))
                .andExpect(jsonPath("$.conflicts[0].endAt").value("2026-12-09T11:00:00+05:30"));

        book(recurring("\"MONDAY\"")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value("2400.00"));
    }

    @Test
    void get_returnsTheBookingCreated() throws Exception {
        String body = book(scheduledOnDec9()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get("/api/v1/bookings/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.occurrences[0].endAt").value("2026-12-09T11:00:00+05:30"));
    }

    @Test
    void create_unknownType_returns400() throws Exception {
        book("{\"type\": \"MONTHLY\", \"customerId\": \"c\", \"maidId\": \"%s\", \"serviceType\": \"CLEANING\"}"
                .formatted(maidId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void create_scheduledMissingStartAt_returns400WithFieldError() throws Exception {
        book("{\"type\": \"SCHEDULED\", \"customerId\": \"c\", \"maidId\": \"%s\", \"serviceType\": \"CLEANING\", \"durationMinutes\": 60}"
                .formatted(maidId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("startAt"));
    }

    @Test
    void create_unknownMaid_returns404() throws Exception {
        book(scheduledOnDec9().replace(maidId, "ghost"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
