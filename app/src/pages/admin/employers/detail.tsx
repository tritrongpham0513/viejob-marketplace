import { Link, useParams } from "react-router";
import { ArrowLeft, Globe, Phone, User } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { DashboardLayout } from "@/components/layout/dashboard-layout";
import { ErrorState } from "@/components/shared/empty-state";
import { EmployerAvatar } from "@/components/shared/employer-avatar";
import {
  useAdminEmployerDetail,
  useRevokeEmployer,
  useVerifyEmployer,
} from "@/features/admin/hooks";
import { EmployerVerifyActions } from "@/features/admin/components/employer-verify-actions";
import {
  VERIFICATION_STATUS_LABELS,
  deriveVerificationStatus,
} from "@/features/shared/lib/employer-verification";
import { PATHS } from "@/config/paths";
import { formatDateVi } from "@/lib/date";
import { showApiError, toast } from "@/lib/toast";
import { cn } from "cn";
import type { AdminEmployer } from "@/features/shared/types";

const STATUS_VARIANT = {
  UNSUBMITTED: "ghost",
  PENDING: "secondary",
  REJECTED: "destructive",
  APPROVED: "default",
} as const;

/** Hàng thông tin dạng nhãn / giá trị. */
function InfoRow({
  icon,
  label,
  value,
}: {
  icon?: React.ReactNode;
  label: string;
  value: React.ReactNode;
}) {
  return (
    <div className="flex items-start justify-between gap-4 border-b border-border/50 py-2.5 last:border-b-0">
      <span className="flex shrink-0 items-center gap-1.5 text-xs font-medium text-muted-foreground">
        {icon}
        {label}
      </span>
      <span className="text-right text-sm text-foreground">{value}</span>
    </div>
  );
}

