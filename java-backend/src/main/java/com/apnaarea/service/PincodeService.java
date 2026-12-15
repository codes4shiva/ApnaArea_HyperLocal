package com.apnaarea.service;

import com.apnaarea.dto.PincodeDtos;
import com.apnaarea.exception.PincodeServiceException;

public interface PincodeService {

    /**
     * Look up a pincode. Serves from the local cache when available;
     * otherwise fetches from the India Postal API (with retries), persists the result,
     * and returns it. Throws {@link IllegalArgumentException} if the pincode format
     * is invalid or could not be resolved from the API.
     * Throws {@link PincodeServiceException} if upstream APIs are temporarily unavailable.
     */
    PincodeDtos.PincodeResponse lookup(String pincode) throws PincodeServiceException;
}
