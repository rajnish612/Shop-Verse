import { UserRound } from "lucide-react";

interface UserAvatarProps {
  name?: string | null;
  avatarUrl?: string | null;
  className?: string;
}

const getInitials = (name?: string | null) =>
  name
    ?.trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join("") || "";

const UserAvatar = ({ name, avatarUrl, className = "" }: UserAvatarProps) => {
  const initials = getInitials(name);

  return (
    <span
      role="img"
      aria-label={`${name?.trim() || "User"} avatar`}
      className={`relative inline-flex shrink-0 items-center justify-center overflow-hidden rounded-full bg-gradient-to-br from-indigo-500 to-violet-600 font-semibold text-white ${className}`}
    >
      <span aria-hidden="true">
        {initials || <UserRound className="h-1/2 w-1/2" strokeWidth={1.8} />}
      </span>
      {avatarUrl && (
        <img
          key={avatarUrl}
          src={avatarUrl}
          alt=""
          referrerPolicy="no-referrer"
          onError={(event) => {
            event.currentTarget.style.display = "none";
          }}
          className="absolute inset-0 h-full w-full object-cover"
        />
      )}
    </span>
  );
};

export default UserAvatar;
