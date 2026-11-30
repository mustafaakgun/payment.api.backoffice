package com.payment.backoffice.access.application.port.in;

/** What a user does on their own account. */
public interface MyAccountUseCase {

    /**
     * Changes the user's own password at the identity provider; ends the "must change the password" state.
     *
     * @throws com.payment.common.core.exception.BusinessRuleException {@code access.wrong-password},
     *                                                                 {@code access.password-policy}
     */
    void changePassword(String username, String currentPassword, String newPassword);
}
