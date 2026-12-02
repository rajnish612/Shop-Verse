import { Check, Loader2, Pencil, Star, Trash2, X } from "lucide-react";
import { type Review } from "../../../shared/types";
import UserAvatar from "../../../shared/components/ui/UserAvatar";
import { useAuth } from "../../../app/providers/AuthContext";
import React from "react";
import { toast } from "sonner";
import { reviewApis } from "../../../shared/services/reviews";
interface ReviewCardProps {
  review: Review;
  onReviewUpdated: (review: Review) => void;
  onReviewDeleted: (reviewId: number) => void;
}

const ReviewCard = ({
  review,
  onReviewUpdated,
  onReviewDeleted,
}: ReviewCardProps) => {
  const { user } = useAuth();
  const isOwner = user?.id === review.userId;
  const [isEditing, setIsEditing] = React.useState(false);
  const [rating, setRating] = React.useState(review.rating);
  const [text, setText] = React.useState(review.text);
  const [loading, setLoading] = React.useState(false);
  const formattedDate = new Date(review.createdAt).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });

  const handleUpdate = async () => {
    if (rating < 1 || rating > 5) {
      toast.error("Please select a rating.");
      return;
    }

    if (!text.trim()) {
      toast.error("Please write your review.");
      return;
    }

    try {
      setLoading(true);

      const updatedReview = await reviewApis.updateReview(review.id, {
        rating,
        text: text.trim(),
      });

      onReviewUpdated(updatedReview);
      setIsEditing(false);
      toast.success("Review updated successfully");
    } catch (err) {
      console.error("Failed to update review:", err);
      toast.error("Failed to update review");
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async () => {
    const confirmed = window.confirm(
      "Are you sure you want to delete this review?",
    );

    if (!confirmed) return;

    try {
      setLoading(true);
      await reviewApis.deleteReview(review.id);
      onReviewDeleted(review.id);
      toast.success("Review deleted successfully");
    } catch (err) {
      console.error("Failed to delete review:", err);
      toast.error("Failed to delete review");
    } finally {
      setLoading(false);
    }
  };

  const handleCancelEdit = () => {
    setRating(review.rating);
    setText(review.text);
    setIsEditing(false);
  };

  return (
    <article className="rounded-2xl border border-border bg-surface p-5 shadow-xs transition hover:border-primary/20 hover:shadow-md sm:p-6">
      <div className="flex items-start justify-between gap-3">
        <div className="flex min-w-0 items-center gap-3">
          <UserAvatar
            name={review.username}
            avatarUrl={review.avatar}
            className="h-11 w-11 border-2 border-surface text-xs shadow-sm ring-1 ring-border"
          />

          <div className="min-w-0">
            <h3 className="truncate text-sm font-bold text-text-primary">
              {review.username}
            </h3>
            <p className="mt-0.5 text-xs text-text-muted">{formattedDate}</p>
          </div>
        </div>

        {!isEditing && (
          <div className="inline-flex shrink-0 items-center gap-1 rounded-full bg-amber-50 px-2.5 py-1.5 ring-1 ring-amber-100">
            {Array.from({ length: 5 }, (_, index) => (
              <Star
                key={index}
                size={13}
                className={
                  index < review.rating
                    ? "fill-yellow-400 text-yellow-400"
                    : "text-amber-200"
                }
              />
            ))}
            <span className="ml-1 text-xs font-bold text-amber-800">
              {review.rating}/5
            </span>
          </div>
        )}
      </div>

      {isEditing ? (
        <div className="mt-5 space-y-4">
          <div className="flex items-center gap-1.5">
            {[1, 2, 3, 4, 5].map((star) => (
              <button
                key={star}
                type="button"
                onClick={() => setRating(star)}
                className="rounded p-1"
                aria-label={`Rate ${star} out of 5`}
              >
                <Star
                  className={`h-6 w-6 ${
                    star <= rating
                      ? "fill-amber-400 text-amber-400"
                      : "text-text-muted/50"
                  }`}
                />
              </button>
            ))}
            <span className="ml-2 text-xs font-semibold text-text-secondary">
              {rating}/5
            </span>
          </div>

          <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={4}
            maxLength={1000}
            className="w-full resize-none rounded-xl border border-border bg-surface px-4 py-3 text-sm text-text-primary outline-none focus:border-primary focus:ring-4 focus:ring-primary/10"
          />

          <div className="flex items-center justify-between gap-3">
            <span className="text-xs text-text-muted">{text.length}/1000</span>

            <div className="flex gap-2">
              <button
                type="button"
                onClick={handleCancelEdit}
                disabled={loading}
                className="inline-flex items-center gap-1.5 rounded-lg border border-border px-3 py-2 text-sm font-medium text-text-secondary hover:bg-surface-alt"
              >
                <X size={15} />
                Cancel
              </button>

              <button
                type="button"
                onClick={handleUpdate}
                disabled={loading}
                className="inline-flex items-center gap-1.5 rounded-lg bg-primary px-3 py-2 text-sm font-semibold text-white disabled:opacity-60"
              >
                {loading ? (
                  <Loader2 size={15} className="animate-spin" />
                ) : (
                  <Check size={15} />
                )}
                Save
              </button>
            </div>
          </div>
        </div>
      ) : (
        <>
          <p className="mt-4 whitespace-pre-line text-sm leading-6 text-text-secondary">
            {review.text}
          </p>

          {isOwner && (
            <div className="mt-5 flex justify-end gap-2 border-t border-border pt-4">
              <button
                type="button"
                onClick={() => setIsEditing(true)}
                disabled={loading}
                className="inline-flex items-center gap-1.5 rounded-lg border border-border px-3 py-2 text-xs font-semibold text-text-secondary transition hover:bg-surface-alt"
              >
                <Pencil size={14} />
                Edit
              </button>

              <button
                type="button"
                onClick={handleDelete}
                disabled={loading}
                className="inline-flex items-center gap-1.5 rounded-lg border border-red-200 px-3 py-2 text-xs font-semibold text-red-600 transition hover:bg-red-50"
              >
                <Trash2 size={14} />
                Delete
              </button>
            </div>
          )}
        </>
      )}
    </article>
  );
};

export default ReviewCard;
