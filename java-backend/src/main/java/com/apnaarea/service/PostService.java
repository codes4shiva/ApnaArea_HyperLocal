package com.apnaarea.service;

import com.apnaarea.dto.PostDtos;

import java.util.List;
import java.util.UUID;

public interface PostService {

    /**
     * Create a new post in a neighborhood.
     * Creator becomes the author.
     */
    PostDtos.PostResponse create(PostDtos.CreatePostRequest request, UUID creatorId);

    /**
     * List posts for a neighborhood (excludes hidden posts).
     * Optionally filtered by search query.
     * Sorted by creation date (newest first).
     */
    List<PostDtos.PostResponse> listByNeighborhood(UUID neighborhoodId, String searchQuery);

    /**
     * Get a single post by ID.
     */
    PostDtos.PostResponse get(UUID id);

    /**
     * Update a post (only author can update).
     */
    PostDtos.PostResponse update(UUID postId, PostDtos.UpdatePostRequest request, UUID userId);

    /**
     * Delete a post (only author or moderator can delete).
     */
    void delete(UUID postId, UUID userId);

    /**
     * Report a post (increment report count, auto-hide if 5+).
     * Returns true if post was auto-hidden.
     */
    boolean report(UUID postId, UUID reporterId, String reason);
}
