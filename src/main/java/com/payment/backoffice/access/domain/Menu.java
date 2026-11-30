package com.payment.backoffice.access.domain;

/**
 * A menu entry. A {@code PAGE} is given to authorities (it shows in their holders' menu); a {@code GROUP} frames the
 * menu. Which endpoints an authority may call is not here but in the endpoints' authorities ({@link ApiEndpoint}).
 */
public record Menu(String key, String parentKey, MenuKind kind, String titleKey, String route, String icon,
                   int sortOrder, boolean management) {

    public boolean grantable() {
        return kind == MenuKind.PAGE;
    }
}
