package com.example.sondeptraidemo.service;

import com.example.sondeptraidemo.model.Account;
import com.example.sondeptraidemo.model.CartItem;
import com.example.sondeptraidemo.model.Order;
import com.example.sondeptraidemo.model.OrderDetail;
import com.example.sondeptraidemo.repository.AccountRepository;
import com.example.sondeptraidemo.repository.OrderRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final AccountRepository accountRepository;
    private final CartService cartService;

    public OrderService(OrderRepository orderRepository, AccountRepository accountRepository, CartService cartService) {
        this.orderRepository = orderRepository;
        this.accountRepository = accountRepository;
        this.cartService = cartService;
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByLoginName(String loginName) {
        return orderRepository.findByAccountLoginNameOrderByCreatedAtDesc(loginName);
    }

    @Transactional
    public Order checkout(String loginName, HttpSession session) {
        List<CartItem> cartItems = cartService.getCartItems(session);
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Giỏ hàng đang trống.");
        }

        Account account = accountRepository.findByLoginName(loginName)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản đăng nhập."));

        Order order = new Order();
        order.setAccount(account);
        order.setCreatedAt(LocalDateTime.now());
        order.setTotalAmount(cartItems.stream().mapToInt(CartItem::getLineTotal).sum());

        for (CartItem cartItem : cartItems) {
            OrderDetail orderDetail = new OrderDetail();
            orderDetail.setProductName(cartItem.getProduct().getName());
            orderDetail.setUnitPrice(cartItem.getProduct().getPrice());
            orderDetail.setQuantity(cartItem.getQuantity());
            orderDetail.setLineTotal(cartItem.getLineTotal());
            order.addOrderDetail(orderDetail);
        }

        Order savedOrder = orderRepository.save(order);
        cartService.clearCart(session);
        return savedOrder;
    }
}
