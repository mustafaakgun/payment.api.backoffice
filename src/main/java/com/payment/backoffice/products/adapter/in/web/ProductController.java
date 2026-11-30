package com.payment.backoffice.products.adapter.in.web;

import com.payment.products.application.port.in.CreateProductCommand;
import com.payment.products.application.port.in.FindProductsQuery;
import com.payment.products.application.port.in.ManageProductsUseCase;
import com.payment.products.application.port.in.ProductView;
import com.payment.products.application.port.in.UpdateProductCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

/**
  * The products page. Which authorities may read or change products is set on the endpoints
 * ({@code security.api_authorities}); the price has an endpoint of its own, so an authority may change products
 * without changing prices.
 */
@RestController
@RequestMapping("/api/products")
class ProductController {

    private final FindProductsQuery findProducts;
    private final ManageProductsUseCase manageProducts;

    ProductController(FindProductsQuery findProducts, ManageProductsUseCase manageProducts) {
        this.findProducts = findProducts;
        this.manageProducts = manageProducts;
    }

    @GetMapping
    PagedModel<ProductView> findAll(Pageable pageable) {
        return new PagedModel<>(findProducts.findAll(pageable));
    }

    @GetMapping("/{id}")
    ProductView findById(@PathVariable Long id) {
        return findProducts.findById(id);
    }

    @PostMapping
    ResponseEntity<ProductView> create(@Valid @RequestBody CreateProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(manageProducts.create(
                new CreateProductCommand(request.name(), request.price(), request.stock())));
    }

    /** Name and stock; the price stays as it is. */
    @PutMapping("/{id}")
    ProductView update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
        ProductView current = findProducts.findById(id);
        return manageProducts.update(id,
                new UpdateProductCommand(request.name(), current.price(), request.stock(), request.version()));
    }

    @PutMapping("/{id}/price")
    ProductView changePrice(@PathVariable Long id, @Valid @RequestBody PriceChangeRequest request) {
        ProductView current = findProducts.findById(id);
        return manageProducts.update(id,
                new UpdateProductCommand(current.name(), request.price(), current.stock(), request.version()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        manageProducts.delete(id);
    }

    record CreateProductRequest(@NotBlank @Size(max = 100) String name,
                                @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                @Min(0) int stock) {
    }

    record UpdateProductRequest(@NotBlank @Size(max = 100) String name, @Min(0) int stock,
                                @NotNull Integer version) {
    }

    record PriceChangeRequest(@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                              @NotNull Integer version) {
    }
}
