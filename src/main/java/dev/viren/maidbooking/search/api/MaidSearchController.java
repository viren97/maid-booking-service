package dev.viren.maidbooking.search.api;

import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.search.MaidSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.ZoneId;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/maids")
@Tag(name = "Maids", description = "Onboard maids and look them up")
public class MaidSearchController {

    private final MaidSearchService searchService;
    private final ZoneId zone;

    public MaidSearchController(MaidSearchService searchService, AppProperties properties) {
        this.searchService = searchService;
        this.zone = properties.zoneId();
    }

    @GetMapping
    @Operation(summary = "Search maids who offer a service in a locality and are free for every requested slot",
            description = "Give either one slot (startAt) or a repeating slot (daysOfWeek, startTime, fromDate, "
                    + "untilDate); both need durationMinutes. Results are sorted best-rated first.")
    @ApiResponse(responseCode = "200", description = "Matching maids (possibly empty)")
    @ApiResponse(responseCode = "400", description = "Invalid or ambiguous parameters",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<MaidSummaryResponse> search(@Valid @ParameterObject SearchMaidsQuery query) {
        return searchService.search(query.toCriteria(zone)).stream()
                .map(maid -> MaidSummaryResponse.from(maid, query.serviceType()))
                .toList();
    }
}
