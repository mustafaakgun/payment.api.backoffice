package com.payment.backoffice.access.application;

import com.payment.common.core.exception.ApplicationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** 503 - the identity provider's user directory cannot be reached or answered unexpectedly. Message hidden. */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class DirectoryUnavailableException extends ApplicationException {

    public DirectoryUnavailableException(String message, Throwable cause) {
        super("access.directory-unavailable", message, cause);
    }
}
