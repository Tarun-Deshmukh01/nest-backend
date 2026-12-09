package com.tarun.nest.controller;

import com.tarun.nest.dto.AddToCartRequest;
import com.tarun.nest.dto.AddToCartResponse;
import com.tarun.nest.dto.CartResponse;
import com.tarun.nest.entity.CartItem;
import com.tarun.nest.service.CartService;
import com.tarun.nest.util.AuthorizationUtil;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;
    private final AuthorizationUtil authorizationUtil;

    public CartController(CartService cartService, AuthorizationUtil authorizationUtil) {
        this.cartService = cartService;
        this.authorizationUtil = authorizationUtil;
    }

    // Add product to customer's cart
    @PostMapping("/items")
    public ResponseEntity<AddToCartResponse> addToCart(
            @Valid @RequestBody AddToCartRequest request,
            Authentication authentication
    ) {

        Long userId = authorizationUtil.getUserId(authentication);

        if (userId == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        CartItem cartItem = cartService.addToCart(userId, request);

        AddToCartResponse response = new AddToCartResponse(
                cartItem.getId(),
                cartItem.getProduct().getId(),
                cartItem.getProduct().getName(),
                cartItem.getProduct().getPrice(),
                cartItem.getQuantity()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all cart items + total cart items
    @GetMapping
    public ResponseEntity<CartResponse> getCart(
            Authentication authentication
    ) {

        Long userId = authorizationUtil.getUserId(authentication);

        if (userId == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        List<CartItem> cartItems = cartService.getCart(userId);

        List<AddToCartResponse> items = cartItems.stream()
                .map(cartItem -> new AddToCartResponse(
                        cartItem.getId(),
                        cartItem.getProduct().getId(),
                        cartItem.getProduct().getName(),
                        cartItem.getProduct().getPrice(),
                        cartItem.getQuantity()
                ))
                .toList();

        int totalCartItems = cartItems.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        CartResponse response = new CartResponse(
                items,
                totalCartItems
        );

        return ResponseEntity.ok(response);
    }
    // Remove product from customer's cart
    
 // Delete a specific product from customer's cart
    @DeleteMapping("/items/{productId}")
    public ResponseEntity<Void> deleteCartItem(
            @PathVariable Long productId,
            Authentication authentication
    ) {

        Long userId = authorizationUtil.getUserId(authentication);

        if (userId == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        cartService.deleteCartItem(userId, productId);

        return ResponseEntity.noContent().build();
    }
}