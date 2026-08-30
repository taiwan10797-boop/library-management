package com.library.exception;

/**
 * 不符合續借條件（例如身份不可續借、已逾期等）。
 */
public class RenewalNotAllowedException extends LibraryException {

    public RenewalNotAllowedException(String message) {
        super(message);
    }
}
