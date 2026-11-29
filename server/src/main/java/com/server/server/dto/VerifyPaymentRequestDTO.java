package com.server.server.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class VerifyPaymentRequestDTO {
    private String razorpayOrderId;

    private String razorpayPaymentId;

    private String razorpaySignature;
}
