package com.apnaarea.repository;

import com.apnaarea.domain.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    
    @Query("SELECT c FROM Conversation c WHERE (c.initiator.id = :u1 AND c.recipient.id = :u2) OR (c.initiator.id = :u2 AND c.recipient.id = :u1)")
    Optional<Conversation> findConversationBetween(@Param("u1") UUID u1, @Param("u2") UUID u2);

    @Query("SELECT c FROM Conversation c WHERE c.initiator.id = :userId OR c.recipient.id = :userId ORDER BY c.createdAt DESC")
    List<Conversation> findAllByParticipant(@Param("userId") UUID userId);
}
