package com.library.exception;

/**
 * 借閱單已續借過一次，無法再次續借。
 */
public class AlreadyRenewedException extends LibraryException {

    public AlreadyRenewedException(long loanId) {
        super("借閱單 #" + loanId + " 已經續借過一次，無法再次續借");
    }
}
