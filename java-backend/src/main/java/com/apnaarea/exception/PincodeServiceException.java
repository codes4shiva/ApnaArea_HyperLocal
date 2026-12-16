package com.apnaarea.exception;

/**
 * Thrown when the pincode lookup service encounters a transient upstream failure
 * (network outage, server error, temporary unavailability).
 * This is NOT a client input error; the pincode format is valid.
 * Maps to HTTP 503 Service Unavailable.
 */
public class PincodeServiceException extends Exception {
    public PincodeServiceException(String message) {
        super(message);
    }

    public PincodeServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
