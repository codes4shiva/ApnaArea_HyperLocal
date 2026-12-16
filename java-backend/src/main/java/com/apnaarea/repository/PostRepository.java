package com.apnaarea.repository;

import com.apnaarea.domain.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PostRepository extends JpaRepository<Post, UUID> {
    List<Post> findByNeighborhoodIdOrderByCreatedAtDesc(UUID neighborhoodId);
    List<Post> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Post> findByUserIdAndNeighborhoodId(UUID userId, UUID neighborhoodId);
}
