import { Star } from "lucide-react";
import { type Review } from "../../../shared/types";
import UserAvatar from "../../../shared/components/ui/UserAvatar";
interface ReviewCardProps {
  review: Review;
}

const ReviewCard = ({ review }: ReviewCardProps) => {
  const formattedDate = new Date(review.createdAt).toLocaleDateString("en-IN", {
    day: "numeric",
    month: "short",
    year: "numeric",
  });

  return (
    <article className="rounded-2xl border border-border bg-surface p-5 shadow-xs transition hover:border-primary/20 hover:shadow-md sm:p-6">
      {/* User details */}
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

        {/* Rating */}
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
      </div>

      {/* Review text */}
      <p className="mt-4 whitespace-pre-line text-sm leading-6 text-text-secondary">
        {review.text}
      </p>
    </article>
  );
};

export default ReviewCard;
