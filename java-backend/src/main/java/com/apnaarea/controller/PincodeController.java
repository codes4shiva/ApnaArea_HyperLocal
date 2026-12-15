package com.apnaarea.controller;

import com.apnaarea.dto.PincodeDtos;
import com.apnaarea.exception.PincodeServiceException;
import com.apnaarea.service.PincodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/pincodes")
@RequiredArgsConstructor
public class PincodeController {

    private final PincodeService pincodeService;

    /**
     * Look up details for an Indian pincode.
     * Returns cached data when available; otherwise fetches from the external API with retries.
     * Authentication required (falls under .anyRequest().authenticated() in SecurityConfig).
     *
     * @throws PincodeServiceException if upstream APIs are temporarily unavailable (503)
     * @throws IllegalArgumentException if pincode format is invalid (400) or not found (400)
     */
    @GetMapping("/{pincode}")
    public ResponseEntity<PincodeDtos.PincodeResponse> lookup(@PathVariable String pincode)
            throws PincodeServiceException {
        return ResponseEntity.ok(pincodeService.lookup(pincode));
    }
}
