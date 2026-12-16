package com.apnaarea.service;

import com.apnaarea.domain.Block;
import com.apnaarea.domain.Conversation;
import com.apnaarea.domain.Follow;
import com.apnaarea.domain.Message;
import com.apnaarea.domain.User;
import com.apnaarea.dto.SocialDtos.*;
import com.apnaarea.mapper.SocialMapper;
import com.apnaarea.repository.BlockRepository;
import com.apnaarea.repository.ConversationRepository;
import com.apnaarea.repository.FollowRepository;
import com.apnaarea.repository.MessageRepository;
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
public class SocialServiceImpl implements SocialService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final SocialMapper socialMapper;

    @Override
    public FollowResponse followUser(UUID followerId, UUID followingId) {
        if (followerId.equals(followingId)) {
            throw new IllegalArgumentException("A user cannot follow themselves.");
        }

        // Verify no active block exists in either direction
        if (blockRepository.existsBlockBetween(followerId, followingId)) {
            throw new IllegalStateException("Following action is restricted due to block constraints.");
        }

        if (followRepository.findByFollowerIdAndFollowingId(followerId, followingId).isPresent()) {
            throw new IllegalStateException("You are already following this user.");
        }

        User follower = userRepository.findById(followerId).orElseThrow(() -> new IllegalArgumentException("Follower not found"));
        User following = userRepository.findById(followingId).orElseThrow(() -> new IllegalArgumentException("Following user not found"));

        Follow follow = Follow.builder()
                .follower(follower)
                .following(following)
                .build();

        Follow saved = followRepository.save(follow);
        return socialMapper.toDto(saved);
    }

    @Override
    public void unfollowUser(UUID followerId, UUID followingId) {
        followRepository.findByFollowerIdAndFollowingId(followerId, followingId)
                .ifPresent(followRepository::delete);
    }

    @Override
    public BlockResponse blockUser(UUID blockerId, UUID blockedId) {
        if (blockerId.equals(blockedId)) {
            throw new IllegalArgumentException("A user cannot block themselves.");
        }

        if (blockRepository.findByBlockerIdAndBlockedId(blockerId, blockedId).isPresent()) {
            throw new IllegalStateException("User is already blocked.");
        }

        // Auto-unfollow in BOTH directions (A blocks B -> unfollow B, and B unfollows A)
        followRepository.findByFollowerIdAndFollowingId(blockerId, blockedId)
                .ifPresent(followRepository::delete);
        followRepository.findByFollowerIdAndFollowingId(blockedId, blockerId)
                .ifPresent(followRepository::delete);

        User blocker = userRepository.findById(blockerId).orElseThrow(() -> new IllegalArgumentException("Blocker not found"));
        User blocked = userRepository.findById(blockedId).orElseThrow(() -> new IllegalArgumentException("Blocked user not found"));

        Block block = Block.builder()
                .blocker(blocker)
                .blocked(blocked)
                .build();

        Block saved = blockRepository.save(block);
        return socialMapper.toDto(saved);
    }

    @Override
    public void unblockUser(UUID blockerId, UUID blockedId) {
        blockRepository.findByBlockerIdAndBlockedId(blockerId, blockedId)
                .ifPresent(blockRepository::delete);
    }

    @Override
    public ConversationResponse getOrCreateConversation(UUID initiatorId, UUID recipientId) {
        if (initiatorId.equals(recipientId)) {
            throw new IllegalArgumentException("Cannot start conversation with yourself.");
        }

        // Check blocking rules
        if (blockRepository.existsBlockBetween(initiatorId, recipientId)) {
            throw new IllegalStateException("Cannot start a conversation. Block is active.");
        }

        Conversation conversation = conversationRepository.findConversationBetween(initiatorId, recipientId)
                .orElseGet(() -> {
                    User initiator = userRepository.findById(initiatorId).orElseThrow(() -> new IllegalArgumentException("Initiator not found"));
                    User recipient = userRepository.findById(recipientId).orElseThrow(() -> new IllegalArgumentException("Recipient not found"));
                    Conversation newConvo = Conversation.builder()
                            .initiator(initiator)
                            .recipient(recipient)
                            .build();
                    return conversationRepository.save(newConvo);
                });

        return socialMapper.toDto(conversation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationResponse> getConversationsForUser(UUID userId) {
        return conversationRepository.findAllByParticipant(userId).stream()
                .map(convo -> {
                    ConversationResponse dto = socialMapper.toDto(convo);
                    // Add mock metadata or retrieve user details to populate name/avatar in a real integration
                    UUID otherId = convo.getInitiator().getId().equals(userId) ? convo.getRecipient().getId() : convo.getInitiator().getId();
                    dto.setOtherParticipantName("User " + otherId.toString().substring(0, 8));
                    dto.setOtherParticipantAvatar("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&q=80&w=100");
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    public MessageResponse sendMessage(UUID conversationId, UUID senderId, String content) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found."));

        // Enforce conversation freeze if any blocking exists
        if (blockRepository.existsBlockBetween(conversation.getInitiator().getId(), conversation.getRecipient().getId())) {
            throw new IllegalStateException("Conversation is frozen because one of the participants is blocked.");
        }

        User sender = userRepository.findById(senderId).orElseThrow(() -> new IllegalArgumentException("Sender not found"));

        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .content(content)
                .isRead(false)
                .build();

        Message saved = messageRepository.save(message);
        return socialMapper.toDto(saved);
    }

    @Override
    public List<MessageResponse> getMessagesInConversation(UUID conversationId, UUID requesterId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found."));

        // Check if requester is a participant
        if (!conversation.getInitiator().getId().equals(requesterId) && !conversation.getRecipient().getId().equals(requesterId)) {
            throw new SecurityException("You are not authorized to view this conversation.");
        }

        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);

        // Mark unread messages received by requester as read
        messages.stream()
                .filter(m -> !m.getSender().getId().equals(requesterId) && !m.getIsRead())
                .forEach(m -> m.setIsRead(true));

        return messages.stream()
                .map(socialMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfile(UUID userId, UUID viewerId) {
        // Business Rule: B cannot view A's profile if there is a block active
        boolean isBlocked = blockRepository.existsBlockBetween(userId, viewerId);
        if (isBlocked && !userId.equals(viewerId)) {
            throw new SecurityException("Access to this profile has been restricted.");
        }

        long followerCount = followRepository.findByFollowingId(userId).size();
        long followingCount = followRepository.findByFollowerId(userId).size();
        boolean isFollowing = followRepository.findByFollowerIdAndFollowingId(viewerId, userId).isPresent();

        return UserProfileResponse.builder()
                .userId(userId)
                .name("Resident " + userId.toString().substring(0, 8))
                .email("verified.resident@apnaarea.org")
                .bio("Active Resident Member")
                .followerCount(followerCount)
                .followingCount(followingCount)
                .isFollowing(isFollowing)
                .isBlocked(blockRepository.findByBlockerIdAndBlockedId(viewerId, userId).isPresent())
                .build();
    }
}
