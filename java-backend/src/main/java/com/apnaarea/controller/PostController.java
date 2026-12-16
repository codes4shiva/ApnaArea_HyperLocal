package com.apnaarea.controller;

import com.apnaarea.dto.PostDtos;
import com.apnaarea.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /**
     * Create a new post in a neighborhood.
     * Authenticated user becomes the post author.
     */
    @PostMapping
    public ResponseEntity<PostDtos.PostResponse> create(
            @Valid @RequestBody PostDtos.CreatePostRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.create(request, userId));
    }

    /**
     * Get posts for a neighborhood.
     * Filters: excludes hidden posts, optionally filters by search query.
     * Sorted by creation date (newest first).
     */
    @GetMapping
    public ResponseEntity<List<PostDtos.PostResponse>> list(
            @RequestParam UUID neighborhoodId,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(postService.listByNeighborhood(neighborhoodId, q));
    }

    /**
     * Get a single post by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<PostDtos.PostResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(postService.get(id));
    }

    /**
     * Update a post (only by author).
     */
    @PutMapping("/{id}")
    public ResponseEntity<PostDtos.PostResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody PostDtos.UpdatePostRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(postService.update(id, request, userId));
    }

    /**
     * Delete a post (only by author or moderator).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        postService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Report a post.
     * Increments report count; auto-hides if 5+ reports.
     */
    @PostMapping("/{id}/report")
    public ResponseEntity<PostDtos.GenericResponse> report(
            @PathVariable UUID id,
            @Valid @RequestBody PostDtos.ReportRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getName());
        boolean autoHidden = postService.report(id, userId, request.getReason());
        String msg = autoHidden ? "Post reported and auto-hidden." : "Post reported.";
        return ResponseEntity.ok(PostDtos.GenericResponse.builder()
                .message(msg)
                .build());
    }
}
