import React from "react";
import { Loader2, Star } from "lucide-react";
import { reviewApis } from "../../../shared/services/reviews";
import { type Review } from "../../../shared/types";
import { toast } from "sonner";

interface CreateReviewProps {
  productId: number;
  onReviewCreated: () => void;
}

const CreateReview: React.FC<CreateReviewProps> = ({
  productId,
  onReviewCreated,
}) => {
  const [rating, setRating] = React.useState(0);
  const [hoverRating, setHoverRating] = React.useState(0);
  const [text, setText] = React.useState("");
  const [loading, setLoading] = React.useState(false);

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    if (rating === 0) {
      toast.error("Please select a rating.");
      return;
    }

    if (!text.trim()) {
      toast.error("Please write your review.");
      return;
    }

    try {
      setLoading(true);

      const newReview = await reviewApis.createReview(productId, {
        rating,
        text: text.trim(),
        productId,
      });

      onReviewCreated();
      toast.success("Review created successfully");
      setRating(0);
      setText("");
    } catch (err) {
      console.error("Error creating review:", err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mb-7 rounded-2xl border border-border bg-surface-alt/70 p-5 sm:p-6">
      <div className="flex flex-col gap-1 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h3 className="text-lg font-bold tracking-tight text-text-primary">
            Write a review
          </h3>

          <p className="mt-1 text-sm text-text-muted">
            Share your experience and help other shoppers.
          </p>
        </div>
        <span className="text-xs font-medium text-text-muted">
          Your feedback matters
        </span>
      </div>

      <form onSubmit={handleSubmit} className="mt-5 space-y-5">
        {/* Rating */}
        <div>
          <label className="mb-2 block text-sm font-semibold text-text-secondary">
            Your Rating
          </label>

          <div className="flex items-center gap-1.5">
            {[1, 2, 3, 4, 5].map((star) => (
              <button
                key={star}
                type="button"
                onClick={() => setRating(star)}
                onMouseEnter={() => setHoverRating(star)}
                onMouseLeave={() => setHoverRating(0)}
                className="rounded-lg p-1 transition hover:scale-110 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-400"
                aria-label={`Rate ${star} out of 5`}
              >
                <Star
                  className={`h-7 w-7 ${
                    star <= (hoverRating || rating)
                      ? "fill-amber-400 text-amber-400"
                      : "text-text-muted/50"
                  }`}
                />
              </button>
            ))}

            <span className="ml-2 rounded-full bg-surface px-2.5 py-1 text-xs font-semibold text-text-secondary ring-1 ring-border">
              {rating > 0 ? `${rating}/5` : "Select a rating"}
            </span>
          </div>
        </div>

        {/* Review text */}
        <div>
          <label
            htmlFor="review-text"
            className="mb-2 block text-sm font-semibold text-text-secondary"
          >
            Your Review
          </label>

          <textarea
            id="review-text"
            value={text}
            onChange={(e) => setText(e.target.value)}
            placeholder="What did you like or dislike about this product?"
            rows={4}
            maxLength={1000}
            className="w-full resize-none rounded-xl border border-border bg-surface px-4 py-3 text-sm leading-6 text-text-primary outline-none transition placeholder:text-text-muted/70 focus:border-primary focus:ring-4 focus:ring-primary/10"
          />

          <p className="mt-2 text-right text-xs text-text-muted">
            {text.length}/1000
          </p>
        </div>

        {/* Submit */}
        <button
          type="submit"
          disabled={loading}
          className="inline-flex min-w-[160px] items-center justify-center gap-2 rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-md disabled:cursor-not-allowed disabled:opacity-60 disabled:hover:translate-y-0"
        >
          {loading ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              Submitting...
            </>
          ) : (
            "Submit Review"
          )}
        </button>
      </form>
    </div>
  );
};

export default CreateReview;
