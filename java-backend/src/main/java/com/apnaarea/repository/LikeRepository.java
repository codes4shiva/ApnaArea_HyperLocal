package com.apnaarea.repository;

import com.apnaarea.domain.Like;
import com.apnaarea.domain.TargetType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LikeRepository extends JpaRepository<Like, UUID> {
    Optional<Like> findByUserIdAndTargetIdAndTargetType(UUID userId, UUID targetId, TargetType targetType);
    List<Like> findByTargetIdAndTargetType(UUID targetId, TargetType targetType);
    List<Like> findByUserId(UUID userId);
}
