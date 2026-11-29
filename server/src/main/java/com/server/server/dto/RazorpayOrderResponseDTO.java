package com.server.server.dto;



import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RazorpayOrderResponseDTO {

    private Long orderId;
    private String razorpayOrderId;
    private String keyId;
    private Long amount;
    private String currency;
}