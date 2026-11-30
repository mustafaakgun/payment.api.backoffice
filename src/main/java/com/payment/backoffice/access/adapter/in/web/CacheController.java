package com.payment.backoffice.access.adapter.in.web;

import com.payment.backoffice.access.application.port.in.EvictAccessUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reload every user's access at their next request on this instance. */
@RestController
class CacheController {

    private final EvictAccessUseCase evict;

    CacheController(EvictAccessUseCase evict) {
        this.evict = evict;
    }

    @PostMapping("/api/access/cache/evictions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void evict() {
        evict.evictAll();
    }
}
