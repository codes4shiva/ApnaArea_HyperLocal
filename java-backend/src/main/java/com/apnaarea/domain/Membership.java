package com.apnaarea.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "memberships", indexes = {
    @Index(name = "idx_memberships_user", columnList = "user_id"),
    @Index(name = "idx_memberships_neighborhood", columnList = "neighborhood_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uq_user_neighborhood", columnNames = {"user_id", "neighborhood_id"})
})
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "neighborhood_id", nullable = false)
    private Neighborhood neighborhood;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private MembershipRole role = MembershipRole.RESIDENT;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

}
