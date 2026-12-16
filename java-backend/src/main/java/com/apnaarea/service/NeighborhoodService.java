package com.apnaarea.service;

import com.apnaarea.dto.NeighborhoodDtos;

import java.util.List;
import java.util.UUID;

public interface NeighborhoodService {

    /** Create a neighborhood; creator automatically becomes a MODERATOR member. */
    NeighborhoodDtos.NeighborhoodResponse create(NeighborhoodDtos.CreateNeighborhoodRequest request, UUID creatorId);

    /** List neighborhoods, optionally filtered by pincode and/or a name fragment. */
    List<NeighborhoodDtos.NeighborhoodResponse> list(String pincode, String q);

    /** Get a single neighborhood by id. Throws IllegalArgumentException if not found. */
    NeighborhoodDtos.NeighborhoodResponse get(UUID id);

    /** Join a neighborhood as RESIDENT. Throws IllegalStateException if already a member. */
    NeighborhoodDtos.MembershipResponse join(UUID neighborhoodId, UUID userId);

    /** Leave a neighborhood. Throws IllegalArgumentException if not a member. */
    void leave(UUID neighborhoodId, UUID userId);

    /** List all members of a neighborhood. */
    List<NeighborhoodDtos.MemberResponse> listMembers(UUID neighborhoodId);

    /** List all neighborhoods the given user belongs to. */
    List<NeighborhoodDtos.MembershipResponse> listMyMemberships(UUID userId);
}
