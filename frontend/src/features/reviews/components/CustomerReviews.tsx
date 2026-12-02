import React from "react";

import { reviewApis } from "../../../shared/services/reviews";
import { type Review } from "../../../shared/types";
import {
  ChevronLeft,
  ChevronRight,
  Loader2,
  MessageSquareText,
  Star,
} from "lucide-react";
import ReviewCard from "./ReviewCard";
import CreateReview from "./CreateReview";
import ScrollReveal from "../../../shared/components/ui/ScrollReveal";
const PAGE_SIZE = 5;
const CustomerReviews: React.FC<{ productId: number }> = ({ productId }) => {
  const [loadingReviews, setLoadingReviews] = React.useState(true);
  const [reviews, setReviews] = React.useState<Review[]>([]);
  const [currentPage, setCurrentPage] = React.useState(0);
  const [totalPages, setTotalPages] = React.useState(0);
  const [totalElements, setTotalElements] = React.useState(0);
  const fetchReviews = React.useCallback(
    async (page: number) => {
      try {
        setLoadingReviews(true);

        const data = await reviewApis.getAll(productId, page, PAGE_SIZE);

        setReviews(data.content);
        setTotalPages(data.totalPages);
        setTotalElements(data.totalElements);
      } catch (err) {
        console.error("Failed to fetch reviews:", err);
      } finally {
        setLoadingReviews(false);
      }
    },
    [productId],
  );
  //Fetch all reviews of the product
  React.useEffect(() => {
    fetchReviews(currentPage);
  }, [fetchReviews, currentPage]);

  // Add newly created review to the list
  const handleReviewCreated = async () => {
    setCurrentPage(0);
    await fetchReviews(0);
  };
  const handleReviewUpdated = (updatedReview: Review) => {
    setReviews((prev) =>
      prev.map((review) =>
        review.id === updatedReview.id ? updatedReview : review,
      ),
    );
  };

  const handleReviewDeleted = (reviewId: number) => {
    setReviews((prev) => prev.filter((review) => review.id !== reviewId));
    setTotalElements((prev) => prev - 1);
  };

  return (
    <section className="mx-auto mt-10 max-w-5xl overflow-hidden rounded-3xl border border-border bg-surface shadow-sm">
      {/* Header */}
      <div className="flex flex-col gap-4 border-b border-border bg-gradient-to-r from-surface-alt/70 to-surface px-6 py-6 sm:flex-row sm:items-center sm:justify-between sm:px-8">
        <div className="flex items-center gap-4">
          <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-primary/10 text-primary">
            <MessageSquareText className="h-5 w-5" />
          </span>
          <div>
            <h2 className="text-xl font-bold tracking-tight text-text-primary md:text-2xl">
              Customer reviews
            </h2>
            <p className="mt-1 text-sm text-text-muted">
              Honest feedback from people who bought this product
            </p>
          </div>
        </div>

        <span className="inline-flex w-fit items-center gap-2 rounded-full border border-border bg-surface px-3.5 py-2 text-sm font-semibold text-text-secondary shadow-xs">
          <Star className="h-4 w-4 fill-amber-400 text-amber-400" />
          {totalElements} {totalElements === 1 ? "Review" : "Reviews"}
        </span>
      </div>

      {/* Create Review */}
      <div className="px-5 pt-6 sm:px-8 sm:pt-8">
        <CreateReview
          productId={productId}
          onReviewCreated={handleReviewCreated}
        />
      </div>
      {/* Reviews */}
      {loadingReviews ? (
        <div className="flex flex-col items-center justify-center gap-3 px-6 py-14">
          <Loader2 className="h-7 w-7 animate-spin text-primary" />
          <p className="text-sm text-text-muted">Loading reviews...</p>
        </div>
      ) : reviews.length > 0 ? (
        <>
          <div className="grid gap-4 px-5 pb-6 sm:grid-cols-2 sm:px-8">
            {reviews.map((review, index) => (
              <ScrollReveal key={review.id} delay={(index % 2) * 0.06}>
                <ReviewCard
                  review={review}
                  onReviewUpdated={handleReviewUpdated}
                  onReviewDeleted={handleReviewDeleted}
                />
              </ScrollReveal>
            ))}
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-border px-5 py-5 sm:px-8">
              <button
                onClick={() => setCurrentPage((prev) => prev - 1)}
                disabled={currentPage === 0}
                className="inline-flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-sm font-medium text-text-secondary transition hover:bg-surface-alt disabled:cursor-not-allowed disabled:opacity-40"
              >
                <ChevronLeft className="h-4 w-4" />
                Previous
              </button>

              <span className="text-sm text-text-muted">
                Page {currentPage + 1} of {totalPages}
              </span>

              <button
                onClick={() => setCurrentPage((prev) => prev + 1)}
                disabled={currentPage === totalPages - 1}
                className="inline-flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-sm font-medium text-text-secondary transition hover:bg-surface-alt disabled:cursor-not-allowed disabled:opacity-40"
              >
                Next
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          )}
        </>
      ) : (
        <div className="flex flex-col items-center px-6 py-14 text-center">
          <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-amber-50 ring-1 ring-amber-100">
            <Star className="h-7 w-7 text-amber-400" />
          </div>

          <h3 className="text-base font-semibold text-text-primary">
            No reviews yet
          </h3>

          <p className="mt-1 text-sm text-text-muted">
            Be the first to share your experience with this product.
          </p>
        </div>
      )}
    </section>
  );
};

export default CustomerReviews;
