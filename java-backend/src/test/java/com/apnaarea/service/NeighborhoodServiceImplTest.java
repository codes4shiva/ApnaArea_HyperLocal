package com.apnaarea.service;

import com.apnaarea.domain.Membership;
import com.apnaarea.domain.MembershipRole;
import com.apnaarea.domain.Neighborhood;
import com.apnaarea.domain.User;
import com.apnaarea.domain.UserRole;
import com.apnaarea.dto.NeighborhoodDtos;
import com.apnaarea.repository.MembershipRepository;
import com.apnaarea.repository.NeighborhoodRepository;
import com.apnaarea.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NeighborhoodServiceImplTest {

    @Mock private NeighborhoodRepository neighborhoodRepository;
    @Mock private MembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;

    private NeighborhoodServiceImpl service;

    private final UUID creatorId = UUID.randomUUID();
    private final UUID neighborhoodId = UUID.randomUUID();

    private User creator;
    private Neighborhood neighborhood;

    @BeforeEach
    void setUp() {
        service = new NeighborhoodServiceImpl(neighborhoodRepository, membershipRepository, userRepository);

        creator = User.builder()
                .id(creatorId)
                .name("Alice")
                .email("alice@example.com")
                .passwordHash("hash")
                .emailVerified(true)
                .role(UserRole.USER)
                .build();

        neighborhood = Neighborhood.builder()
                .id(neighborhoodId)
                .name("Green Park")
                .pincode("110016")
                .createdBy(creatorId)
                .isDemo(false)
                .createdAt(Instant.now())
                .build();
    }

    // ── create ───────────────────────────────────────────────────────────────

    @Test
    void create_success_savesNeighborhoodAndMembership() {
        when(neighborhoodRepository.save(any(Neighborhood.class))).thenReturn(neighborhood);
        when(userRepository.findById(creatorId)).thenReturn(Optional.of(creator));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(inv -> {
            Membership m = inv.getArgument(0);
            m = Membership.builder()
                    .id(UUID.randomUUID()).user(m.getUser())
                    .neighborhood(m.getNeighborhood()).role(m.getRole())
                    .createdAt(Instant.now()).build();
            return m;
        });
        when(membershipRepository.findByNeighborhoodId(neighborhoodId))
                .thenReturn(List.of(mock(Membership.class)));

        NeighborhoodDtos.CreateNeighborhoodRequest request =
                NeighborhoodDtos.CreateNeighborhoodRequest.builder()
                        .name("Green Park").pincode("110016").build();

        NeighborhoodDtos.NeighborhoodResponse response = service.create(request, creatorId);

        assertThat(response.getName()).isEqualTo("Green Park");
        assertThat(response.getMemberCount()).isEqualTo(1);
        verify(neighborhoodRepository).save(any(Neighborhood.class));
        verify(membershipRepository).save(argThat(m -> m.getRole() == MembershipRole.MODERATOR));
    }

    @Test
    void create_userNotFound_throws() {
        when(neighborhoodRepository.save(any())).thenReturn(neighborhood);
        when(userRepository.findById(creatorId)).thenReturn(Optional.empty());

        NeighborhoodDtos.CreateNeighborhoodRequest request =
                NeighborhoodDtos.CreateNeighborhoodRequest.builder().name("X").build();

        assertThatThrownBy(() -> service.create(request, creatorId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("User not found");
    }

    // ── get ──────────────────────────────────────────────────────────────────

    @Test
    void get_notFound_throws() {
        when(neighborhoodRepository.findById(neighborhoodId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(neighborhoodId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Neighborhood not found");
    }

    @Test
    void get_found_returnsMemberCount() {
        when(neighborhoodRepository.findById(neighborhoodId)).thenReturn(Optional.of(neighborhood));
        when(membershipRepository.findByNeighborhoodId(neighborhoodId))
                .thenReturn(List.of(mock(Membership.class), mock(Membership.class)));

        NeighborhoodDtos.NeighborhoodResponse response = service.get(neighborhoodId);

        assertThat(response.getMemberCount()).isEqualTo(2);
    }

    // ── join ─────────────────────────────────────────────────────────────────

    @Test
    void join_success_roleIsResident() {
        UUID joinerID = UUID.randomUUID();
        User joiner = User.builder().id(joinerID).name("Bob")
                .email("bob@example.com").passwordHash("h").emailVerified(true)
                .role(UserRole.USER).build();

        when(neighborhoodRepository.findById(neighborhoodId)).thenReturn(Optional.of(neighborhood));
        when(membershipRepository.findByUserIdAndNeighborhoodId(joinerID, neighborhoodId))
                .thenReturn(Optional.empty());
        when(userRepository.findById(joinerID)).thenReturn(Optional.of(joiner));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(inv -> {
            Membership m = inv.getArgument(0);
            return Membership.builder().id(UUID.randomUUID()).user(m.getUser())
                    .neighborhood(m.getNeighborhood()).role(m.getRole())
                    .createdAt(Instant.now()).build();
        });

        NeighborhoodDtos.MembershipResponse response = service.join(neighborhoodId, joinerID);

        assertThat(response.getRole()).isEqualTo(MembershipRole.RESIDENT);
        assertThat(response.getNeighborhoodId()).isEqualTo(neighborhoodId);
    }

    @Test
    void join_duplicate_throws409() {
        UUID joinerID = UUID.randomUUID();
        when(neighborhoodRepository.findById(neighborhoodId)).thenReturn(Optional.of(neighborhood));
        when(membershipRepository.findByUserIdAndNeighborhoodId(joinerID, neighborhoodId))
                .thenReturn(Optional.of(mock(Membership.class)));

        assertThatThrownBy(() -> service.join(neighborhoodId, joinerID))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Already a member");
    }

    @Test
    void join_unknownNeighborhood_throws() {
        when(neighborhoodRepository.findById(neighborhoodId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.join(neighborhoodId, creatorId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Neighborhood not found");
    }

    // ── leave ────────────────────────────────────────────────────────────────

    @Test
    void leave_notMember_throws() {
        UUID userId = UUID.randomUUID();
        when(neighborhoodRepository.existsById(neighborhoodId)).thenReturn(true);
        when(membershipRepository.findByUserIdAndNeighborhoodId(userId, neighborhoodId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.leave(neighborhoodId, userId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Not a member");
    }

    @Test
    void leave_success_deletesCalled() {
        Membership membership = mock(Membership.class);
        when(neighborhoodRepository.existsById(neighborhoodId)).thenReturn(true);
        when(membershipRepository.findByUserIdAndNeighborhoodId(creatorId, neighborhoodId))
                .thenReturn(Optional.of(membership));

        service.leave(neighborhoodId, creatorId);

        verify(membershipRepository).delete(membership);
    }

    // ── list ─────────────────────────────────────────────────────────────────

    @Test
    void list_filterByPincode_delegatesToRepository() {
        when(neighborhoodRepository.findByPincode("110016")).thenReturn(List.of(neighborhood));
        when(membershipRepository.findByNeighborhoodId(neighborhoodId))
                .thenReturn(Collections.emptyList());

        List<NeighborhoodDtos.NeighborhoodResponse> results = service.list("110016", null);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getPincode()).isEqualTo("110016");
    }

    @Test
    void list_filterByQ_casInsensitive() {
        when(neighborhoodRepository.findAll()).thenReturn(List.of(neighborhood));
        when(membershipRepository.findByNeighborhoodId(neighborhoodId))
                .thenReturn(Collections.emptyList());

        List<NeighborhoodDtos.NeighborhoodResponse> results = service.list(null, "GREEN");

        assertThat(results).hasSize(1);
    }

    @Test
    void list_filterByQ_noMatch_returnsEmpty() {
        when(neighborhoodRepository.findAll()).thenReturn(List.of(neighborhood));

        List<NeighborhoodDtos.NeighborhoodResponse> results = service.list(null, "ZZZZZZ");

        assertThat(results).isEmpty();
    }
}
