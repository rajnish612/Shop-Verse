package com.server.server.entity;


import com.server.server.domain.PaymentMethod;
import com.server.server.domain.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;


//
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentDetails {
    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    @Column(unique = true, nullable = true)
    private String transactionId;

    private String razorpayOrderId;
    private String razorpayRefundId;
    private String refundIdempotencyKey;
    private String razorpayPaymentId;
    private String couponCode;
}
