package com.payment.backoffice.access.application.port.in;

import java.util.List;

/**
 * Users and their authorities. {@code actor} is the administrator doing it: nobody changes their own
 * authorities or disables themselves, and the last administrator stays one.
 */
public interface ManageUsersUseCase {

    CreatedUser create(CreateUserCommand command);

    UserView update(String username, UpdateUserCommand command, String actor);

    /** Replaces all authorities of the user. */
    UserView replaceAuthorities(String username, List<UserAuthorityCommand> authorities, String actor);

    /** A new temporary password ({@code LOCAL} users), shown once; the user must change it at the next login. */
    String resetPassword(String username);
}
