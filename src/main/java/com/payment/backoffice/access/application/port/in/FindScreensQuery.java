package com.payment.backoffice.access.application.port.in;

import java.util.Set;

public interface FindScreensQuery {

    ScreenCatalogView catalog();

    /** Screen keys and permission codes that exist (the code's annotations are checked against these). */
    Set<String> screenKeys();

    Set<String> permissionCodes();
}
