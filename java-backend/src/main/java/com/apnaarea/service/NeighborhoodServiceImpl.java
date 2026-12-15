package com.apnaarea.service;

import com.apnaarea.domain.Membership;
import com.apnaarea.domain.MembershipRole;
import com.apnaarea.domain.Neighborhood;
import com.apnaarea.domain.User;
import com.apnaarea.dto.NeighborhoodDtos;
import com.apnaarea.repository.MembershipRepository;
import com.apnaarea.repository.NeighborhoodRepository;
import com.apnaarea.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NeighborhoodServiceImpl implements NeighborhoodService {

    private final NeighborhoodRepository neighborhoodRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;

    @Override
    public NeighborhoodDtos.NeighborhoodResponse create(NeighborhoodDtos.CreateNeighborhoodRequest request, UUID creatorId) {
        Neighborhood neighborhood = Neighborhood.builder()
                .name(request.getName().trim())
                .description(request.getDescription())
                .pincode(request.getPincode())
                .createdBy(creatorId)
                .isDemo(false)
                .build();
        neighborhood = neighborhoodRepository.save(neighborhood);

        // Auto-enroll creator as MODERATOR
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Membership membership = Membership.builder()
                .user(creator)
                .neighborhood(neighborhood)
                .role(MembershipRole.MODERATOR)
                .build();
        membershipRepository.save(membership);

        log.debug("Neighborhood {} created by user {}", neighborhood.getId(), creatorId);

        long memberCount = membershipRepository.findByNeighborhoodId(neighborhood.getId()).size();
        return toNeighborhoodResponse(neighborhood, memberCount);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NeighborhoodDtos.NeighborhoodResponse> list(String pincode, String q) {
        List<Neighborhood> results;

        if (pincode != null && !pincode.isBlank()) {
            results = neighborhoodRepository.findByPincode(pincode.trim());
        } else {
            results = neighborhoodRepository.findAll();
        }

        // In-memory name filter (case-insensitive) — suitable for current scale
        if (q != null && !q.isBlank()) {
            String lower = q.trim().toLowerCase();
            results = results.stream()
                    .filter(n -> n.getName().toLowerCase().contains(lower))
                    .toList();
        }

        return results.stream()
                .map(n -> {
                    long count = membershipRepository.findByNeighborhoodId(n.getId()).size();
                    return toNeighborhoodResponse(n, count);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NeighborhoodDtos.NeighborhoodResponse get(UUID id) {
        Neighborhood n = neighborhoodRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Neighborhood not found"));
        long count = membershipRepository.findByNeighborhoodId(id).size();
        return toNeighborhoodResponse(n, count);
    }

    @Override
    public NeighborhoodDtos.MembershipResponse join(UUID neighborhoodId, UUID userId) {
        Neighborhood neighborhood = neighborhoodRepository.findById(neighborhoodId)
                .orElseThrow(() -> new IllegalArgumentException("Neighborhood not found"));

        Optional<Membership> existing = membershipRepository.findByUserIdAndNeighborhoodId(userId, neighborhoodId);
        if (existing.isPresent()) {
            throw new IllegalStateException("Already a member of this neighborhood");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Membership membership = Membership.builder()
                .user(user)
                .neighborhood(neighborhood)
                .role(MembershipRole.RESIDENT)
                .build();
        membership = membershipRepository.save(membership);

        return toMembershipResponse(membership);
    }

    @Override
    public void leave(UUID neighborhoodId, UUID userId) {
        // Verify neighborhood exists
        if (!neighborhoodRepository.existsById(neighborhoodId)) {
            throw new IllegalArgumentException("Neighborhood not found");
        }

        Membership membership = membershipRepository
                .findByUserIdAndNeighborhoodId(userId, neighborhoodId)
                .orElseThrow(() -> new IllegalArgumentException("Not a member of this neighborhood"));

        membershipRepository.delete(membership);
        log.debug("User {} left neighborhood {}", userId, neighborhoodId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NeighborhoodDtos.MemberResponse> listMembers(UUID neighborhoodId) {
        if (!neighborhoodRepository.existsById(neighborhoodId)) {
            throw new IllegalArgumentException("Neighborhood not found");
        }
        return membershipRepository.findByNeighborhoodId(neighborhoodId).stream()
                .map(this::toMemberResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NeighborhoodDtos.MembershipResponse> listMyMemberships(UUID userId) {
        return membershipRepository.findByUserId(userId).stream()
                .map(this::toMembershipResponse)
                .toList();
    }

    // ── mappers ──────────────────────────────────────────────────────────────

    private NeighborhoodDtos.NeighborhoodResponse toNeighborhoodResponse(Neighborhood n, long memberCount) {
        return NeighborhoodDtos.NeighborhoodResponse.builder()
                .id(n.getId())
                .name(n.getName())
                .description(n.getDescription())
                .pincode(n.getPincode())
                .createdBy(n.getCreatedBy())
                .createdAt(n.getCreatedAt())
                .memberCount(memberCount)
                .build();
    }

    private NeighborhoodDtos.MembershipResponse toMembershipResponse(Membership m) {
        return NeighborhoodDtos.MembershipResponse.builder()
                .id(m.getId())
                .userId(m.getUser().getId())
                .neighborhoodId(m.getNeighborhood().getId())
                .neighborhoodName(m.getNeighborhood().getName())
                .role(m.getRole())
                .createdAt(m.getCreatedAt())
                .build();
    }

    private NeighborhoodDtos.MemberResponse toMemberResponse(Membership m) {
        User u = m.getUser();
        return NeighborhoodDtos.MemberResponse.builder()
                .membershipId(m.getId())
                .userId(u.getId())
                .userName(u.getName())
                .userAvatarUrl(u.getAvatarUrl())
                .role(m.getRole())
                .joinedAt(m.getCreatedAt())
                .build();
    }
}
