package dev.viren.maidbooking.maid.api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MaidControllerTest {

    private static final String ASHA = """
            {"name": "Asha", "gender": "FEMALE", "locality": "Koramangala", "rating": 4.6,
             "skills": ["deep-cleaning"],
             "services": [{"serviceType": "CLEANING", "hourlyRate": "300.00"}],
             "availability": [{"day": "MONDAY", "from": "08:00", "to": "10:00"},
                              {"day": "MONDAY", "from": "10:00", "to": "14:00"}]}
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void onboard_validRequest_returns201WithLocationAndMergedWindows() throws Exception {
        mvc.perform(post("/api/v1/maids").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/maids/")))
                .andExpect(jsonPath("$.locality").value("koramangala"))
                .andExpect(jsonPath("$.services[0].hourlyRate").value("300.00"))
                .andExpect(jsonPath("$.availability.length()").value(1))
                .andExpect(jsonPath("$.availability[0].from").value("08:00"))
                .andExpect(jsonPath("$.availability[0].to").value("14:00"));
    }

    @Test
    void onboard_missingFields_returns400WithCodeAndFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/maids").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"rating\": 7}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field",
                        containsInAnyOrder("name", "gender", "locality", "rating", "services", "availability")));
    }

    @Test
    void onboard_windowEndingBeforeItStarts_returns400() throws Exception {
        String request = ASHA.replace("\"from\": \"10:00\", \"to\": \"14:00\"", "\"from\": \"14:00\", \"to\": \"10:00\"");

        mvc.perform(post("/api/v1/maids").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void onboard_malformedJson_returns400WithCode() throws Exception {
        mvc.perform(post("/api/v1/maids").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void get_unknownMaid_returns404WithCode() throws Exception {
        mvc.perform(get("/api/v1/maids/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Maid does-not-exist not found"));
    }
}
