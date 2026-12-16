package com.apnaarea.controller;

import com.apnaarea.dto.NeighborhoodDtos;
import com.apnaarea.service.NeighborhoodService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/neighborhoods")
@RequiredArgsConstructor
public class NeighborhoodController {

    private final NeighborhoodService neighborhoodService;

    /**
     * Create a neighborhood. The authenticated user becomes a MODERATOR member automatically.
     */
    @PostMapping
    public ResponseEntity<NeighborhoodDtos.NeighborhoodResponse> create(
            @Valid @RequestBody NeighborhoodDtos.CreateNeighborhoodRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(neighborhoodService.create(request, userId));
    }

    /**
     * List/search neighborhoods. Both filters are optional.
     */
    @GetMapping
    public ResponseEntity<List<NeighborhoodDtos.NeighborhoodResponse>> list(
            @RequestParam(required = false) String pincode,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(neighborhoodService.list(pincode, q));
    }

    /**
     * Get a single neighborhood by id.
     */
    @GetMapping("/{id}")
    public ResponseEntity<NeighborhoodDtos.NeighborhoodResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(neighborhoodService.get(id));
    }

    /**
     * Join a neighborhood as a RESIDENT.
     */
    @PostMapping("/{id}/join")
    public ResponseEntity<NeighborhoodDtos.MembershipResponse> join(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(neighborhoodService.join(id, userId));
    }

    /**
     * Leave a neighborhood.
     */
    @DeleteMapping("/{id}/leave")
    public ResponseEntity<Void> leave(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        neighborhoodService.leave(id, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * List all members of a neighborhood.
     */
    @GetMapping("/{id}/members")
    public ResponseEntity<List<NeighborhoodDtos.MemberResponse>> listMembers(@PathVariable UUID id) {
        return ResponseEntity.ok(neighborhoodService.listMembers(id));
    }
}
