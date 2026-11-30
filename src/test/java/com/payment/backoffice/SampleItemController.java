package com.payment.backoffice;

import com.payment.common.core.exception.ConflictException;
import com.payment.common.core.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A business page of the tests only (menu {@code sample-items}, seeded by {@link BackofficeIntegrationTestBase}): the
 * authorization tests need ordinary endpoints that are not the access module's own. Items live in memory; the price
 * has an endpoint of its own, so an authority may change items without changing prices.
 */
@RestController
@RequestMapping("/api/sample-items")
public class SampleItemController {

    private final Map<Long, SampleItem> items = new ConcurrentSkipListMap<>();
    private final AtomicLong ids = new AtomicLong();

    public void clear() {
        items.clear();
    }

    @GetMapping
    List<SampleItem> findAll() {
        return List.copyOf(items.values());
    }

    @GetMapping("/{id}")
    SampleItem findById(@PathVariable Long id) {
        SampleItem item = items.get(id);
        if (item == null) {
            throw new ResourceNotFoundException("SampleItem", id);
        }
        return item;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SampleItem create(@Valid @RequestBody CreateRequest request) {
        SampleItem item = new SampleItem(ids.incrementAndGet(), request.name(), request.price(), request.stock(), 0);
        items.put(item.id(), item);
        return item;
    }

    /** Name and stock; the price stays as it is. */
    @PutMapping("/{id}")
    SampleItem update(@PathVariable Long id, @Valid @RequestBody UpdateRequest request) {
        SampleItem current = current(id, request.version());
        return save(new SampleItem(id, request.name(), current.price(), request.stock(), current.version() + 1));
    }

    @PutMapping("/{id}/price")
    SampleItem changePrice(@PathVariable Long id, @Valid @RequestBody PriceChangeRequest request) {
        SampleItem current = current(id, request.version());
        return save(new SampleItem(id, current.name(), request.price(), current.stock(), current.version() + 1));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        items.remove(id);
    }

    private SampleItem current(Long id, int version) {
        SampleItem current = findById(id);
        if (current.version() != version) {
            throw new ConflictException("sample-items.stale", "The item was changed by someone else");
        }
        return current;
    }

    private SampleItem save(SampleItem item) {
        items.put(item.id(), item);
        return item;
    }

    record SampleItem(Long id, String name, BigDecimal price, int stock, int version) {
    }

    record CreateRequest(@NotBlank String name, @NotNull @DecimalMin("0.01") BigDecimal price, @Min(0) int stock) {
    }

    record UpdateRequest(@NotBlank String name, @Min(0) int stock, @NotNull Integer version) {
    }

    record PriceChangeRequest(@NotNull @DecimalMin("0.01") BigDecimal price, @NotNull Integer version) {
    }
}
