package dev.viren.maidbooking.search.api;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.MaidRepository;
import dev.viren.maidbooking.schedule.AvailabilityService;
import dev.viren.maidbooking.schedule.Reservation;
import dev.viren.maidbooking.support.TestData;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MaidSearchControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MaidRepository maids;
    @Autowired
    private AvailabilityService availability;

    private String locality;
    private Maid asha;

    @BeforeEach
    void onboardAMaidInAFreshLocality() {
        locality = "test-" + UUID.randomUUID();   // isolates this test from data other tests leave in the context
        asha = maids.save(TestData.maid("asha-" + UUID.randomUUID(), locality, 4.6,
                Gender.FEMALE, Set.of(), "300.00"));
    }

    @Test
    void search_singleSlot_returnsFreeMaidWithRateForTheService() throws Exception {
        mvc.perform(get("/api/v1/maids")
                        .param("locality", locality)
                        .param("serviceType", "CLEANING")
                        .param("startAt", "2026-12-09T10:00:00+05:30")
                        .param("durationMinutes", "60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(asha.id()))
                .andExpect(jsonPath("$[0].hourlyRate").value("300.00"));
    }

    @Test
    void search_repeatingSlotWithOneBusyDate_excludesTheMaid() throws Exception {
        availability.reserve(asha, List.of(new Reservation("o1", visit(MONDAY.plusDays(2), "09:00", "11:00"))));

        mvc.perform(get("/api/v1/maids")
                        .param("locality", locality)
                        .param("serviceType", "CLEANING")
                        .param("daysOfWeek", "MONDAY,WEDNESDAY")
                        .param("startTime", "09:00")
                        .param("durationMinutes", "120")
                        .param("fromDate", "2026-12-07")
                        .param("untilDate", "2026-12-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem(asha.id()))));
    }

    @Test
    void search_bothSingleAndRepeatingSlot_returns400() throws Exception {
        mvc.perform(get("/api/v1/maids")
                        .param("locality", locality)
                        .param("serviceType", "CLEANING")
                        .param("startAt", "2026-12-09T10:00:00+05:30")
                        .param("daysOfWeek", "MONDAY")
                        .param("durationMinutes", "60"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void search_missingServiceType_returns400WithFieldError() throws Exception {
        mvc.perform(get("/api/v1/maids").param("locality", locality).param("durationMinutes", "60"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("serviceType")));
    }
}
