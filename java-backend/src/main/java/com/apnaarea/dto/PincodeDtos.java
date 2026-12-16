package com.apnaarea.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

public class PincodeDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PincodeResponse {
        private String pincode;
        private String area;
        private String district;
        private String state;
        private BigDecimal lat;
        private BigDecimal lon;
        /** true if data was served from the local cache (pincodes table) */
        private boolean cached;
    }
}
