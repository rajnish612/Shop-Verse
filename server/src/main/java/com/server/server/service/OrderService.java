package com.server.server.service;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.server.server.config.RazorPayConfig;
import com.server.server.domain.OrderStatus;
import com.server.server.domain.PaymentMethod;
import com.server.server.domain.PaymentStatus;
import com.server.server.dto.*;
import com.server.server.entity.*;
import com.server.server.exception.ApiException;
import com.server.server.projection.RevenueProjection;
import com.server.server.repository.*;
import com.server.server.specification.OrderSpecification;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.jspecify.annotations.Nullable;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final CacheManager cacheManager;
    private final AddressRepo addressRepo;
    private final UserRepo userRepo;
    private final CartRepo cartRepo;
    private final CartItemAttributeRepo cartItemAttributeRepo;
    private final OrderRepo orderRepo;
    private final CouponRepo couponRepo;
    private final RazorpayClient razorpayClient;
    private final RazorPayConfig razorpayConfig;

    //Endpoint to create a new order
    @Transactional
    public OrderResponseDTO createOrder(Long userId, Long addressId, PaymentMethod paymentMethod, String couponCode) {
        // 1. Fetch cart
        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        "Cart not found for user id: " + userId,
                        HttpStatus.NOT_FOUND
                ));

        if (cart.getCartItems() == null || cart.getCartItems()
                .isEmpty()) {
            throw new ApiException(
                    "Cannot place an order with an empty cart",
                    HttpStatus.BAD_REQUEST
            );
        }

        // 2. Fetch user
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        // 3. Validate address ownership
        Address address = addressRepo.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ApiException(
                        "Address not found",
                        HttpStatus.NOT_FOUND
                ));

        // 4. Create shipping address snapshot
        ShippingAddress shippingAddress = ShippingAddress.builder()
                .locality(address.getLocality())
                .city(address.getCity())
                .state(address.getState())
                .zipCode(address.getZipCode())
                .country(address.getCountry())
                .build();
//        if (paymentMethod == PaymentMethod.UPI) {
//            Optional<Order> pendingOrder =
//                    orderRepo.findFirstByUserIdAndOrderStatusAndPaymentDetails_PaymentMethodAndPaymentDetails_PaymentStatusOrderByOrderDateDesc(
//                            userId,
//                            OrderStatus.PENDING,
//                            PaymentMethod.UPI,
//                            PaymentStatus.PENDING
//                    );
//
//            if (pendingOrder.isPresent()) {
//                return mapToOrderResponseDTO(pendingOrder.get());
//            }
//        }
        // 5. Collect cart item IDs
        List<Long> cartItemIds = cart.getCartItems()
                .stream()
                .map(CartItem::getId)
                .toList();

        // 6. Fetch all cart item attributes in one query
        List<CartItemAttribute> cartItemAttributes =
                cartItemAttributeRepo.findByCartItemIdIn(cartItemIds);

        // 7. Group attributes by cart item ID
        Map<Long, List<CartItemAttribute>> attributesByCartItem =
                cartItemAttributes.stream()
                        .collect(Collectors.groupingBy(
                                attribute -> attribute.getCartItem()
                                        .getId()
                        ));
