package com.tarun.nest.service.impl;

import com.tarun.nest.dto.CreateOrderRequest;
import com.tarun.nest.entity.*;
import com.tarun.nest.enums.OrderStatus;
import com.tarun.nest.enums.OrderPaymentStatus;
import com.tarun.nest.repository.*;
import com.tarun.nest.service.RealtimeNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CustomerAddressRepository addressRepository;
    @Mock private VendorOrderFulfillmentRepository fulfillmentRepository;
    @Mock private RealtimeNotificationService notificationService;

    @Test
    void createsPendingOrderFromServerCartAndReservesStock() {
        User customer = new User();
        customer.setId(4L);
        customer.setName("Customer");
        customer.setMobileNumber("9876543210");
        User vendor = new User();
        vendor.setId(8L);
        vendor.setName("Vendor");
        Product product = new Product();
        product.setId(12L);
        product.setName("Apples");
        product.setImageUrl("https://example.test/apple.png");
        product.setPrice(new BigDecimal("25.00"));
        product.setStock(5);
        product.setVendor(vendor);
        product.setStatus(ProductStatus.PUBLISHED);
        Cart cart = new Cart();
        cart.setId(20L);
        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setAddress("1 Main Street");
        address.setCity("Pune");
        address.setState("Maharashtra");
        address.setPincode("411001");
        address.setCountry("India");

        when(userRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(customer));
        when(orderRepository.findByUserIdAndIdempotencyKey(4L, "checkout-123"))
                .thenReturn(Optional.empty());
        when(addressRepository.findByIdAndCustomerId(30L, 4L))
                .thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(4L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(20L)).thenReturn(List.of(cartItem));
        when(productRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(product));
        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository,
                userRepository,
                cartRepository,
                cartItemRepository,
                productRepository,
                addressRepository,
                fulfillmentRepository,
                notificationService
        );
        CreateOrderRequest request = new CreateOrderRequest();
        request.setAddressId(30L);

        var result = service.createOrder(request, 4L, "checkout-123");

        assertEquals(OrderStatus.PENDING_PAYMENT, result.getStatus());
        assertEquals(new BigDecimal("50.00"), result.getTotalAmount());
        assertEquals("1 Main Street", result.getAddress());
        assertEquals("Apples", result.getItems().get(0).getProductName());
        assertEquals(3, product.getStock());
        verify(fulfillmentRepository).save(any(VendorOrderFulfillment.class));
        verify(notificationService, never()).sendNotificationToUsers(
                any(), any(), any(), any()
        );
    }

    @Test
    void rejectsOrderWhenCartQuantityExceedsLockedStock() {
        User customer = new User();
        customer.setId(4L);
        Product product = new Product();
        product.setId(12L);
        product.setName("Apples");
        product.setStock(1);
        product.setStatus(ProductStatus.PUBLISHED);
        Cart cart = new Cart();
        cart.setId(20L);
        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setQuantity(2);
        CustomerAddress address = new CustomerAddress();

        when(userRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(customer));
        when(orderRepository.findByUserIdAndIdempotencyKey(4L, "checkout-123"))
                .thenReturn(Optional.empty());
        when(addressRepository.findByIdAndCustomerId(30L, 4L))
                .thenReturn(Optional.of(address));
        when(cartRepository.findByUserId(4L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(20L)).thenReturn(List.of(cartItem));
        when(productRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(product));

        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository,
                userRepository,
                cartRepository,
                cartItemRepository,
                productRepository,
                addressRepository,
                fulfillmentRepository,
                notificationService
        );
        CreateOrderRequest request = new CreateOrderRequest();
        request.setAddressId(30L);

        assertThrows(
                ResponseStatusException.class,
                () -> service.createOrder(request, 4L, "checkout-123")
        );
        assertEquals(1, product.getStock());
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void buildsVendorCustomerAnalyticsWithProductTotals() {
        User vendor = new User();
        vendor.setId(8L);
        vendor.setName("Vendor");

        User firstCustomer = new User();
        firstCustomer.setId(4L);
        firstCustomer.setName("Michelle Black");
        firstCustomer.setEmail("michelle@example.com");
        firstCustomer.setMobileNumber("9876543210");

        User secondCustomer = new User();
        secondCustomer.setId(5L);
        secondCustomer.setName("James Miller");
        secondCustomer.setEmail("james@example.com");
        secondCustomer.setMobileNumber("9876543211");

        Product apples = new Product();
        apples.setId(12L);
        apples.setName("Apples");
        apples.setImageUrl("apples.png");
        apples.setVendor(vendor);

        Order firstOrder = Order.builder()
                .id(101L)
                .user(firstCustomer)
                .items(new java.util.ArrayList<>())
                .build();
        firstOrder.getItems().add(OrderItem.builder()
                .order(firstOrder)
                .product(apples)
                .quantity(2)
                .price(new BigDecimal("25.00"))
                .lineTotal(new BigDecimal("50.00"))
                .vendorUserIdSnapshot(8L)
                .build());

        Order secondOrder = Order.builder()
                .id(102L)
                .user(firstCustomer)
                .items(new java.util.ArrayList<>())
                .build();
        secondOrder.getItems().add(OrderItem.builder()
                .order(secondOrder)
                .product(apples)
                .quantity(1)
                .price(new BigDecimal("25.00"))
                .lineTotal(new BigDecimal("25.00"))
                .vendorUserIdSnapshot(8L)
                .build());

        Order thirdOrder = Order.builder()
                .id(103L)
                .user(secondCustomer)
                .items(new java.util.ArrayList<>())
                .build();
        thirdOrder.getItems().add(OrderItem.builder()
                .order(thirdOrder)
                .product(apples)
                .quantity(3)
                .price(new BigDecimal("25.00"))
                .lineTotal(new BigDecimal("75.00"))
                .vendorUserIdSnapshot(8L)
                .build());

        when(orderRepository.findByVendorUserId(8L))
                .thenReturn(List.of(firstOrder, secondOrder, thirdOrder));

        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository,
                userRepository,
                cartRepository,
                cartItemRepository,
                productRepository,
                addressRepository,
                fulfillmentRepository,
                notificationService
        );

        var result = service.getVendorCustomerAnalytics(8L);

        assertEquals(2, result.getTotalCustomers());
        assertEquals(3, result.getTotalOrders());
        assertEquals(1, result.getReturningCustomers());
        assertEquals(new BigDecimal("1.50"), result.getAverageOrders());
        assertEquals(150, result.getCustomers().stream()
                .mapToDouble(customer -> customer.getTotalSpent().doubleValue())
                .sum(), 0.001);
        assertEquals(1,
                result.getCustomers().stream()
                        .filter(customer -> customer.getCustomerId().equals(4L))
                        .findFirst().orElseThrow().getProductCount());
    }

    @Test
    void buildsVendorDashboardFromScopedPaidOrders() {
        User vendor = new User();
        vendor.setId(8L);
        User customer = new User();
        customer.setId(4L);
        Product apples = new Product();
        apples.setId(12L);
        apples.setName("Apples");
        apples.setVendor(vendor);

        LocalDateTime now = LocalDateTime.now();
        Order order = Order.builder()
                .id(101L)
                .orderNumber("#101")
                .user(customer)
                .currency("USD")
                .status(OrderStatus.PROCESSING)
                .paymentStatus(OrderPaymentStatus.PAID)
                .createdAt(now)
                .items(new java.util.ArrayList<>())
                .build();
        order.getItems().add(OrderItem.builder()
                .order(order)
                .product(apples)
                .quantity(2)
                .price(new BigDecimal("5.00"))
                .lineTotal(new BigDecimal("10.00"))
                .vendorUserIdSnapshot(8L)
                .build());

        when(orderRepository.findByVendorUserId(8L)).thenReturn(List.of(order));
        VendorOrderFulfillment fulfillment = new VendorOrderFulfillment();
        fulfillment.setStatus(OrderStatus.PROCESSING);
        when(fulfillmentRepository.findByOrderIdAndVendorId(101L, 8L))
                .thenReturn(Optional.of(fulfillment));

        OrderServiceImpl service = new OrderServiceImpl(
                orderRepository, userRepository, cartRepository, cartItemRepository,
                productRepository, addressRepository, fulfillmentRepository, notificationService);

        var result = service.getVendorDashboard(8L);

        assertEquals("USD", result.getCurrency());
        assertEquals(new BigDecimal("10.00"), result.getSummary().getTotalSales());
        assertEquals(new BigDecimal("10.00"), result.getSummary().getTotalRevenue());
        assertEquals(1L, result.getSummary().getTotalOrders());
        assertEquals(1L, result.getSummary().getOrdersToday());
        assertEquals(1L, result.getSummary().getTotalCustomers());
        assertEquals(1L, result.getSummary().getNewCustomers());
        assertEquals(1, result.getRecentOrders().size());
        assertEquals(101L, result.getRecentOrders().get(0).getOrderId());
        assertEquals(OrderStatus.PROCESSING, result.getRecentOrders().get(0).getStatus());
        assertEquals(1, result.getRecentOrders().get(0).getItems().size());
        assertEquals("Apples", result.getRecentOrders().get(0).getItems().get(0).getProductName());
    }
}