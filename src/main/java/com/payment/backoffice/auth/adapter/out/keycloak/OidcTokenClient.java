package com.payment.backoffice.auth.adapter.out.keycloak;

import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * Declarative client for the identity provider's OpenID Connect endpoints
 * (base URL {@code <issuer>/protocol/openid-connect}). Bodies are form-encoded, as the OAuth2 spec requires.
 */
@HttpExchange
interface OidcTokenClient {

    /** Token endpoint: password and refresh_token grants. */
    @PostExchange(url = "/token", contentType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    OidcTokenResponse token(@RequestBody MultiValueMap<String, String> form);

    /** Ends the user's session at the identity provider and revokes its refresh token. */
    @PostExchange(url = "/logout", contentType = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    void logout(@RequestBody MultiValueMap<String, String> form);
}
