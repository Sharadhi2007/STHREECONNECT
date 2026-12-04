package com.sthreeconnect.controller;

import com.sthreeconnect.dto.CartDtos.*;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    private final SecurityUtils securityUtils;

    public CartController(CartService cartService, SecurityUtils securityUtils) {
        this.cartService = cartService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public CartResponse getCart() {
        User customer = securityUtils.getCurrentUser();
        return cartService.getCart(customer);
    }

    @PostMapping("/items")
    public CartResponse addToCart(@Valid @RequestBody AddToCartRequest req) {
        User customer = securityUtils.getCurrentUser();
        return cartService.addToCart(customer, req);
    }

    @PutMapping("/items/{itemId}")
    public CartResponse updateCartItem(@PathVariable Long itemId, @Valid @RequestBody UpdateCartItemRequest req) {
        User customer = securityUtils.getCurrentUser();
        return cartService.updateCartItem(customer, itemId, req);
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse removeCartItem(@PathVariable Long itemId) {
        User customer = securityUtils.getCurrentUser();
        return cartService.removeCartItem(customer, itemId);
    }
}