// Cancel matching pending UPI orders when the user chooses COD
//        if (paymentMethod == PaymentMethod.COD) {
//            List<Order> pendingUpiOrders =
//                    orderRepo.findAllByUserIdAndOrderStatusAndPaymentDetails_PaymentMethodAndPaymentDetails_PaymentStatus(
//                            userId,
//                            OrderStatus.PENDING,
//                            PaymentMethod.UPI,
//                            PaymentStatus.PENDING
//                    );
//
//            orderRepo.deleteAll(pendingUpiOrders);
//        }
        // 8. Initialize order
        LocalDateTime now = LocalDateTime.now();

        Order order = Order.builder()
                .user(user)
                .shippingAddress(shippingAddress)
                .orderDate(now)
                .deliveryDate(now.plusDays(7))
                .orderStatus(paymentMethod == PaymentMethod.COD
                        ? OrderStatus.CONFIRMED
                        : OrderStatus.PENDING)
                .build();

        Set<OrderItem> orderItems = new HashSet<>();

        BigDecimal totalPrice = BigDecimal.ZERO;

        // 9. Process each cart item
        for (CartItem cartItem : cart.getCartItems()) {

            Product product = cartItem.getProduct();

            int quantity = cartItem.getQuantity();

            // Validate quantity
            if (quantity <= 0) {
                throw new ApiException(
                        "Invalid product quantity",
                        HttpStatus.BAD_REQUEST
                );
            }

            // Validate stock
            if (quantity > product.getStockQuantity()) {
                throw new ApiException(
                        "Insufficient stock for product: " + product.getName(),
                        HttpStatus.BAD_REQUEST
                );
            }

            /*
             * Calculate unit price.
             *
             * ASSUMPTION:
             * Product has mrpPrice and discount fields.
             * Change these getters if your Product entity differs.
             */
            BigDecimal mrpPrice = product.getMrpPrice();

            BigDecimal discount = product.getDiscount();

            BigDecimal discountAmount = mrpPrice
                    .multiply(discount)
                    .divide(
                            BigDecimal.valueOf(100),
                            2,
                            java.math.RoundingMode.HALF_UP
                    );

            BigDecimal unitPrice = mrpPrice.subtract(discountAmount);

            BigDecimal itemTotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            totalPrice = totalPrice.add(itemTotal);

            // 10. Get attributes for this cart item
            List<CartItemAttribute> attributes =
                    attributesByCartItem.getOrDefault(
                            cartItem.getId(),
                            Collections.emptyList()
                    );

            // Extract selected ProductAttributeValue entities
            List<ProductAttributeValue> selectedAttributes =
                    attributes.stream()
                            .map(CartItemAttribute::getAttributeValue)
                            .toList();

            // 11. Create OrderItem
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(quantity)
                    .cartItemId(cartItem.getId())
                    .unitPrice(unitPrice)
                    .selectedAttributes(
                            new ArrayList<>(selectedAttributes)
                    )
                    .build();

            orderItems.add(orderItem);

            // 12. Reduce stock
//            product.setStockQuantity(
//                    product.getStockQuantity() - quantity
//            );
        }
        BigDecimal couponDiscount = BigDecimal.ZERO;
        Coupon coupon = null;
        if (couponCode != null && !couponCode.isBlank()) {

            coupon = couponRepo.findByCode(couponCode.trim())
                    .orElseThrow(() -> new ApiException(
                            "Invalid coupon code",
                            HttpStatus.BAD_REQUEST
                    ));

            // Check whether coupon is active
            if (!coupon.isActive()) {
                throw new ApiException(
                        "This coupon is no longer active",
                        HttpStatus.BAD_REQUEST
                );
            }

            // Check expiry
            if (coupon.getExpiresAt() != null &&
                    !coupon.getExpiresAt()
                            .isAfter(now)) {
                throw new ApiException(
                        "This coupon has expired",
                        HttpStatus.BAD_REQUEST
                );
            }

            // Check whether user has already used this coupon
            if (coupon.getUsedByUsers()
                    .contains(user)) {
                throw new ApiException(
                        "You have already used this coupon",
                        HttpStatus.BAD_REQUEST
                );
            }

            // Calculate coupon discount
            if (coupon.isPercentage()) {
                couponDiscount = totalPrice
                        .multiply(coupon.getDiscount())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            } else {
                couponDiscount = coupon.getDiscount()
                        .min(totalPrice);
            }

            // Ensure discount never exceeds order amount
            couponDiscount = couponDiscount.min(totalPrice);
        }
        // 13. Attach order items
        order.setOrderItems(orderItems);

        // 14. Set total
        BigDecimal finalAmount = totalPrice.subtract(couponDiscount);
        if (finalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(
                    "Coupon cannot make the order completely free.",
                    HttpStatus.BAD_REQUEST
            );
        }
        order.setTotalPrice(finalAmount);

        /*
         * 15. Initialize payment details.
         *
         * Adapt this to your actual PaymentDetails class.
         */
        PaymentDetails paymentDetails = PaymentDetails.builder()
                .paymentMethod(paymentMethod)
                .paymentStatus(PaymentStatus.PENDING)
                .couponCode(couponCode)
                .build();

        order.setPaymentDetails(paymentDetails);

        // 16. Save order
        Order savedOrder = orderRepo.save(order);

        if (paymentMethod == PaymentMethod.COD) {

            // Reduce stock
            for (OrderItem item : savedOrder.getOrderItems()) {
                Product product = item.getProduct();

                product.setStockQuantity(
                        product.getStockQuantity() - item.getQuantity()
                );

                Objects.requireNonNull(cacheManager.getCache("productDetails"))
                        .evict(product.getId());
            }

            // Mark coupon as used
            if (coupon != null) {
                user.getUsedCoupons()
                        .add(coupon);
                userRepo.save(user);
            }

            // Clear cart
            cart.getCartItems()
                    .clear();
            cartRepo.save(cart);
        }
        // 18. Return response
        return mapToOrderResponseDTO(savedOrder);
    }

    //Method to fetch all orders for user
    public List<OrderResponseDTO> getOrderForUser(Long userId, OrderStatus status) {

        Specification<Order> spec = OrderSpecification.hasUserId(userId)
                .and(OrderSpecification.hasStatus(status));

        return orderRepo.findAll(spec, Sort.by(Sort.Direction.DESC, "orderDate"))
                .stream()
                .map(this::mapToOrderResponseDTO)
                .toList();
    }

    //Method to get all orders for admin with optional keyword and status filters
    public Page<OrderResponseDTO> getOrdersForAdmin(String keyword, OrderStatus status, Pageable pageable) {

        Specification<Order> specification =
                OrderSpecification.search(keyword)
                        .and(OrderSpecification.hasStatus(status));

        return orderRepo.findAll(specification, pageable)
                .map(this::mapToOrderResponseDTO);
    }


    //Method to update order status
    @Transactional
    public void updateOrderStatus(Long orderId, OrderStatus status) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new ApiException(
                        "Order not found",
                        HttpStatus.NOT_FOUND
                ));

        PaymentDetails paymentDetails = order.getPaymentDetails();

        if (order.getOrderStatus() == OrderStatus.DELIVERED ||
                order.getOrderStatus() == OrderStatus.CANCELLED) {
            throw new ApiException(
                    "Cannot update an order that has already been delivered or cancelled",
                    HttpStatus.BAD_REQUEST
            );
        }

        // Handle admin cancellation
        if (status == OrderStatus.CANCELLED) {
            if (order.getOrderStatus() != OrderStatus.PENDING &&
                    order.getOrderStatus() != OrderStatus.CONFIRMED) {
                throw new ApiException(
                        "Cannot cancel an order after processing has started",
                        HttpStatus.BAD_REQUEST
                );
            }
            restoreStock(order);
            order.setOrderStatus(OrderStatus.CANCELLED);
            orderRepo.save(order);
            return;
        }

        // Prevent fulfilment of unpaid UPI orders
        if (paymentDetails.getPaymentMethod() == PaymentMethod.UPI &&
                paymentDetails.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ApiException(
                    "Cannot update order status because UPI payment is not completed",
                    HttpStatus.BAD_REQUEST
            );
        }

        // Mark COD payment as paid when delivered
        if (paymentDetails.getPaymentMethod() == PaymentMethod.COD &&
                status == OrderStatus.DELIVERED) {
            paymentDetails.setPaymentStatus(PaymentStatus.PAID);
        }

        order.setOrderStatus(status);
        orderRepo.save(order);
    }

    @Transactional
    public void cancelOrder(Long orderId, Long userId) {


        Order order = orderRepo.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ApiException(
                        "Order not found",
                        HttpStatus.NOT_FOUND
                ));

        if (order.getOrderStatus() == OrderStatus.DELIVERED ||
                order.getOrderStatus() == OrderStatus.CANCELLED) {

            throw new ApiException(
                    "This order cannot be cancelled",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (order.getOrderStatus() != OrderStatus.PENDING &&
                order.getOrderStatus() != OrderStatus.CONFIRMED) {

            throw new ApiException(
                    "Order cannot be cancelled after processing has started",
                    HttpStatus.BAD_REQUEST
            );
        }

        PaymentDetails paymentDetails = order.getPaymentDetails();

        if (paymentDetails.getPaymentMethod() == PaymentMethod.UPI &&
                paymentDetails.getPaymentStatus() == PaymentStatus.PAID) {

            throw new ApiException(
                    "Paid UPI orders require a separate refund process",
                    HttpStatus.BAD_REQUEST
            );
        }

        // Restore stock for COD orders
        if (paymentDetails.getPaymentMethod() == PaymentMethod.COD) {

            restoreStock(order);
        }

        order.setOrderStatus(OrderStatus.CANCELLED);

        orderRepo.save(order);
    }

    //Verify payment for a given order ID, user ID, and payment verification request
    @Transactional
    public OrderResponseDTO verifyPayment(Long orderId, Long userId, VerifyPaymentRequestDTO request) {
        // 1. Fetch order and verify ownership
        Order order = orderRepo.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() ->
                        new ApiException("Order not found", HttpStatus.NOT_FOUND));

        PaymentDetails paymentDetails = order.getPaymentDetails();


        // 2. Check payment state
        if (paymentDetails.getPaymentStatus() == PaymentStatus.PAID) {

            boolean samePayment =
                    Objects.equals(
                            paymentDetails.getRazorpayPaymentId(),
                            request.getRazorpayPaymentId()
                    );

            boolean sameRazorpayOrder =
                    Objects.equals(
                            paymentDetails.getRazorpayOrderId(),
                            request.getRazorpayOrderId()
                    );

            if (samePayment && sameRazorpayOrder) {
                return mapToOrderResponseDTO(order);
            }

            throw new ApiException(
                    "Payment has already been processed",
                    HttpStatus.BAD_REQUEST
            );
        }


        if (paymentDetails.getPaymentMethod() != PaymentMethod.UPI ||
                paymentDetails.getPaymentStatus() != PaymentStatus.PENDING ||
                order.getOrderStatus() != OrderStatus.PENDING) {

            throw new ApiException(
                    "Invalid payment request",
                    HttpStatus.BAD_REQUEST
            );
        }

        // 3. Verify Razorpay order ID
        if (!paymentDetails.getRazorpayOrderId()
                .equals(request.getRazorpayOrderId())) {

            throw new ApiException(
                    "Invalid Razorpay order ID",
                    HttpStatus.BAD_REQUEST
            );
        }

        // 4. Verify Razorpay signature
        try {
            String payload = request.getRazorpayOrderId()
                    + "|" + request.getRazorpayPaymentId();

            boolean isValid = Utils.verifySignature(
                    payload,
                    request.getRazorpaySignature(),
                    razorpayConfig.getKeySecret()
            );

            if (!isValid) {
                throw new ApiException(
                        "Payment signature verification failed",
                        HttpStatus.BAD_REQUEST
                );
            }
            // Fetch actual payment details from Razorpay
            com.razorpay.Payment razorpayPayment =
                    razorpayClient.payments.fetch(
                            request.getRazorpayPaymentId()
                    );

// Verify payment ID
            if (!request.getRazorpayPaymentId()
                    .equals(
                            razorpayPayment.get("id"))) {
                throw new ApiException(
                        "Invalid payment ID",
                        HttpStatus.BAD_REQUEST
                );
            }

// Verify Razorpay order ID
            if (!request.getRazorpayOrderId()
                    .equals(
                            razorpayPayment.get("order_id"))) {
                throw new ApiException(
                        "Payment does not belong to this order",
                        HttpStatus.BAD_REQUEST
                );
            }

// Verify payment status
            if (!"captured".equals(razorpayPayment.get("status"))) {
                throw new ApiException(
                        "Payment has not been captured",
                        HttpStatus.BAD_REQUEST
                );
            }

// Verify amount
            long expectedAmount = order.getTotalPrice()
                    .multiply(BigDecimal.valueOf(100))
                    .longValueExact();

            long actualAmount = Long.parseLong(
                    razorpayPayment.get("amount")
                            .toString()
            );

            if (expectedAmount != actualAmount) {
                throw new ApiException(
                        "Payment amount mismatch",
                        HttpStatus.BAD_REQUEST
                );
            }

// Verify currency
            if (!"INR".equals(razorpayPayment.get("currency"))) {
                throw new ApiException(
                        "Payment currency mismatch",
                        HttpStatus.BAD_REQUEST
                );
            }

        } catch (RazorpayException e) {
            throw new ApiException(
                    "Unable to verify payment with Razorpay",
                    HttpStatus.BAD_REQUEST
            );
        }

        // 5. Fetch user
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException(
                        "User not found",
                        HttpStatus.NOT_FOUND
                ));

        // 6. Reduce stock only after successful verification
        for (OrderItem item : order.getOrderItems()) {

            Product product = item.getProduct();

            if (product.getStockQuantity() < item.getQuantity()) {
                throw new ApiException(
                        "Insufficient stock for product: " + product.getName(),
                        HttpStatus.CONFLICT
                );
            }

            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity()
            );
        }

        // 7. Mark coupon as used
        String couponCode = paymentDetails.getCouponCode();

        if (couponCode != null && !couponCode.isBlank()) {

            Coupon coupon = couponRepo.findByCode(couponCode)
                    .orElseThrow(() -> new ApiException(
                            "Coupon not found",
                            HttpStatus.NOT_FOUND
                    ));

            coupon.getUsedByUsers()
                    .add(user);
            couponRepo.save(coupon);
        }

        // 8. Update payment details
        paymentDetails.setPaymentStatus(PaymentStatus.PAID);
        paymentDetails.setRazorpayPaymentId(
                request.getRazorpayPaymentId()
        );
        paymentDetails.setTransactionId(
                request.getRazorpayPaymentId()
        );

        // 9. Confirm order
        order.setOrderStatus(OrderStatus.CONFIRMED);

        orderRepo.save(order);

        // 10. Remove only the cart items included in this order

        Set<Long> orderedCartItemIds = order.getOrderItems()
                .stream()
                .map(OrderItem::getCartItemId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        "Cart not found",
                        HttpStatus.NOT_FOUND
                ));

        cart.getCartItems()
                .removeIf(
                        cartItem -> orderedCartItemIds.contains(cartItem.getId())
                );

        cartRepo.save(cart);

        return mapToOrderResponseDTO(order);
    }


    //Create Razorpay order for a given order ID and user ID
    public RazorpayOrderResponseDTO createRazorpayOrder(Long orderId, Long userId) {

        Order order = orderRepo.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ApiException(
                        "Order not found", HttpStatus.NOT_FOUND));

        PaymentDetails paymentDetails = order.getPaymentDetails();

        if (paymentDetails.getPaymentMethod() != PaymentMethod.UPI ||
                paymentDetails.getPaymentStatus() != PaymentStatus.PENDING ||
                order.getOrderStatus() != OrderStatus.PENDING) {
            throw new ApiException(
                    "Invalid or already processed payment",
                    HttpStatus.BAD_REQUEST);
        }

        try {
            String razorpayOrderId = paymentDetails.getRazorpayOrderId();

            // Reuse the existing Razorpay order when retrying payment.
            if (razorpayOrderId == null || razorpayOrderId.isBlank()) {

                long amount = order.getTotalPrice()
                        .multiply(BigDecimal.valueOf(100))
                        .longValueExact();

                JSONObject options = new JSONObject();
                options.put("amount", amount);
                options.put("currency", "INR");
                options.put("receipt", order.getOrderNumber());

                com.razorpay.Order razorpayOrder =
                        razorpayClient.orders.create(options);

                razorpayOrderId = razorpayOrder.get("id");

                paymentDetails.setRazorpayOrderId(razorpayOrderId);
                orderRepo.save(order);
            }

            long amount = order.getTotalPrice()
                    .multiply(BigDecimal.valueOf(100))
                    .longValueExact();

            return RazorpayOrderResponseDTO.builder()
                    .orderId(order.getId())
                    .razorpayOrderId(razorpayOrderId)
                    .keyId(razorpayConfig.getKeyId())
                    .amount(amount)
                    .currency("INR")
                    .build();

        } catch (RazorpayException e) {
            throw new ApiException(
                    "Unable to create Razorpay order",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void restoreStock(Order order) {

        if (order.getPaymentDetails()
                .getPaymentMethod() == PaymentMethod.COD) {

            for (OrderItem item : order.getOrderItems()) {

                Product product = item.getProduct();

                product.setStockQuantity(
                        product.getStockQuantity() + item.getQuantity()
                );
                // Evict cached product details
                Objects.requireNonNull(cacheManager.getCache("productDetails"))
                        .evict(product.getId());
            }
        }
    }

    private OrderResponseDTO mapToOrderResponseDTO(Order order) {
        Set<OrderItemResponseDTO> orderItems = order.getOrderItems()
                .stream()
                .map(item -> {

                    List<SelectedAttributeResponseDTO> selectedAttributes =
                            item.getSelectedAttributes()
                                    .stream()
                                    .map(attributeValue -> SelectedAttributeResponseDTO.builder()
                                            .id(attributeValue.getId())
                                            .name(attributeValue.getProductAttribute()
                                                    .getName())
                                            .value(attributeValue.getValue())
                                            .build()
                                    )
                                    .toList();

                    return OrderItemResponseDTO.builder()
                            .id(item.getId())
                            .productId(item.getProduct()
                                    .getId())
                            .productName(item.getProduct()
                                    .getName())
                            .imageUrl(
                                    item.getProduct()
                                            .getImageUrls()
                                            .isEmpty()
                                            ? null
                                            : item.getProduct()
                                            .getImageUrls()
                                            .getFirst()
                            )
                            .quantity(item.getQuantity())
                            .unitPrice(item.getUnitPrice())
                            .selectedAttributes(selectedAttributes)
                            .build();
                })
                .collect(Collectors.toSet());

        ShippingAddress shippingAddress = order.getShippingAddress();

        AddressResponseDTO addressDTO = AddressResponseDTO.builder()
                .locality(shippingAddress.getLocality())
                .city(shippingAddress.getCity())
                .state(shippingAddress.getState())
                .zipCode(shippingAddress.getZipCode())
                .country(shippingAddress.getCountry())
                .build();

        PaymentDetails paymentDetails = order.getPaymentDetails();

        return OrderResponseDTO.builder()
                .id(order.getId())
                .userId(order.getUser()
                        .getId())
                .userName(order.getUser()
                        .getName())
                .userEmail(order.getUser()
                        .getEmail())
                .orderStatus(order.getOrderStatus())
                .orderDate(order.getOrderDate())
                .orderNumber(order.getOrderNumber())
                .deliveryDate(order.getDeliveryDate())
                .shippingAddress(addressDTO)
                .paymentMethod(paymentDetails.getPaymentMethod())
                .paymentStatus(paymentDetails.getPaymentStatus())
                .paymentTransactionId(paymentDetails.getTransactionId())
                .orderItems(orderItems)
                .totalPrice(order.getTotalPrice())
                .build();
    }


}