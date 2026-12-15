package com.apnaarea.mapper;

import com.apnaarea.domain.Follow;
import com.apnaarea.domain.Block;
import com.apnaarea.domain.Conversation;
import com.apnaarea.domain.Message;
import com.apnaarea.dto.SocialDtos.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Mapper(componentModel = "spring")
public interface SocialMapper {

    FollowResponse toDto(Follow follow);
    
    BlockResponse toDto(Block block);

    @Mapping(target = "otherParticipantName", ignore = true)
    @Mapping(target = "otherParticipantAvatar", ignore = true)
    ConversationResponse toDto(Conversation conversation);

    @Mapping(source = "conversation.id", target = "conversationId")
    MessageResponse toDto(Message message);

    default LocalDateTime map(Instant value) {
        return value == null ? null : LocalDateTime.ofInstant(value, ZoneId.systemDefault());
    }

    default Instant map(LocalDateTime value) {
        return value == null ? null : value.atZone(ZoneId.systemDefault()).toInstant();
    }
}
