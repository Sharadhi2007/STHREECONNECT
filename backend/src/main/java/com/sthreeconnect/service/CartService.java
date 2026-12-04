package com.sthreeconnect.service;

import com.sthreeconnect.dto.CartDtos.*;
import com.sthreeconnect.entity.Cart;
import com.sthreeconnect.entity.CartItem;
import com.sthreeconnect.entity.Product;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.exception.BadRequestException;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.CartItemRepository;
import com.sthreeconnect.repository.CartRepository;
import com.sthreeconnect.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public CartResponse getCart(User customer) {
        Cart cart = getOrCreateCart(customer);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addToCart(User customer, AddToCartRequest req) {
        Cart cart = getOrCreateCart(customer);
        Product product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        if (!Boolean.TRUE.equals(product.getIsAvailable()) || product.getAvailableQuantity() <= 0) {
            throw new BadRequestException("This product is currently out of stock");
        }

        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElse(null);

        int newQty = req.getQuantity() + (item != null ? item.getQuantity() : 0);
        if (newQty > product.getAvailableQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + product.getAvailableQuantity() + ")");
        }

        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(newQty);
            cart.getItems().add(item);
        } else {
            item.setQuantity(newQty);
        }
        cartItemRepository.save(item);
        return toResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public CartResponse updateCartItem(User customer, Long itemId, UpdateCartItemRequest req) {
        Cart cart = getOrCreateCart(customer);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new ForbiddenException("Cannot update another customer's cart");
        }

        if (req.getQuantity() > item.getProduct().getAvailableQuantity()) {
            throw new BadRequestException("Requested quantity exceeds available stock (" + item.getProduct().getAvailableQuantity() + ")");
        }

        item.setQuantity(req.getQuantity());
        cartItemRepository.save(item);
        return toResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public CartResponse removeCartItem(User customer, Long itemId) {
        Cart cart = getOrCreateCart(customer);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new ForbiddenException("Cannot remove another customer's cart item");
        }

        cart.getItems().remove(item);
        cartItemRepository.delete(item);
        return toResponse(cartRepository.findById(cart.getId()).orElse(cart));
    }

    @Transactional
    public void clearCart(User customer) {
        Cart cart = getOrCreateCart(customer);
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    public Cart getOrCreateCart(User customer) {
        return cartRepository.findByCustomerId(customer.getId())
                .orElseGet(() -> {
                    Cart c = new Cart();
                    c.setCustomer(customer);
                    return cartRepository.save(c);
                });
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemDtos = cart.getItems().stream().map(ci -> {
            Product p = ci.getProduct();
            CartItemResponse dto = new CartItemResponse();
            dto.setId(ci.getId());
            dto.setProductId(p.getId());
            dto.setProductName(p.getName());
            dto.setImageUrl(p.getImageUrl());
            dto.setUnitPrice(p.getPrice());
            dto.setQuantity(ci.getQuantity());
            dto.setAvailableQuantity(p.getAvailableQuantity());
            dto.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
            dto.setGroupId(p.getGroup().getId());
            dto.setGroupName(p.getGroup().getName());
            return dto;
        }).toList();

        int totalItems = itemDtos.stream().mapToInt(CartItemResponse::getQuantity).sum();
        BigDecimal totalAmount = itemDtos.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CartResponse resp = new CartResponse();
        resp.setCartId(cart.getId());
        resp.setItems(itemDtos);
        resp.setTotalItems(totalItems);
        resp.setTotalAmount(totalAmount);
        return resp;
    }
}
