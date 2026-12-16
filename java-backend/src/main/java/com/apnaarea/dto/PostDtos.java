package com.apnaarea.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

public class PostDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreatePostRequest {
        @NotBlank(message = "Post text is required")
        @Size(min = 1, max = 5000, message = "Post text must be between 1 and 5000 characters")
        private String text;

        private String imageUrl;

        @NotBlank(message = "Neighborhood ID is required")
        private String neighborhoodId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdatePostRequest {
        @NotBlank(message = "Post text is required")
        @Size(min = 1, max = 5000, message = "Post text must be between 1 and 5000 characters")
        private String text;

        private String imageUrl;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReportRequest {
        @NotBlank(message = "Reason is required")
        private String reason;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PostResponse {
        private UUID id;
        private UUID neighborhoodId;
        private UUID userId;
        private String authorName;
        private String authorAvatarUrl;
        private String text;
        private String imageUrl;
        private Boolean isHidden;
        private Integer reportsCount;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GenericResponse {
        private String message;
    }
}
