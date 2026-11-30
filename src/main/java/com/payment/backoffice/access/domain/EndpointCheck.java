package com.payment.backoffice.access.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The stored authorities against the code, at startup (nothing is written):
 *
 * @param stale        restricted endpoints that are no longer in the code - a changed path or a removed method; if the
 *                     path changed, the new one is open until it is restricted again
 * @param unrestricted endpoints of the code without authorities, open to every user who may work
 * @param closed       endpoints of the access module without authorities (nobody may call them)
 */
public record EndpointCheck(List<String> stale, List<String> unrestricted, List<String> closed) {

    /** {@code codeKeys}: {@link ApiEndpoint#key(String, String)} of every endpoint in the code. */
    public static EndpointCheck of(Collection<ApiEndpoint> stored, Collection<String> codeKeys) {
        Map<String, ApiEndpoint> byKey = stored.stream()
                .collect(Collectors.toMap(ApiEndpoint::key, Function.identity()));
        Set<String> inCode = Set.copyOf(codeKeys);
        List<String> stale = byKey.keySet().stream().filter(key -> !inCode.contains(key)).sorted().toList();
        List<String> withoutRows = inCode.stream().filter(key -> !byKey.containsKey(key)).sorted().toList();
        return new EndpointCheck(stale,
                withoutRows.stream().filter(key -> !isProtectedKey(key)).toList(),
                withoutRows.stream().filter(EndpointCheck::isProtectedKey).toList());
    }

    private static boolean isProtectedKey(String key) {
        return ApiEndpoint.isProtected(key.substring(key.indexOf(' ') + 1));
    }
}
