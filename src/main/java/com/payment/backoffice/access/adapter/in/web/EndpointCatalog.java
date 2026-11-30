package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.security.AuthenticatedUser;
import com.payment.backoffice.access.security.PublicEndpoint;
import com.payment.backoffice.access.security.RequiresAccess;
import com.payment.backoffice.access.security.RequiresPermission;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Which endpoint needs what, read from the controllers' annotations: the code is the only place an endpoint's
 * requirement is written, so this list cannot drift from it.
 */
@Component
public class EndpointCatalog {

    /** {@code kind}: SCREEN (with {@code screen} and {@code level}), PERMISSION, AUTHENTICATED, PUBLIC or NONE. */
    public record Endpoint(String methods, String path, String kind, String screen, String level,
                           String permission, String handler) {
    }

    private final RequestMappingHandlerMapping mapping;

    EndpointCatalog(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping) {
        this.mapping = mapping;
    }

    public List<Endpoint> endpoints() {
        List<Endpoint> endpoints = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet()) {
            HandlerMethod method = entry.getValue();
            if (!method.getBeanType().getPackageName().startsWith("com.payment.backoffice")) {
                continue;
            }
            String methods = entry.getKey().getMethodsCondition().getMethods().toString();
            String path = String.join(",", entry.getKey().getPatternValues());
            String handler = method.getBeanType().getSimpleName() + "#" + method.getMethod().getName();
            RequiresAccess access = method.getMethodAnnotation(RequiresAccess.class);
            RequiresPermission permission = method.getMethodAnnotation(RequiresPermission.class);
            if (access != null) {
                endpoints.add(new Endpoint(methods, path, "SCREEN", access.screen(), access.level().name(), null,
                        handler));
            } else if (permission != null) {
                endpoints.add(new Endpoint(methods, path, "PERMISSION", null, null, permission.value(), handler));
            } else if (method.hasMethodAnnotation(AuthenticatedUser.class)) {
                endpoints.add(new Endpoint(methods, path, "AUTHENTICATED", null, null, null, handler));
            } else if (method.hasMethodAnnotation(PublicEndpoint.class)) {
                endpoints.add(new Endpoint(methods, path, "PUBLIC", null, null, null, handler));
            } else {
                endpoints.add(new Endpoint(methods, path, "NONE", null, null, null, handler));
            }
        }
        endpoints.sort(Comparator.comparing(Endpoint::path).thenComparing(Endpoint::methods));
        return endpoints;
    }
}
