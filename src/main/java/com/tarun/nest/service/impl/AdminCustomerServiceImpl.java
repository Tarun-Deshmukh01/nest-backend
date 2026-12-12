package com.tarun.nest.service.impl;

import com.tarun.nest.dto.AdminCustomersResponse;
import com.tarun.nest.dto.CustomerResponse;
import com.tarun.nest.entity.Order;
import com.tarun.nest.entity.Role;
import com.tarun.nest.entity.User;
import com.tarun.nest.exception.CustomerNotFoundException;
import com.tarun.nest.repository.OrderRepository;
import com.tarun.nest.repository.UserRepository;
import com.tarun.nest.service.AdminCustomerService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminCustomerServiceImpl implements AdminCustomerService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminCustomersResponse getAllCustomers() {

        List<User> customers = userRepository.findByRole(Role.CUSTOMER);

        List<CustomerResponse> customerResponses = customers.stream()
                .map(this::mapToResponse)
                .toList();

        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);

        Map<Long, Long> ordersByCustomer = new HashMap<>();
        List<Order> orders = orderRepository.findAll();
        for (Order order : orders) {
            if (order.getUser() != null && order.getUser().getRole() == Role.CUSTOMER) {
                ordersByCustomer.merge(order.getUser().getId(), 1L, Long::sum);
            }
        }

        long totalOrders = ordersByCustomer.values().stream().mapToLong(Long::longValue).sum();
        long returningCustomers = ordersByCustomer.values().stream()
                .filter(orderCount -> orderCount > 1)
                .count();
        BigDecimal averageOrders = totalCustomers == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(totalOrders)
                        .divide(BigDecimal.valueOf(totalCustomers), 2, RoundingMode.HALF_UP);

        log.info("Retrieved {} customers, total count: {}, total orders: {}, returning customers: {}",
                customerResponses.size(), totalCustomers, totalOrders, returningCustomers);

        return new AdminCustomersResponse(
                totalCustomers,
                totalOrders,
                returningCustomers,
                averageOrders,
                customerResponses
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long customerId) {

        User customer = findCustomerOrThrow(customerId);

        return mapToResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomerStatus(Long customerId, boolean active) {

        User customer = findCustomerOrThrow(customerId);

        customer.setActive(active);

        User updatedCustomer = userRepository.save(customer);

        log.info("Customer {} status updated to active={}", customerId, active);

        return mapToResponse(updatedCustomer);
    }

    private User findCustomerOrThrow(Long customerId) {

        User user = userRepository.findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer not found with id: " + customerId
                        )
                );

        if (user.getRole() != Role.CUSTOMER) {
            throw new CustomerNotFoundException(
                    "User with id " + customerId + " is not a customer"
            );
        }

        return user;
    }

    private CustomerResponse mapToResponse(User user) {

        return new CustomerResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole(),
                user.getActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}