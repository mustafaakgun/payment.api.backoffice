package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.security.PublicEndpoint;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The backoffice's endpoints as Spring MVC maps them: one HTTP method and one path per controller method (checked
 * when first read, so the method identifies its endpoint), the path as written in the code
 * ({@code /api/config-clients/{name}}). {@link PublicEndpoint} methods are left out.
 */
@Component
public class HandlerEndpoints {

    /** {@code handler} = {@code Controller#method}. */
    public record Endpoint(String httpMethod, String pathPattern, String handler) {
    }

    private static final String BASE_PACKAGE = "com.payment.backoffice";

    private final RequestMappingHandlerMapping mapping;
    private volatile Map<Method, Endpoint> byMethod;

    HandlerEndpoints(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mapping) {
        this.mapping = mapping;
    }

    /** Every endpoint, sorted by path and method. */
    public List<Endpoint> all() {
        return endpoints().values().stream()
                .sorted(Comparator.comparing(Endpoint::pathPattern).thenComparing(Endpoint::httpMethod))
                .toList();
    }

    /**
     * The endpoint the request goes to; empty when no backoffice controller method takes it (404, 405 or a public
     * endpoint: Spring MVC answers those itself).
     */
    public Optional<Endpoint> of(HttpServletRequest request) {
        Object previousPath = request.getAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
        try {
            ServletRequestPathUtils.parseAndCache(request);
            HandlerExecutionChain chain = mapping.getHandler(request);
            if (chain != null && chain.getHandler() instanceof HandlerMethod method) {
                return Optional.ofNullable(endpoints().get(method.getMethod()));
            }
            return Optional.empty();
        } catch (Exception ex) {
            return Optional.empty();
        } finally {
            if (previousPath == null) {
                request.removeAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
            } else {
                request.setAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE, previousPath);
            }
        }
    }

    private Map<Method, Endpoint> endpoints() {
        Map<Method, Endpoint> current = byMethod;
        if (current == null) {
            current = read();
            byMethod = current;
        }
        return current;
    }

    private Map<Method, Endpoint> read() {
        Map<Method, Endpoint> endpoints = new HashMap<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet()) {
            HandlerMethod method = entry.getValue();
            if (!method.getBeanType().getPackageName().startsWith(BASE_PACKAGE)
                    || method.hasMethodAnnotation(PublicEndpoint.class)) {
                continue;
            }
            String handler = method.getBeanType().getSimpleName() + "#" + method.getMethod().getName();
            var methods = entry.getKey().getMethodsCondition().getMethods();
            var patterns = entry.getKey().getPatternValues();
            if (methods.size() != 1 || patterns.size() != 1) {
                throw new IllegalStateException(handler + " must map exactly one HTTP method and one path "
                        + "(it identifies its endpoint in security.api_authorities): " + methods + " " + patterns);
            }
            endpoints.put(method.getMethod(), new Endpoint(methods.iterator().next().name(),
                    patterns.iterator().next(), handler));
        }
        return Map.copyOf(endpoints);
    }
}
