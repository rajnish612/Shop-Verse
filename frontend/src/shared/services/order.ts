import type { Order, OrderStatus } from "../types";
import api from "./api";
import type { PaymentMethod } from "./index";
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
export interface CreateOrderRequest {
  userId: number;
  addressId: number;
  paymentMethod: PaymentMethod;
  couponCode: string | null;
}
export interface RazorpayOrderResponse {
  orderId: number;
  razorpayOrderId: string;
  keyId: string;
  amount: number;
  currency: string;
}

export interface VerifyPaymentRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}
export const orderApis = {
  //Create order
  async createOrder(request: CreateOrderRequest): Promise<Order> {
    const response = await api.post<Order>(
      `/order/create/${request.addressId}`,
      null,
      {
        params: {
          userId: request.userId,
          paymentMethod: request.paymentMethod,
          couponCode: request.couponCode || undefined,
        },
      },
    );

    return response.data;
  },
  createRazorpayOrder: async (
    orderId: number,
  ): Promise<RazorpayOrderResponse> => {
    const response = await api.post(`/order/payment/razorpay/${orderId}`);

    return response.data;
  },

  verifyPayment: async (
    orderId: number,
    data: VerifyPaymentRequest,
  ): Promise<Order> => {
    const response = await api.post(`/order/payment/verify/${orderId}`, data);

    return response.data;
  },
  //Get all orders for user
  async getOrdersForUser(status?: OrderStatus): Promise<Order[]> {
    const response = await api.get<Order[]>("/order", {
      params: {
        status: status || undefined,
      },
    });

    return response.data;
  },

  //Get all orders for admin
  async getAllForAdmin(
    keyWord?: string,
    orderStatus?: OrderStatus,
    page: number = 0,
    size: number = 10,
  ): Promise<PageResponse<Order>> {
    const params = new URLSearchParams();

    if (keyWord) {
      params.append("keyword", keyWord);
    }

    if (orderStatus) {
      params.append("status", orderStatus);
    }
    params.append("page", page.toString());
    params.append("size", size.toString());

    const response = await api.get<PageResponse<Order>>(
      `/order/all?${params.toString()}`,
    );
    return response.data;
  },
  //Updat order status
  async updateStatus(orderId: number, status: OrderStatus): Promise<void> {
    await api.patch(`/order/update/status/${orderId}/${status}`);
  },
  // Cancel order (user)
  async cancelOrder(orderId: number): Promise<void> {
    await api.patch(`/order/cancel/${orderId}`);
  },
};
