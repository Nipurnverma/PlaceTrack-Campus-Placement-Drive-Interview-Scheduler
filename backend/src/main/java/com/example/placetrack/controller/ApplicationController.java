package com.example.placetrack.controller;

import com.example.placetrack.dto.ApiDtos.*;
import com.example.placetrack.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApplicationController {
    private final ApplicationService service;
    public ApplicationController(ApplicationService service) { this.service = service; }
    @PostMapping("/applications") @ResponseStatus(HttpStatus.CREATED)
    public ApplicationView apply(@Valid @RequestBody ApplyRequest request, @RequestHeader(value = "X-User-Id", required = false) Long actorId) {
        return service.apply(request, actorId);
    }
    @GetMapping("/applications")
    public List<ApplicationView> list(@RequestParam(required = false) Long driveId,
                                      @RequestParam(required = false) Long studentId,
                                      @RequestHeader(value = "X-User-Id", required = false) Long actorId) {
        return service.list(driveId, studentId, actorId);
    }
    @PutMapping("/applications/{id}/move")
    public ApplicationView move(@PathVariable Long id, @Valid @RequestBody MoveApplicationRequest request,
                                @RequestHeader("X-User-Id") Long actorId) { return service.move(id, request, actorId); }
    @PutMapping("/applications/{id}/withdraw")
    public ApplicationView withdraw(@PathVariable Long id, @RequestHeader("X-User-Id") Long actorId) { return service.withdraw(id, actorId); }
    @PostMapping(value = "/drives/{id}/scores", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ScoreUploadResult uploadScores(@PathVariable Long id, @RequestParam Long roundId,
                                          @RequestParam BigDecimal cutoff, @RequestPart("file") MultipartFile file,
                                          @RequestHeader("X-User-Id") Long actorId) {
        return service.uploadScores(id, roundId, cutoff, file, actorId);
    }
    @PostMapping("/drives/{id}/results/publish")
    public Map<String, Object> publish(@PathVariable Long id, @RequestParam Long roundId,
                                        @RequestHeader("X-User-Id") Long actorId) {
        return service.publishResults(id, roundId, actorId);
    }
}
