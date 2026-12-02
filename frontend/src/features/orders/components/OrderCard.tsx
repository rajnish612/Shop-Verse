import React, { useState } from "react";
import { CalendarDays, CreditCard, Loader2, Wallet, XCircle } from "lucide-react";
import type { Order } from "../../../shared/types";
import { OrderStatus } from "../../../shared/types";
import { orderApis } from "../../../shared/services/order";
import OrderItemCard from "./OrderItemCard";
import { toast } from "sonner";

interface OrderCardProps {
  order: Order;
  onOrderCancelled?: () => void;
}

const formatPrice = (price: number) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(price);

const formatDate = (date: string) =>
  new Date(date).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });

const getStatusStyle = (status: string) => {
  switch (status) {
    case "CONFIRMED":
      return "bg-blue-100 text-blue-700";
    case "SHIPPED":
      return "bg-purple-100 text-purple-700";
    case "DELIVERED":
      return "bg-green-100 text-green-700";
    case "CANCELLED":
      return "bg-red-100 text-red-700";
    case "PENDING":
      return "bg-yellow-100 text-yellow-700";
    default:
      return "bg-gray-100 text-gray-700";
  }
};

const OrderCard: React.FC<OrderCardProps> = ({ order, onOrderCancelled }) => {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const canCancel =
    (order.orderStatus === OrderStatus.PENDING ||
      order.orderStatus === OrderStatus.CONFIRMED) &&
    !(order.paymentMethod === "UPI" && order.paymentStatus === "PAID");
  const canContinuePayment =
    order.orderStatus === OrderStatus.PENDING &&
    order.paymentMethod === "UPI" &&
    order.paymentStatus === "PENDING";
  const handleCancelOrder = async () => {
    const confirmed = window.confirm(
      `Are you sure you want to cancel order #${order.id}?`,
    );

    if (!confirmed) return;

    try {
      setLoading(true);
      setError("");

      await orderApis.cancelOrder(order.id);

      onOrderCancelled?.();
    } catch (err) {
      console.error("Failed to cancel order:", err);
      setError("Unable to cancel this order. Please try again.");
    } finally {
      setLoading(false);
    }
  };
  const handleContinuePayment = async () => {
    if (loading) return;

    let paymentHandlerStarted = false;

    try {
      setLoading(true);
      setError("");

      // Create/retrieve Razorpay order for the existing pending order.
      const razorpayOrder = await orderApis.createRazorpayOrder(order.id);

      if (!window.Razorpay) {
        toast.error("Payment gateway is unavailable. Please try again.");
        setLoading(false);
        return;
      }

      const options = {
        key: razorpayOrder.keyId,
        amount: razorpayOrder.amount,
        currency: razorpayOrder.currency,
        name: "ShopVerse",
        description: `Payment for order #${order.id}`,
        order_id: razorpayOrder.razorpayOrderId,

        handler: async (response: {
          razorpay_payment_id: string;
          razorpay_order_id: string;
          razorpay_signature: string;
        }) => {
          paymentHandlerStarted = true;

          try {
            await orderApis.verifyPayment(order.id, {
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });

            toast.success("Payment successful!");

            // Refresh the orders list.
            onOrderCancelled?.();
          } catch (error) {
            console.error("Payment verification failed:", error);

            toast.error(
              "Payment verification failed. Please contact support if your account was debited.",
            );
          } finally {
            setLoading(false);
          }
        },

        modal: {
          ondismiss: () => {
            setLoading(false);

            if (!paymentHandlerStarted) {
              toast.info("Payment was not completed. You can try again.");
            }
          },
        },
      };

      const razorpay = new window.Razorpay(options);
      razorpay.open();
    } catch (error) {
      console.error("Failed to continue payment:", error);
      toast.error("Unable to process payment. Please try again.");
      setLoading(false);
    }
  };
  return (
    <article className="rounded-2xl border border-gray-200 bg-white p-5 shadow-sm transition hover:shadow-md">
      {/* Order header */}
      <div className="flex flex-col gap-3 border-b border-gray-100 pb-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p className="text-sm text-gray-500">Order #{order.id}</p>

          <div className="mt-1 flex items-center gap-2 text-sm text-gray-600">
            <CalendarDays size={15} />
            <span>Placed on {formatDate(order.orderDate)}</span>
          </div>
        </div>

        <span
          className={`w-fit rounded-full px-3 py-1 text-xs font-semibold ${getStatusStyle(
            order.orderStatus,
          )}`}
        >
          {order.orderStatus.replaceAll("_", " ")}
        </span>
      </div>

      {/* Order items */}
      <div className="space-y-2 py-4">
        {order.orderItems.map((item) => (
          <OrderItemCard key={item.id} item={item} />
        ))}
      </div>

      {/* Order footer */}
      <div className="flex flex-col gap-3 border-t border-gray-100 pt-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-2 text-sm text-gray-500">
          <CreditCard size={15} />
          <span>
            {order.paymentMethod} · {order.paymentStatus}
          </span>
        </div>

        <p className="text-lg font-bold text-gray-900">
          Total: {formatPrice(order.totalPrice)}
        </p>
      </div>

      {/* Order actions */}
      {(canContinuePayment || canCancel) && (
        <div className="mt-4 flex flex-wrap justify-end gap-3 border-t border-gray-100 pt-4">
          {canContinuePayment && (
            <button
              onClick={handleContinuePayment}
              disabled={loading}
              className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-white transition hover:bg-primary-dark disabled:cursor-not-allowed disabled:opacity-50"
              aria-label={loading ? "Continuing payment" : undefined}
            >
              {loading ? (
                <Loader2 size={16} className="animate-spin" />
              ) : (
                <>
                  <Wallet size={16} />
                  Continue Payment
                </>
              )}
            </button>
          )}

          {canCancel && (
            <button
              onClick={handleCancelOrder}
              disabled={loading}
              className="inline-flex items-center gap-2 rounded-xl border border-red-200 px-4 py-2 text-sm font-semibold text-red-600 transition hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-50"
              aria-label={loading ? "Cancelling order" : undefined}
            >
              {loading ? (
                <Loader2 size={16} className="animate-spin" />
              ) : (
                <>
                  <XCircle size={16} />
                  Cancel Order
                </>
              )}
            </button>
          )}
        </div>
      )}

      {error && <p className="mt-3 text-right text-sm text-red-600">{error}</p>}
    </article>
  );
};

export default OrderCard;
