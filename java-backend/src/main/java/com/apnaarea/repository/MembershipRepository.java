package com.apnaarea.repository;

import com.apnaarea.domain.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MembershipRepository extends JpaRepository<Membership, UUID> {
    Optional<Membership> findByUserIdAndNeighborhoodId(UUID userId, UUID neighborhoodId);
    boolean existsByUserIdAndNeighborhoodId(UUID userId, UUID neighborhoodId);
    List<Membership> findByUserId(UUID userId);
    List<Membership> findByNeighborhoodId(UUID neighborhoodId);
}
