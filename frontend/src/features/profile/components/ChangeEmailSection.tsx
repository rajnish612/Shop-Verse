import { useState } from "react";
import { Mail, ShieldCheck, ArrowLeft, Loader2 } from "lucide-react";
import { toast } from "sonner";
import { userApi } from "../../../shared/services/users";

import { useAuth } from "../../../app/providers/AuthContext";
const ChangeEmailSection = () => {
  const { refreshUser } = useAuth();

  const [newEmail, setNewEmail] = useState("");
  const [otp, setOtp] = useState("");
  const [otpSent, setOtpSent] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSendOtp = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!newEmail.trim()) {
      toast.error("Please enter your new email address");
      return;
    }

    setLoading(true);

    try {
      await userApi.requestEmailChange(newEmail.trim());
      setOtpSent(true);
      toast.success("Verification OTP sent to your new email");
    } catch (error: any) {
      toast.error(
        error.response?.data?.message || "Failed to send verification OTP",
      );
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!/^\d{6}$/.test(otp)) {
      toast.error("Please enter a valid 6-digit OTP");
      return;
    }

    setLoading(true);

    try {
      await userApi.verifyEmailChange(otp);
      await refreshUser();

      toast.success("Email address updated successfully");

      setNewEmail("");
      setOtp("");
      setOtpSent(false);
    } catch (error: any) {
      toast.error(error.response?.data?.message || "Failed to verify OTP");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mt-4 rounded-xl border border-border bg-surface-alt/40 p-4">
      {!otpSent ? (
        <form onSubmit={handleSendOtp} className="space-y-3">
          <div>
            <label className="mb-2 block text-xs font-semibold text-text-primary">
              New Email Address
            </label>

            <div className="relative">
              <Mail
                size={16}
                className="absolute left-3 top-1/2 -translate-y-1/2 text-text-muted"
              />
              <input
                type="email"
                required
                value={newEmail}
                onChange={(e) => setNewEmail(e.target.value)}
                placeholder="Enter your new email"
                className="w-full rounded-lg border border-border bg-surface py-2.5 pl-10 pr-3 text-sm text-text-primary outline-none transition focus:border-primary"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
            aria-label={loading ? "Sending verification code" : undefined}
          >
            {loading ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              "Send Verification OTP"
            )}
          </button>
        </form>
      ) : (
        <form onSubmit={handleVerifyOtp} className="space-y-3">
          <div>
            <div className="mb-2 flex items-center gap-2">
              <ShieldCheck size={16} className="text-primary" />
              <label className="text-xs font-semibold text-text-primary">
                Enter Verification OTP
              </label>
            </div>

            <p className="mb-3 text-xs text-text-secondary">
              We sent a 6-digit verification code to{" "}
              <span className="font-semibold text-text-primary">
                {newEmail}
              </span>
            </p>

            <input
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={6}
              required
              value={otp}
              onChange={(e) =>
                setOtp(e.target.value.replace(/\D/g, "").slice(0, 6))
              }
              placeholder="000000"
              className="w-full rounded-lg border border-border bg-surface px-3 py-2.5 text-center text-lg font-semibold tracking-[0.5em] text-text-primary outline-none transition focus:border-primary"
            />
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <button
              type="submit"
              disabled={loading || otp.length !== 6}
              className="rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-white transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-60"
              aria-label={loading ? "Verifying email" : undefined}
            >
              {loading ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                "Verify & Update Email"
              )}
            </button>

            <button
              type="button"
              disabled={loading}
              onClick={() => {
                setOtp("");
                setOtpSent(false);
              }}
              className="inline-flex items-center gap-1 text-sm font-medium text-text-secondary transition hover:text-text-primary"
            >
              <ArrowLeft size={14} />
              Change email
            </button>
          </div>
        </form>
      )}
    </div>
  );
};

export default ChangeEmailSection;
