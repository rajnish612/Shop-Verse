import React from "react";
import { Camera, Loader2 } from "lucide-react";
import { toast } from "sonner";
import UserAvatar from "../../../shared/components/ui/UserAvatar";
import { uploadImage } from "../../../shared/services/cloudinary";
import { useAuth } from "../../../app/providers/AuthContext";
import { userApi } from "../../../shared/services/users";
const AvatarUpload = () => {
  const { user, updateUser } = useAuth();
  const [loading, setLoading] = React.useState(false);
  const inputRef = React.useRef<HTMLInputElement>(null);

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith("image/")) {
      toast.error("Please select a valid image");
      e.target.value = "";
      return;
    }

    if (file.size > 5 * 1024 * 1024) {
      toast.error("Image must be smaller than 5 MB");
      e.target.value = "";
      return;
    }

    try {
      setLoading(true);

      const avatarUrl = await uploadImage(file);
      const updatedUser = await userApi.updateAvatar(avatarUrl);

      updateUser(updatedUser);

      toast.success("Profile picture updated successfully");
    } catch (error) {
      console.error("Avatar upload failed:", error);
      toast.error("Failed to update profile picture");
    } finally {
      setLoading(false);
      e.target.value = "";
    }
  };

  if (!user) return null;

  return (
    <div className="relative w-fit">
      <UserAvatar
        name={user.name}
        avatarUrl={user.avatar}
        className="h-24 w-24 border-4 border-surface text-3xl shadow-md"
      />

      <button
        type="button"
        onClick={() => inputRef.current?.click()}
        disabled={loading}
        aria-label="Change profile picture"
        className="absolute bottom-0 right-0 flex h-9 w-9 items-center justify-center rounded-full border-2 border-surface bg-primary text-white shadow-md transition hover:scale-105 disabled:opacity-60"
      >
        {loading ? (
          <Loader2 size={16} className="animate-spin" />
        ) : (
          <Camera size={16} />
        )}
      </button>

      <input
        ref={inputRef}
        type="file"
        accept="image/png,image/jpeg,image/webp"
        onChange={handleUpload}
        className="hidden"
      />
    </div>
  );
};

export default AvatarUpload;
