import { useMemo, useState } from "react";
import { Link } from "react-router";
import { Eye, Search } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { DashboardLayout } from "@/components/layout/dashboard-layout";
import { EmptyState, ErrorState } from "@/components/shared/empty-state";
import { EmployerAvatar } from "@/components/shared/employer-avatar";
import {
  useAdminEmployers,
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
import type {
  AdminEmployer,
  EmployerVerificationStatus,
} from "@/features/shared/types";

type StatusFilter = EmployerVerificationStatus | "ALL";

const STATUS_TABS: Array<{ value: StatusFilter; label: string }> = [
  { value: "PENDING", label: "Chờ duyệt" },
  { value: "APPROVED", label: "Đã xác minh" },
  { value: "REJECTED", label: "Bị từ chối" },
  { value: "UNSUBMITTED", label: "Chưa gửi duyệt" },
  { value: "ALL", label: "Tất cả" },
];

/** Màu badge theo trạng thái quy trình duyệt. */
const STATUS_VARIANT: Record<
  EmployerVerificationStatus,
  "default" | "secondary" | "outline" | "destructive" | "ghost"
> = {
  UNSUBMITTED: "ghost",
  PENDING: "secondary",
  REJECTED: "destructive",
  APPROVED: "default",
};

export default function AdminEmployersPage() {
  const [status, setStatus] = useState<StatusFilter>("PENDING");
  const [keyword, setKeyword] = useState("");

  const {
    data: employers = [],
    isPending,
    isError,
    refetch,
  } = useAdminEmployers(status, keyword.trim() || undefined);
  const verifyEmployer = useVerifyEmployer();
  const revokeEmployer = useRevokeEmployer();

  const isSubmitting = verifyEmployer.isPending || revokeEmployer.isPending;

  const visible = useMemo(
    () =>
      employers.filter((employer) =>
        employer.displayName
          .toLowerCase()
          .includes(keyword.trim().toLowerCase())
      ),
    [employers, keyword]
  );

  const handleApprove = async (employer: AdminEmployer) => {
    try {
      await verifyEmployer.mutateAsync({
        id: employer.userId,
        action: "APPROVE",
      });
      toast.success("Đã duyệt hồ sơ nhà tuyển dụng.", {
        description: `${employer.displayName} có thể đăng tin tuyển dụng.`,
      });
    } catch (error) {
      showApiError(error);
    }
  };

  const handleReject = async (employer: AdminEmployer, reason: string) => {
    try {
      await verifyEmployer.mutateAsync({
        id: employer.userId,
        action: "REJECT",
        reason,
      });
      toast.success("Đã từ chối hồ sơ nhà tuyển dụng.", {
        description: "Nhà tuyển dụng sẽ nhận được thông báo kèm lý do.",
      });
    } catch (error) {
      showApiError(error);
    }
  };

  const handleRevoke = async (employer: AdminEmployer, reason: string) => {
    try {
      await revokeEmployer.mutateAsync({ id: employer.userId, reason });
      toast.success("Đã thu hồi xác minh.", {
        description: `${employer.displayName} không thể đăng tin mới.`,
      });
    } catch (error) {
      showApiError(error);
    }
  };

  return (
    <DashboardLayout
      title="Duyệt hồ sơ nhà tuyển dụng"
      description="Nhà tuyển dụng phải được duyệt trước khi đăng tin tuyển dụng."
    >
      <Tabs
        value={status}
        onValueChange={(value) => setStatus(value as StatusFilter)}
        className="gap-4"
      >
        <div className="overflow-x-auto pb-1">
          <TabsList className="h-auto flex-wrap justify-start gap-1 rounded-2xl p-1">
            {STATUS_TABS.map((tab) => (
              <TabsTrigger key={tab.value} value={tab.value} className="py-1.5">
                {tab.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </div>

        <Card className="border-border/60">
          <CardContent className="p-4">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                placeholder="Tìm theo tên nhà tuyển dụng"
                className="pl-9"
              />
            </div>
          </CardContent>
        </Card>
      </Tabs>

      <div className="mt-4">
        {isPending && (
          <div className="space-y-3">
            {Array.from({ length: 4 }).map((_, index) => (
              <div
                key={index}
                className="h-20 animate-pulse rounded-xl bg-muted/60"
              />
            ))}
          </div>
        )}

        {isError && (
          <ErrorState
            title="Không tải được danh sách nhà tuyển dụng"
            onRetry={() => void refetch()}
          />
        )}

        {!isPending && !isError && visible.length === 0 && (
          <EmptyState
            icon="search"
            title={
              status === "PENDING" && !keyword.trim()
                ? "Không có hồ sơ nào chờ duyệt"
                : "Không tìm thấy hồ sơ nhà tuyển dụng"
            }
            description={
              status === "PENDING" && !keyword.trim()
                ? "Tất cả hồ sơ nhà tuyển dụng đã được xử lý."
                : "Thử đổi bộ lọc trạng thái hoặc tìm kiếm với từ khoá khác."
            }
          />
        )}

        {!isPending && !isError && visible.length > 0 && (
          <Card className="border-border/60">
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead className="min-w-[240px]">
                      Nhà tuyển dụng
                    </TableHead>
                    <TableHead className="min-w-[150px]">Loại</TableHead>
                    <TableHead className="min-w-[160px]">Mã số thuế</TableHead>
                    <TableHead className="min-w-[200px]">Địa chỉ</TableHead>
                    <TableHead className="min-w-[140px]">Gửi duyệt</TableHead>
                    <TableHead className="min-w-[130px]">Trạng thái</TableHead>
                    <TableHead className="text-right">Thao tác</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {visible.map((employer) => {
                    const employerStatus = deriveVerificationStatus(employer);

                    return (
                      <TableRow key={employer.userId}>
                        <TableCell className="align-top whitespace-normal">
                          <div className="flex items-center gap-2.5">
                            <EmployerAvatar
                              name={employer.displayName}
                              variant={employer.logoVariant}
                              logoUrl={employer.logoUrl}
                              verified={employer.isVerified}
                              size="sm"
                            />
                            <div className="min-w-0">
                              <Link
                                to={PATHS.ADMIN.EMPLOYER_DETAIL(
                                  employer.userId
                                )}
                                className="font-heading text-sm font-semibold text-foreground transition-colors hover:text-primary hover:underline"
                              >
                                {employer.displayName}
                              </Link>
                              <p className="text-xs text-muted-foreground">
                                {employer.contactName || "—"}
                                {employer.contactPhone
                                  ? ` · ${employer.contactPhone}`
                                  : ""}
                              </p>
                            </div>
                          </div>
                        </TableCell>

                        <TableCell className="align-top">
                          <Badge variant="outline" className="text-[11px]">
                            {employer.employerType === "COMPANY"
                              ? "Doanh nghiệp"
                              : "Cá nhân"}
                          </Badge>
                        </TableCell>

                        <TableCell className="align-top text-sm text-muted-foreground">
                          {employer.taxCode || "—"}
                        </TableCell>

                        <TableCell className="align-top text-sm whitespace-normal text-muted-foreground">
                          {employer.address || "—"}
                        </TableCell>

                        <TableCell className="align-top text-sm text-muted-foreground">
                          {employer.submittedAt
                            ? formatDateVi(employer.submittedAt)
                            : "—"}
                        </TableCell>

                        <TableCell className="align-top">
                          <Badge
                            variant={STATUS_VARIANT[employerStatus]}
                            className={cn("font-medium")}
                          >
                            {VERIFICATION_STATUS_LABELS[employerStatus]}
                          </Badge>
                          {employerStatus === "REJECTED" &&
                            employer.rejectedReason && (
                              <p className="mt-1 line-clamp-2 text-[11px] text-destructive">
                                {employer.rejectedReason}
                              </p>
                            )}
                        </TableCell>

                        <TableCell className="align-top">
                          <div className="flex flex-wrap items-center justify-end gap-1.5">
                            <Button
                              variant="outline"
                              size="sm"
                              nativeButton={false}
                              render={
                                <Link
                                  to={PATHS.ADMIN.EMPLOYER_DETAIL(
                                    employer.userId
                                  )}
                                />
                              }
                            >
                              <Eye className="size-3.5" />
                              Chi tiết
                            </Button>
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
                          </div>
                        </TableCell>
                      </TableRow>
                    );
                  })}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        )}
      </div>
    </DashboardLayout>
  );
}
