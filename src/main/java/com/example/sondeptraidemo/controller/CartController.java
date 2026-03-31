package com.example.sondeptraidemo.controller;

import com.example.sondeptraidemo.service.CartService;
import com.example.sondeptraidemo.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final ProductService productService;

    public CartController(CartService cartService, ProductService productService) {
        this.cartService = cartService;
        this.productService = productService;
    }

    @GetMapping
    public String viewCart(Model model, HttpSession session) {
        populateCartModel(model, session);
        return "cart/list";
    }

    @PostMapping("/add/{productId}")
    public String addToCart(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity,
            @RequestParam(required = false) String returnUrl,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        if (productService.getProductById(productId).isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sản phẩm không tồn tại.");
            return resolveRedirect(returnUrl, "/products");
        }

        cartService.addToCart(productId, quantity, session);
        redirectAttributes.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng.");
        return resolveRedirect(returnUrl, "/products");
    }

    @PostMapping("/update/{productId}")
    public String updateQuantity(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        cartService.updateQuantity(productId, quantity, session);
        redirectAttributes.addFlashAttribute("successMessage", "Cập nhật số lượng thành công.");
        return "redirect:/cart";
    }

    @PostMapping("/remove/{productId}")
    public String removeFromCart(@PathVariable Long productId, HttpSession session, RedirectAttributes redirectAttributes) {
        cartService.removeFromCart(productId, session);
        redirectAttributes.addFlashAttribute("successMessage", "Đã xóa sản phẩm khỏi giỏ hàng.");
        return "redirect:/cart";
    }

    private void populateCartModel(Model model, HttpSession session) {
        model.addAttribute("cartItems", cartService.getCartItems(session));
        model.addAttribute("cartTotal", cartService.getCartTotal(session));
    }

    private String resolveRedirect(String returnUrl, String fallback) {
        if (StringUtils.hasText(returnUrl) && returnUrl.startsWith("/")) {
            return "redirect:" + returnUrl;
        }

        return "redirect:" + fallback;
    }
}
