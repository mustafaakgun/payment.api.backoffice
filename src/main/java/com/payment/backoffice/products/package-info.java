/**
 * Product pages of the backoffice: list, details, create, change, delete (menu {@code products}) and the price
 * change as its own action ({@code products.price-change}). Calls the product domain library's
 * {@code application.port.in} only.
 */
@ApplicationModule(displayName = "Products", allowedDependencies = {"access :: security"})
package com.payment.backoffice.products;

import org.springframework.modulith.ApplicationModule;
