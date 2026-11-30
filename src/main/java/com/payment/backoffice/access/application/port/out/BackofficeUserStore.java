package com.payment.backoffice.access.application.port.out;

import com.payment.backoffice.access.domain.BackofficeUser;
import com.payment.backoffice.access.domain.UserAuthority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Persistence of users and their authorities. Called inside the application service's transaction. */
public interface BackofficeUserStore {

    Optional<BackofficeUser> findByUsername(String username);

    Page<BackofficeUser> find(String search, Pageable pageable);

    /** Inserts a new user or writes the changes of a stored one; returns the stored state. */
    BackofficeUser save(BackofficeUser user);

    List<UserAuthority> authorities(String username);

    /** Replaces every authority the user holds. */
    void replaceAuthorities(String username, List<UserAuthority> authorities);

    /** Enabled users holding the authority without an end on that day. */
    List<String> openEndedHolders(String authorityCode, LocalDate day);
}
