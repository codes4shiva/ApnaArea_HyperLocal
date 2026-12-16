package com.apnaarea.dto;

import com.apnaarea.domain.MembershipRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

public class NeighborhoodDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateNeighborhoodRequest {
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 255, message = "Name must be between 2 and 255 characters")
        private String name;

        @Size(max = 2000, message = "Description must be at most 2000 characters")
        private String description;

        @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Pincode must be a valid 6-digit Indian pincode")
        private String pincode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NeighborhoodResponse {
        private UUID id;
        private String name;
        private String description;
        private String pincode;
        private UUID createdBy;
        private Instant createdAt;
        private long memberCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MembershipResponse {
        private UUID id;
        private UUID userId;
        private UUID neighborhoodId;
        private String neighborhoodName;
        private MembershipRole role;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MemberResponse {
        private UUID membershipId;
        private UUID userId;
        private String userName;
        private String userAvatarUrl;
        private MembershipRole role;
        private Instant joinedAt;
    }
}
