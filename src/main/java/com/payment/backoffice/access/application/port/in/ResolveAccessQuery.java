package com.payment.backoffice.access.application.port.in;

import java.util.List;
import java.util.Optional;

/** The access of a user, as every request needs it (cached briefly; changes evict the cache at once). */
public interface ResolveAccessQuery {

    /** Empty when there is no backoffice user of that name. */
    Optional<CurrentAccess> resolve(String username);

    /** The user's menu: granted menus and the groups that hold them. */
    List<MenuItemView> menu(String username);
}