export default function AdminEmployerDetailPage() {
  const { id } = useParams();
  const employerId = Number(id);

  const {
    data: employer,
    isPending,
    isError,
    refetch,
  } = useAdminEmployerDetail(Number.isNaN(employerId) ? undefined : employerId);
  const verifyEmployer = useVerifyEmployer();
  const revokeEmployer = useRevokeEmployer();

  const isSubmitting = verifyEmployer.isPending || revokeEmployer.isPending;

  const handleApprove = async (target: AdminEmployer) => {
    try {
      await verifyEmployer.mutateAsync({
        id: target.userId,
        action: "APPROVE",
      });
      toast.success("Đã duyệt hồ sơ nhà tuyển dụng.", {
        description: `${target.displayName} có thể đăng tin tuyển dụng.`,
      });
    } catch (error) {
      showApiError(error);
    }
  };

  const handleReject = async (target: AdminEmployer, reason: string) => {
    try {
      await verifyEmployer.mutateAsync({
        id: target.userId,
        action: "REJECT",
        reason,
      });
      toast.success("Đã từ chối hồ sơ nhà tuyển dụng.");
    } catch (error) {
      showApiError(error);
    }
  };

  const handleRevoke = async (target: AdminEmployer, reason: string) => {
    try {
      await revokeEmployer.mutateAsync({ id: target.userId, reason });
      toast.success("Đã thu hồi xác minh.");
    } catch (error) {
      showApiError(error);
    }
  };

  return (
    <DashboardLayout
      title="Chi tiết hồ sơ nhà tuyển dụng"
      description="Chỉ hiển thị thông tin hồ sơ — quản trị viên không xem tin tuyển dụng hay đơn ứng tuyển tại đây."
    >
      <div className="mb-4">
        <Link
          to={PATHS.ADMIN.EMPLOYERS}
          className="inline-flex items-center gap-1.5 text-sm text-muted-foreground transition-colors hover:text-foreground"
        >
          <ArrowLeft className="size-4" />
          Quay lại danh sách nhà tuyển dụng
        </Link>
      </div>

      {isPending && (
        <div className="space-y-3">
          <div className="h-32 animate-pulse rounded-xl bg-muted/60" />
          <div className="h-64 animate-pulse rounded-xl bg-muted/60" />
        </div>
      )}

      {isError && (
        <ErrorState
          title="Không tải được hồ sơ nhà tuyển dụng"
          onRetry={() => void refetch()}
        />
      )}

      {!isPending && !isError && employer && (
        <div className="grid gap-4 lg:grid-cols-[1.4fr_1fr]">
          <div className="space-y-4">
            {/* TÊN + TRẠNG THÁI */}
            <Card className="border-border/60">
              <CardContent className="flex flex-wrap items-start justify-between gap-4 p-5">
                <div className="flex items-center gap-3">
                  <EmployerAvatar
                    name={employer.displayName}
                    variant={employer.logoVariant}
                    logoUrl={employer.logoUrl}
                    verified={employer.isVerified}
                    size="lg"
                  />
                  <div>
                    <h2 className="font-heading text-lg font-bold text-foreground">
                      {employer.displayName}
                    </h2>
                    <p className="text-sm text-muted-foreground">
                      {employer.employerType === "COMPANY"
                        ? "Doanh nghiệp"
                        : "Cá nhân"}
                      {employer.avgRating > 0 &&
                        ` · Điểm đánh giá ${employer.avgRating.toFixed(1)} (${employer.ratingCount})`}
                    </p>
                  </div>
                </div>

                <EmployerVerifyActions
                  employer={employer}
                  isSubmitting={isSubmitting}
                  onApprove={(target) => void handleApprove(target)}
                  onReject={(target, reason) =>
                    void handleReject(target, reason)
                  }
                  onRevoke={(target, reason) =>
                    void handleRevoke(target, reason)
                  }
                />
              </CardContent>
            </Card>

            {/* THÔNG TIN HỒ SƠ */}
            <Card className="border-border/60">
              <CardHeader>
                <CardTitle className="text-base">Thông tin hồ sơ</CardTitle>
              </CardHeader>
              <CardContent>
                <InfoRow label="Tên hiển thị" value={employer.displayName} />
                <InfoRow
                  label="Loại hình"
                  value={
                    employer.employerType === "COMPANY"
                      ? "Doanh nghiệp"
                      : "Cá nhân"
                  }
                />
                <InfoRow label="Mã số thuế" value={employer.taxCode || "—"} />
                <InfoRow label="Địa chỉ" value={employer.address || "—"} />
                <InfoRow
                  label="Website"
                  value={
                    employer.website ? (
                      <a
                        href={employer.website}
                        target="_blank"
                        rel="noreferrer noopener"
                        className="inline-flex items-center gap-1.5 text-primary underline-offset-4 hover:underline"
                      >
                        <Globe className="size-3.5" />
                        {employer.website}
                      </a>
                    ) : (
                      "—"
                    )
                  }
                />
                <InfoRow
                  icon={<User className="size-3.5" />}
                  label="Người liên hệ"
                  value={employer.contactName || "—"}
                />
                <InfoRow
                  icon={<Phone className="size-3.5" />}
                  label="Điện thoại"
                  value={employer.contactPhone || "—"}
                />
              </CardContent>
            </Card>

            {/* MÔ TẢ */}
            {employer.description && (
              <Card className="border-border/60">
                <CardHeader>
                  <CardTitle className="text-base">Mô tả tổ chức</CardTitle>
                </CardHeader>
                <CardContent>
                  <p className="text-sm leading-relaxed whitespace-pre-line text-muted-foreground">
                    {employer.description}
                  </p>
                </CardContent>
              </Card>
            )}
          </div>

          {/* QUY TRÌNH DUYỆT */}
          <Card className="h-fit border-border/60">
            <CardHeader>
              <CardTitle className="text-base">Quy trình duyệt</CardTitle>
            </CardHeader>
            <CardContent className="space-y-3">
              <div className="flex items-center justify-between gap-3">
                <span className="text-xs font-medium text-muted-foreground">
                  Trạng thái
                </span>
                <Badge
                  variant={STATUS_VARIANT[deriveVerificationStatus(employer)]}
                  className={cn("font-medium")}
                >
                  {
                    VERIFICATION_STATUS_LABELS[
                      deriveVerificationStatus(employer)
                    ]
                  }
                </Badge>
              </div>

              <InfoRow
                label="Gửi duyệt lúc"
                value={
                  employer.submittedAt
                    ? formatDateVi(employer.submittedAt)
                    : "Chưa gửi duyệt"
                }
              />
              <InfoRow
                label="Được duyệt lúc"
                value={
                  employer.verifiedAt ? formatDateVi(employer.verifiedAt) : "—"
                }
              />
              <InfoRow
                label="Quản trị viên duyệt"
                value={employer.verifiedByName || "—"}
              />

              {employer.rejectedReason && (
                <div className="rounded-lg border border-destructive/30 bg-destructive/[0.05] p-3">
                  <p className="text-xs font-semibold text-destructive">
                    Lý do từ chối / thu hồi
                  </p>
                  <p className="mt-1 text-sm whitespace-pre-line text-foreground">
                    {employer.rejectedReason}
                  </p>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      )}
    </DashboardLayout>
  );
}
