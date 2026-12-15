package com.apnaarea.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "pincodes", indexes = {
    @Index(name = "idx_pincodes_district", columnList = "district"),
    @Index(name = "idx_pincodes_state", columnList = "state")
})
public class Pincode {

    @Id
    private String pincode;

    private String area;

    private String district;

    private String state;

    private BigDecimal lat;

    private BigDecimal lon;

    @Column(nullable = false, updatable = false)
    private Instant fetchedAt;

    @PrePersist
    protected void onCreate() {
        if (fetchedAt == null) {
            fetchedAt = Instant.now();
        }
    }

}
