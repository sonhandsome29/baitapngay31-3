package com.example.sondeptraidemo.service;

import com.example.sondeptraidemo.model.CartItem;
import com.example.sondeptraidemo.model.Product;
import com.example.sondeptraidemo.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CartService {

    private static final String CART_SESSION_KEY = "cart";

    private final ProductRepository productRepository;

    public CartService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void addToCart(Long productId, int quantity, HttpSession session) {
        Map<Long, Integer> cart = getOrCreateCart(session);
        cart.merge(productId, Math.max(quantity, 1), Integer::sum);
    }

    public void updateQuantity(Long productId, int quantity, HttpSession session) {
        Map<Long, Integer> cart = getOrCreateCart(session);
        if (quantity <= 0) {
            cart.remove(productId);
            return;
        }

        cart.put(productId, quantity);
    }

    public void removeFromCart(Long productId, HttpSession session) {
        getOrCreateCart(session).remove(productId);
    }

    public void clearCart(HttpSession session) {
        session.removeAttribute(CART_SESSION_KEY);
    }

    public boolean isEmpty(HttpSession session) {
        return getOrCreateCart(session).isEmpty();
    }

    public List<CartItem> getCartItems(HttpSession session) {
        Map<Long, Integer> cart = getOrCreateCart(session);
        if (cart.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Product> productMap = productRepository.findAllById(cart.keySet()).stream()
                .collect(Collectors.toMap(Product::getId, product -> product));

        cart.keySet().removeIf(productId -> !productMap.containsKey(productId));

        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            items.add(new CartItem(productMap.get(entry.getKey()), entry.getValue()));
        }

        return items;
    }

    public int getCartItemCount(HttpSession session) {
        if (session == null) {
            return 0;
        }

        return getOrCreateCart(session).values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    public int getCartTotal(HttpSession session) {
        return getCartItems(session).stream()
                .mapToInt(CartItem::getLineTotal)
                .sum();
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getOrCreateCart(HttpSession session) {
        Object cartObject = session.getAttribute(CART_SESSION_KEY);
        if (cartObject instanceof Map<?, ?> cart) {
            return (Map<Long, Integer>) cart;
        }

        Map<Long, Integer> newCart = new LinkedHashMap<>();
        session.setAttribute(CART_SESSION_KEY, newCart);
        return newCart;
    }
}
