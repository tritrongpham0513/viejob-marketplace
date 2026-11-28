import type { ReactNode } from "react";
import { AlertCircle, BadgeCheck, Clock, FileX2 } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import {
  VERIFICATION_STATUS_LABELS,
  deriveVerificationStatus,
  verificationHint,
} from "@/features/shared/lib/employer-verification";
import { cn } from "cn";
import type { EmployerVerificationStatus } from "@/features/shared/types";

interface VerificationBannerProps {
  isVerified: boolean;
  submittedAt?: string | null;
  rejectedReason?: string | null;
  /** Trạng thái do backend tính sẵn — ưu tiên hơn `deriveVerificationStatus`. */
  status?: EmployerVerificationStatus;
  /** Nội dung bổ sung (vd: nút "Xem hồ sơ", link). */
  action?: ReactNode;
  className?: string;
}

/** Màu viền + nền theo trạng thái. */
const TONE: Record<
  EmployerVerificationStatus,
  { className: string; icon: ReactNode }
> = {
  UNSUBMITTED: {
    className: "border-border/60 bg-muted/40",
    icon: <FileX2 className="size-5 shrink-0 text-muted-foreground" />,
  },
  PENDING: {
    className: "border-amber-500/40 bg-amber-500/[0.07]",
    icon: (
      <Clock className="size-5 shrink-0 text-amber-600 dark:text-amber-400" />
    ),
  },
  REJECTED: {
    className: "border-destructive/40 bg-destructive/[0.06]",
    icon: <AlertCircle className="size-5 shrink-0 text-destructive" />,
  },
  APPROVED: {
    className: "border-primary/30 bg-primary/5",
    icon: <BadgeCheck className="size-5 shrink-0 text-primary" />,
  },
};

/**
 * Banner trạng thái quy trình duyệt hồ sơ nhà tuyển dụng.
 *
 * <p>Dùng chung cho trang "Thông tin tổ chức" (nhà tuyển dụng) và trang
 * chi tiết hồ sơ (quản trị viên) — cùng một nguồn sự thật về trạng thái
 * (ADR 0007).
 */
export function VerificationBanner({
  isVerified,
  submittedAt,
  rejectedReason,
  status,
  action,
  className,
}: VerificationBannerProps) {
  const currentStatus =
    status ??
    deriveVerificationStatus({ isVerified, submittedAt, rejectedReason });
  const tone = TONE[currentStatus];
  const hint = verificationHint(currentStatus);

  return (
    <div
      className={cn(
        "flex flex-col gap-3 rounded-xl border p-4 sm:flex-row sm:items-start sm:justify-between",
        tone.className,
        className
      )}
    >
      <div className="flex min-w-0 gap-3">
        {tone.icon}
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <p className="text-sm font-semibold text-foreground">
              {VERIFICATION_STATUS_LABELS[currentStatus]}
            </p>
            <Badge
              variant={
                currentStatus === "APPROVED"
                  ? "default"
                  : currentStatus === "REJECTED"
                    ? "destructive"
                    : "secondary"
              }
              className="text-[11px]"
            >
              Hồ sơ nhà tuyển dụng
            </Badge>
          </div>

          {hint && <p className="mt-1 text-sm text-muted-foreground">{hint}</p>}

          {currentStatus === "REJECTED" && rejectedReason && (
            <div className="mt-2 rounded-lg border border-destructive/30 bg-background/60 p-2.5">
              <p className="text-xs font-semibold text-destructive">
                Lý do từ chối
              </p>
              <p className="mt-0.5 text-sm whitespace-pre-line text-foreground">
                {rejectedReason}
              </p>
            </div>
          )}
        </div>
      </div>

      {action && <div className="shrink-0">{action}</div>}
    </div>
  );
}

export default VerificationBanner;
