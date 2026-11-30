package com.payment.backoffice.access.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
  * What a user may do today: the enabled authorities the user holds today, and the union of their menu entries. A
 * disabled user may do nothing; a user who must change the password may only do that.
 */
public record UserAccess(BackofficeUser user, List<AuthorityGrant> authorities, Set<String> menus) {

    /** An authority the user holds today, and until when. */
    public record AuthorityGrant(String code, String name, LocalDate validTo) {
    }

    public UserAccess {
        authorities = List.copyOf(authorities);
        menus = Set.copyOf(menus);

    }

    public static UserAccess of(BackofficeUser user, Collection<UserAuthority> authorities,
                                Map<String, Authority> authoritiesByCode, LocalDate today) {
        Set<String> menus = new TreeSet<>();

        List<AuthorityGrant> grants = new ArrayList<>();
        for (UserAuthority userAuthority : authorities) {
            Authority authority = authoritiesByCode.get(userAuthority.authorityCode());
            if (authority == null || !authority.enabled() || !userAuthority.isValidOn(today)) {
                continue;
            }
            menus.addAll(authority.menus());

            grants.add(new AuthorityGrant(authority.code(), authority.name(), userAuthority.validTo()));
        }
        grants.sort(Comparator.comparing(AuthorityGrant::code));
        boolean works = user.enabled() && !user.passwordChangeRequired();
        return new UserAccess(user, grants, works ? menus : Set.of());
    }

    /** May work at all: enabled and not waiting for a password change. */
    public boolean works() {
        return user.enabled() && !user.passwordChangeRequired();
    }

    /** The token authorities of the user's authorities, as the endpoints name them ({@link ApiEndpoint}); none while the user may not work. */
    public Set<String> endpointAuthorities() {
        if (!works()) {
            return Set.of();
        }
        Set<String> granted = new TreeSet<>();
        authorities.forEach(grant -> granted.add(Authority.granted(grant.code())));
        return granted;
    }
}
