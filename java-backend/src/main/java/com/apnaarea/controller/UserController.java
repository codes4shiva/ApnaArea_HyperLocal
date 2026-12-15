package com.apnaarea.controller;

import com.apnaarea.dto.NeighborhoodDtos;
import com.apnaarea.service.NeighborhoodService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final NeighborhoodService neighborhoodService;

    /**
     * List all neighborhood memberships for the authenticated user.
     */
    @GetMapping("/me/memberships")
    public ResponseEntity<List<NeighborhoodDtos.MembershipResponse>> myMemberships(
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(neighborhoodService.listMyMemberships(userId));
    }
}
