package dev.viren.maidbooking.maid.api;

import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.MaidService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/maids")
@Tag(name = "Maids", description = "Onboard maids and look them up")
public class MaidController {

    private final MaidService maidService;

    public MaidController(MaidService maidService) {
        this.maidService = maidService;
    }

    @PostMapping
    @Operation(summary = "Onboard a maid with her services, hourly rates and weekly working hours")
    @ApiResponse(responseCode = "201", description = "Maid created")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<MaidResponse> onboard(@Valid @RequestBody OnboardMaidRequest request) {
        Maid maid = maidService.onboard(request.toRegistration());
        return ResponseEntity.created(URI.create("/api/v1/maids/" + maid.id())).body(MaidResponse.from(maid));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a maid by id")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "Unknown maid",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public MaidResponse get(@PathVariable String id) {
        return MaidResponse.from(maidService.get(id));
    }
}
