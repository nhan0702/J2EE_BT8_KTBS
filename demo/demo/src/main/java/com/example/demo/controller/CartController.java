package com.example.demo.controller;

import com.example.demo.model.Order;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @GetMapping
    public String viewCart(Model model, HttpSession session) {
        model.addAttribute("cartItems", cartService.getCartItems(session));
        model.addAttribute("cartTotal", cartService.getCartTotal(session));
        model.addAttribute("cartItemCount", cartService.getCartItemCount(session));
        return "cart/index";
    }

    @PostMapping("/checkout")
    public String checkout(HttpSession session, Authentication authentication, RedirectAttributes redirectAttributes) {
        if (cartService.getCartItems(session).isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cart is empty.");
            return "redirect:/cart";
        }

        try {
            Order order = orderService.checkout(authentication.getName(), cartService.getCartItems(session));
            cartService.clearCart(session);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Checkout successful. Order #" + order.getId() + " created.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/cart";
    }
}
