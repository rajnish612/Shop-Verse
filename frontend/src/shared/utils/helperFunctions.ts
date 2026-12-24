import { type CreateProductRequest } from "../services/products";
import { OrderStatus, type Order } from "../types";
export interface ProductFormErrors {
  name?: string;
  description?: string;
  categoryId?: string;
  mrpPrice?: string;
  discount?: string;
  stockQuantity?: string;
  attributeValueIds?: string;
}
export const resizeImage = (src: string) => {
  if (!src?.includes("images.unsplash.com")) return src;

  const url = new URL(src);
  url.searchParams.set("w", "500");
  url.searchParams.set("h", "500");
  url.searchParams.set("fit", "crop");
  url.searchParams.set("auto", "format");
  url.searchParams.set("q", "75");
  return url.toString();
};
export const validateProductCreationForm = (
  formData: CreateProductRequest,
): ProductFormErrors => {
  const errors: ProductFormErrors = {};

  if (!formData.name.trim()) {
    errors.name = "Product name is required";
  }

  if (!formData.description.trim()) {
    errors.description = "Description is required";
  }

  if (formData.categoryId <= 0) {
    errors.categoryId = "Please select a category";
  }

  if (!Number.isFinite(formData.mrpPrice) || formData.mrpPrice <= 0) {
    errors.mrpPrice = "MRP must be greater than 0";
  }

  if (
    !Number.isFinite(formData.discount) ||
    formData.discount < 0 ||
    formData.discount > 100
  ) {
    errors.discount = "Discount must be between 0 and 100";
  }

  if (!Number.isInteger(formData.stockQuantity) || formData.stockQuantity < 0) {
    errors.stockQuantity = "Stock must be a non-negative integer";
  }

  if (formData.attributeValueIds.length === 0) {
    errors.attributeValueIds = "Select at least one attribute value";
  }

  return errors;
};
export function formatPrice(price: number): string {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(price);
}

export function formatDate(dateString: string): string {
  return new Date(dateString).toLocaleDateString("en-IN", {
    year: "numeric",
    month: "long",
    day: "numeric",
  });
}

export function getDiscountedPrice(mrpPrice: number, discount: number): number {
  return Math.round(mrpPrice * (1 - discount / 100));
}
export const canCancelOrder = (order: Order): boolean => {
  const eligibleStatus =
    order.orderStatus === OrderStatus.PENDING ||
    order.orderStatus === OrderStatus.CONFIRMED;

  const unpaidUpi =
    order.paymentMethod === "UPI" && order.paymentStatus === "PAID";

  return eligibleStatus && !unpaidUpi;
};
