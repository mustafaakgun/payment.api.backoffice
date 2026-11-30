package com.payment.backoffice.access.domain;

import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ForbiddenOperationException;
import com.payment.common.core.util.Guard;

import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * An authority (yetki) users hold: the menu entries its holders see. Endpoints name the authorities that may call
 * them ({@link ApiEndpoint}). {@value #ADMIN} holds every menu entry and is kept by migrations only.
 */
public final class Authority {

    public static final String ADMIN = "ADMIN";
    private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9_]{1,49}");

    private final Long id;
    private final String code;
    private String name;
    private String description;
    private boolean enabled;
    private Set<String> menus;
    private final Integer version;

    private Authority(Long id, String code, String name, String description, boolean enabled, Set<String> menus,
                      Integer version) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.enabled = enabled;
        this.menus = new TreeSet<>(menus);
        this.version = version;
    }

    /** A new, enabled authority; its menus are checked against the catalog. */
    public static Authority create(String code, String name, String description, Set<String> menus,
                                   MenuCatalog catalog) {
        Guard.notBlank(code, "code");
        Guard.check(CODE.matcher(code).matches(), "access.authority-code.invalid",
                "authority code must be 2-50 upper case letters, digits or '_', starting with a letter");
        Guard.check(!ADMIN.equals(code), "access.admin-authority-locked", ADMIN + " is kept by migrations only");
        catalog.checkGrants(menus);
        return new Authority(null, code, name(name), description(description), true, menus, null);
    }

    /** Rebuilds a stored authority; no validation, the stored state is trusted. */
    public static Authority restore(Long id, String code, String name, String description, boolean enabled,
                                    Set<String> menus, Integer version) {
        return new Authority(id, code, name, description, enabled, menus, version);
    }

    /** Replaces everything but the code. {@value #ADMIN} cannot be changed here. */
    public void change(String name, String description, boolean enabled, Set<String> menus,
                       Integer expectedVersion, MenuCatalog catalog) {
        if (ADMIN.equals(code)) {
            throw new ForbiddenOperationException("access.admin-authority-locked",
                    ADMIN + " holds every menu entry and is kept by migrations only");
        }
        Guard.notNull(expectedVersion, "version");
        if (!expectedVersion.equals(version)) {
            throw new ConflictException("access.version.stale",
                    "the authority was changed in the meantime (version " + version + "): read it again");
        }
        catalog.checkGrants(menus);
        this.name = name(name);
        this.description = description(description);
        this.enabled = enabled;
        this.menus = new TreeSet<>(menus);
    }

    private static String name(String name) {
        Guard.notBlank(name, "name");
        Guard.check(name.length() <= 200, "access.authority-name.too-long", "name must be at most 200 characters");
        return name.trim();
    }

    private static String description(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        Guard.check(description.length() <= 500, "access.description.too-long",
                "description must be at most 500 characters");
        return description;
    }

    public Long id() { return id; }
    public String code() { return code; }
    public String name() { return name; }
    public String description() { return description; }
    public boolean enabled() { return enabled; }
    public Set<String> menus() { return Set.copyOf(menus); }
    public Integer version() { return version; }

    /** The token authority ({@code auth:<CODE>}) an endpoint names to allow this authority's holders ({@link ApiEndpoint}). */
    public static String granted(String code) {
        return ApiEndpoint.AUTHORITY_PREFIX + code;
    }
}
