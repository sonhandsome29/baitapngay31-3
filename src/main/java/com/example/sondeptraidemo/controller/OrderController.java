package com.example.sondeptraidemo.controller;

import com.example.sondeptraidemo.model.Order;
import com.example.sondeptraidemo.service.CartService;
import com.example.sondeptraidemo.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping({"/order", "/oder"})
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    public OrderController(OrderService orderService, CartService cartService) {
        this.orderService = orderService;
        this.cartService = cartService;
    }

    @GetMapping({"", "/"})
    public String order(Authentication authentication, Model model) {
        List<Order> orders = orderService.getOrdersByLoginName(authentication.getName());
        model.addAttribute("orders", orders);
        return "order/list";
    }

    @PostMapping("/checkout")
    public String checkout(Authentication authentication, HttpSession session, RedirectAttributes redirectAttributes) {
        if (cartService.isEmpty(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Giỏ hàng đang trống.");
            return "redirect:/cart";
        }

        Order order = orderService.checkout(authentication.getName(), session);
        redirectAttributes.addFlashAttribute("successMessage", "Đặt hàng thành công. Mã đơn hàng: #" + order.getId());
        return "redirect:/order";
    }
}
