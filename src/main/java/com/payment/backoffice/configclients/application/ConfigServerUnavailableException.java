package com.payment.backoffice.configclients.application;

import com.payment.common.core.exception.ApplicationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 503 - the config-server (or the token for it) cannot be reached, or it refused the backoffice's service account.
 * The message is logged, not returned.
 */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class ConfigServerUnavailableException extends ApplicationException {

    public ConfigServerUnavailableException(String message, Throwable cause) {
        super("config-clients.config-server-unavailable", message, cause);
    }
}
