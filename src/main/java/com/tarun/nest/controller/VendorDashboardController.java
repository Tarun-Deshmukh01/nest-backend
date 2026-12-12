package com.tarun.nest.controller;

import com.tarun.nest.dto.VendorDashboardResponse;
import com.tarun.nest.security.JwtAuthenticationDetails;
import com.tarun.nest.service.OrderService;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vendor/dashboard")
public class VendorDashboardController {

    private final OrderService orderService;

    public VendorDashboardController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public VendorDashboardResponse getDashboard(Authentication authentication) {
        if (authentication.getDetails() instanceof JwtAuthenticationDetails details
                && details.getUserId() != null) {
            return orderService.getVendorDashboard(details.getUserId());
        }
        throw new AuthenticationCredentialsNotFoundException(
                "Authenticated vendor identity is unavailable"
        );
    }
}
