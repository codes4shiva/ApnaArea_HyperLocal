package com.apnaarea.service;

import com.apnaarea.domain.Membership;
import com.apnaarea.domain.Neighborhood;
import com.apnaarea.domain.Post;
import com.apnaarea.domain.User;
import com.apnaarea.dto.PostDtos;
import com.apnaarea.repository.MembershipRepository;
import com.apnaarea.repository.NeighborhoodRepository;
import com.apnaarea.repository.PostRepository;
import com.apnaarea.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final NeighborhoodRepository neighborhoodRepository;
    private final MembershipRepository membershipRepository;

    @Override
    public PostDtos.PostResponse create(PostDtos.CreatePostRequest request, UUID creatorId) {
        User author = userRepository.findById(creatorId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        UUID neighborhoodId = UUID.fromString(request.getNeighborhoodId());
        Neighborhood neighborhood = neighborhoodRepository.findById(neighborhoodId)
                .orElseThrow(() -> new IllegalArgumentException("Neighborhood not found"));

        // Verify user is a member of the neighborhood
        Membership membership = membershipRepository.findByUserIdAndNeighborhoodId(creatorId, neighborhoodId)
                .orElseThrow(() -> new IllegalStateException("User is not a member of this neighborhood"));

        Post post = Post.builder()
                .neighborhood(neighborhood)
                .user(author)
                .text(request.getText())
                .imageUrl(request.getImageUrl())
                .isHidden(false)
                .reportsCount(0)
                .build();

        Post savedPost = postRepository.save(post);
        return toResponse(savedPost);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostDtos.PostResponse> listByNeighborhood(UUID neighborhoodId, String searchQuery) {
        List<Post> posts = postRepository.findByNeighborhoodIdOrderByCreatedAtDesc(neighborhoodId);

        return posts.stream()
                .filter(p -> !p.getIsHidden()) // Exclude hidden posts
                .filter(p -> searchQuery == null || p.getText().toLowerCase().contains(searchQuery.toLowerCase()))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PostDtos.PostResponse get(UUID id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));
        return toResponse(post);
    }

    @Override
    public PostDtos.PostResponse update(UUID postId, PostDtos.UpdatePostRequest request, UUID userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));

        // Only author can update
        if (!post.getUser().getId().equals(userId)) {
            throw new IllegalStateException("Only post author can update this post");
        }

        post.setText(request.getText());
        post.setImageUrl(request.getImageUrl());

        Post updatedPost = postRepository.save(post);
        return toResponse(updatedPost);
    }

    @Override
    public void delete(UUID postId, UUID userId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));

        // Check if user is author or moderator
        boolean isAuthor = post.getUser().getId().equals(userId);
        if (!isAuthor) {
            // Could add moderator check here if needed
            throw new IllegalStateException("Only post author can delete this post");
        }

        postRepository.deleteById(postId);
    }

    @Override
    public boolean report(UUID postId, UUID reporterId, String reason) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));

        // Increment report count
        post.setReportsCount(post.getReportsCount() + 1);

        // Auto-hide if 5+ reports
        boolean autoHidden = false;
        if (post.getReportsCount() >= 5) {
            post.setIsHidden(true);
            autoHidden = true;
        }

        postRepository.save(post);
        return autoHidden;
    }

    private PostDtos.PostResponse toResponse(Post post) {
        return PostDtos.PostResponse.builder()
                .id(post.getId())
                .neighborhoodId(post.getNeighborhood().getId())
                .userId(post.getUser().getId())
                .authorName(post.getUser().getName())
                .authorAvatarUrl(post.getUser().getAvatarUrl())
                .text(post.getText())
                .imageUrl(post.getImageUrl())
                .isHidden(post.getIsHidden())
                .reportsCount(post.getReportsCount())
                .createdAt(post.getCreatedAt())
                .build();
    }
}
