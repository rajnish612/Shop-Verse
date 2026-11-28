import type { Review } from "../types";
import api from "./api";

export interface CreateReviewRequest {
  rating: number;
  text: string;
  productId: number;
}
export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
  empty: boolean;
}
export const reviewApis = {
  //Get all reviews for specific product
  async getAll(
    productId: number,
    page: number = 0,
    size: number = 5,
  ): Promise<PaginatedResponse<Review>> {
    const { data } = await api.get(
      `/review/product/${productId}?page=${page}&size=${size}`,
    );
    return data;
  },

  //create a product review
  async createReview(
    productId: number,
    request: CreateReviewRequest,
  ): Promise<Review> {
    const { data } = await api.post(
      `/review/product/${productId}?userId=${1}`,
      request,
    );
    return data;
  },
};
