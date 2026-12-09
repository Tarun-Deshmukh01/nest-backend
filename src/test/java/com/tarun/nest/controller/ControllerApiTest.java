package com.tarun.nest.controller;

import com.tarun.nest.dto.*;
import com.tarun.nest.entity.CartItem;
import com.tarun.nest.entity.Product;
import com.tarun.nest.entity.User;
import com.tarun.nest.repository.UserRepository;
import com.tarun.nest.security.JwtAuthenticationDetails;
import com.tarun.nest.service.*;
import com.tarun.nest.util.AuthorizationUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ControllerApiTest {

    private MockMvc mvc;

    private AuthService authService;
    private CartService cartService;
    private WishlistService wishlistService;
    private CustomerAddressService addressService;
    private OrderService orderService;
    private PaymentService paymentService;
    private ProductService productService;
    private RealtimeNotificationService notificationService;
    private VendorService vendorService;
    private AdminDashboardService dashboardService;
    private AdminCustomerService customerService;
    private UserRepository userRepository;

    private Authentication auth() {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken("test@example.com", "n/a", List.of());
        auth.setDetails(new JwtAuthenticationDetails(1L, "test@example.com", "CUSTOMER"));
        return auth;
    }

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        cartService = mock(CartService.class);
        wishlistService = mock(WishlistService.class);
        addressService = mock(CustomerAddressService.class);
        orderService = mock(OrderService.class);
        paymentService = mock(PaymentService.class);
        productService = mock(ProductService.class);
        notificationService = mock(RealtimeNotificationService.class);
        vendorService = mock(VendorService.class);
        dashboardService = mock(AdminDashboardService.class);
        customerService = mock(AdminCustomerService.class);
        userRepository = mock(UserRepository.class);

        AuthorizationUtil authorizationUtil = new AuthorizationUtil();

        mvc = MockMvcBuilders.standaloneSetup(
                new AuthController(authService),
                new HealthController(),
                new ProductController(productService),
                new CartController(cartService, authorizationUtil),
                new WishlistController(wishlistService, authorizationUtil),
                new CustomerAddressController(addressService),
                new OrderController(orderService, paymentService, authorizationUtil),
                new PaymentController(paymentService),
                new NotificationController(notificationService),
                new VendorOrderController(orderService),
                new VendorController(productService, userRepository, vendorService),
                new AdminController(vendorService, dashboardService, customerService, productService)
        ).build();
    }

    @Test
    void authRegisterLoginAndLogout() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"name\":\"Test User\",\"email\":\"test@example.com\",\"mobileNumber\":\"1234567890\",\"password\":\"password1\",\"confirmPassword\":\"password1\",\"role\":\"CUSTOMER\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"test@example.com\",\"password\":\"password1\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk());
    }

    @Test
    void healthAndProducts() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        when(productService.getAllProducts()).thenReturn(List.of());
        mvc.perform(get("/api/products")).andExpect(status().isOk());
    }

    @Test
    void cartAddGetAndDelete() throws Exception {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(10L);
        when(product.getName()).thenReturn("Phone");
        when(product.getPrice()).thenReturn(java.math.BigDecimal.valueOf(500));

        CartItem item = mock(CartItem.class);
        when(item.getId()).thenReturn(20L);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(2);

        when(cartService.addToCart(eq(1L), any(AddToCartRequest.class))).thenReturn(item);
        when(cartService.getCart(1L)).thenReturn(List.of(item));

        mvc.perform(post("/api/cart/items").principal(auth())
                        .contentType("application/json")
                        .content("{\"productId\":10,\"quantity\":2}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/cart").principal(auth()))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/cart/items/10").principal(auth()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
    }

    @Test
    void wishlistAddGetExistsAndRemove() throws Exception {
        mvc.perform(post("/api/wishlist/10").principal(auth())).andExpect(status().isCreated());
        mvc.perform(get("/api/wishlist").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/wishlist/10/exists").principal(auth())).andExpect(status().isOk());
        mvc.perform(delete("/api/wishlist/10").principal(auth())).andExpect(status().isOk());

        mvc.perform(get("/api/wishlist")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerAddressCrudAndBothPaths() throws Exception {
        String body = "{\"label\":\"Home\",\"address\":\"Main Road\",\"city\":\"Pune\",\"pincode\":\"411001\",\"country\":\"India\"}";

        mvc.perform(get("/api/user/address").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/addresses").principal(auth())).andExpect(status().isOk());
        mvc.perform(post("/api/addresses").principal(auth()).contentType("application/json").content(body))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/addresses/5").principal(auth()).contentType("application/json").content(body))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/addresses/5").principal(auth())).andExpect(status().isNoContent());
    }

    @Test
    void orderCreateGetAndInitiatePayment() throws Exception {
        mvc.perform(post("/api/orders").principal(auth()).header("Idempotency-Key", "idem-1")
                        .contentType("application/json").content("{\"addressId\":5}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/orders/my").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/orders/5").principal(auth())).andExpect(status().isOk());
        mvc.perform(post("/api/orders/5/payment").principal(auth())).andExpect(status().isOk());
    }

    @Test
    void paymentOrderCartVerifyAndWebhook() throws Exception {
        mvc.perform(post("/api/payments/orders").principal(auth()).contentType("application/json")
                        .content("{\"productId\":10,\"quantity\":1}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/payments/cart").principal(auth()).header("Idempotency-Key", "idem-1")
                        .contentType("application/json").content("{\"addressId\":5}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/payments/verify").principal(auth()).contentType("application/json")
                        .content("{\"internalOrderId\":5,\"razorpay_order_id\":\"order_1\",\"razorpay_payment_id\":\"pay_1\",\"razorpay_signature\":\"sig\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/payments/webhook").header("X-Razorpay-Signature", "signature")
                        .contentType("application/json").content("{\"event\":\"payment.captured\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void notificationsAllEndpoints() throws Exception {
        when(notificationService.getNotifications(eq(1L), any())).thenReturn(null);
        mvc.perform(get("/api/notifications").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/notifications/unread-count").principal(auth())).andExpect(status().isOk());
        when(notificationService.markAsRead(7L, 1L)).thenReturn(Optional.empty());
        mvc.perform(patch("/api/notifications/7/read").principal(auth())).andExpect(status().isNotFound());
        mvc.perform(patch("/api/notifications/read-all").principal(auth())).andExpect(status().isOk());
    }

    @Test
    void vendorOrderEndpoints() throws Exception {
        mvc.perform(get("/api/vendor/orders").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/vendor/orders/5").principal(auth())).andExpect(status().isOk());
        mvc.perform(patch("/api/vendor/orders/5/status").principal(auth())
                        .contentType("application/json").content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void vendorApplyGetProductsAndAddProduct() throws Exception {
        User vendor = mock(User.class);
        when(userRepository.findById(1L)).thenReturn(Optional.of(vendor));

        mvc.perform(post("/api/vendor/apply").principal(auth()).contentType("application/json")
                        .content("{\"companyDetail\":{\"companyname\":\"My Shop\",\"sinceyear\":\"2020\",\"about\":\"Test shop\"},\"socialLinks\":{},\"businessAddress\":{\"address\":\"Pune\",\"city\":\"Pune\",\"state\":\"MH\",\"country\":\"India\",\"zipcode\":\"411001\"}}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/vendor/products").principal(auth())).andExpect(status().isOk());

        mvc.perform(multipart("/api/vendor/products").file("image", "image-data".getBytes())
                        .param("name", "Phone").param("category", "FRESH_FRUIT")
                        .param("status", "PUBLISHED").param("price", "500").param("stock", "10")
                        .principal(auth()))
                .andExpect(status().isCreated());
    }

    @Test
    void adminAllEndpoints() throws Exception {
        mvc.perform(get("/api/admin/dashboard").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/dashboard/stats").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/vendor-requests").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/vendors/pending").principal(auth())).andExpect(status().isOk());
        mvc.perform(patch("/api/admin/vendors/5/approve").principal(auth())).andExpect(status().isOk());
        mvc.perform(patch("/api/admin/vendors/5/decline").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/vendors").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/customers").principal(auth())).andExpect(status().isOk());
        mvc.perform(get("/api/admin/customers/5").principal(auth())).andExpect(status().isOk());
        mvc.perform(patch("/api/admin/customers/5/status").principal(auth())
                        .contentType("application/json").content("{\"active\":true}"))
                .andExpect(status().isOk());
    }
}