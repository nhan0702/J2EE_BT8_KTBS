package com.example.demo.service;

import com.example.demo.model.CartItem;
import com.example.demo.model.Product;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CartService {
    public static final String CART_SESSION_KEY = "cart";

    @SuppressWarnings("unchecked")
    private Map<Integer, CartItem> getCartMap(HttpSession session) {
        Object cart = session.getAttribute(CART_SESSION_KEY);
        if (cart instanceof Map<?, ?>) {
            return (Map<Integer, CartItem>) cart;
        }

        Map<Integer, CartItem> newCart = new LinkedHashMap<>();
        session.setAttribute(CART_SESSION_KEY, newCart);
        return newCart;
    }

    public void addToCart(HttpSession session, Product product, int quantity) {
        Map<Integer, CartItem> cart = getCartMap(session);
        CartItem existingItem = cart.get(product.getId());

        if (existingItem == null) {
            cart.put(product.getId(), new CartItem(
                    product.getId(),
                    product.getName(),
                    product.getPrice(),
                    quantity,
                    product.getImage()));
        } else {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
        }

        session.setAttribute(CART_SESSION_KEY, cart);
    }

    public List<CartItem> getCartItems(HttpSession session) {
        return new ArrayList<>(getCartMap(session).values());
    }

    public int getCartItemCount(HttpSession session) {
        return getCartMap(session).values().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    public long getCartTotal(HttpSession session) {
        return getCartMap(session).values().stream()
                .mapToLong(CartItem::getSubtotal)
                .sum();
    }

    public void clearCart(HttpSession session) {
        session.removeAttribute(CART_SESSION_KEY);
    }
}
