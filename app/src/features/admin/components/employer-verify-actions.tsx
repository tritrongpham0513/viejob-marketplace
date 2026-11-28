import { useState } from "react";
import { CheckCircle2, ShieldX, XCircle } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Textarea } from "@/components/ui/textarea";
import { ConfirmDialog } from "@/components/shared/confirm-dialog";
import { deriveVerificationStatus } from "@/features/shared/lib/employer-verification";
import type { AdminEmployer } from "@/features/shared/types";

interface EmployerVerifyActionsProps {
  employer: AdminEmployer;
  /** Đang gọi API (duyệt / từ chối / thu hồi). */
  isSubmitting?: boolean;
  onApprove: (employer: AdminEmployer) => void;
  onReject: (employer: AdminEmployer, reason: string) => void;
  onRevoke: (employer: AdminEmployer, reason: string) => void;
}

/**
 * Nút quyết định cho hồ sơ nhà tuyển dụng: Duyệt / Từ chối / Thu hồi.
 *
 * <p>Quy tắc hiển thị:
 * <ul>
 *   <li>`PENDING` và `UNSUBMITTED` → Duyệt + Từ chối</li>
 *   <li>`REJECTED` → Chỉ Duyệt (để duyệt lại khi NTD sửa xong)</li>
 *   <li>`APPROVED` → Thu hồi xác minh (biện pháp tạm, tin cũ giữ nguyên)</li>
 * </ul>
 *
 * <p>Từ chối và thu hồi đều **bắt buộc có lý do** — backend trả 400 nếu thiếu,
 * nên nút xác nhận cũng bị khoá khi lý do rỗng.
 */
export function EmployerVerifyActions({
  employer,
  isSubmitting = false,
  onApprove,
  onReject,
  onRevoke,
}: EmployerVerifyActionsProps) {
  const [approveOpen, setApproveOpen] = useState(false);
  const [rejectOpen, setRejectOpen] = useState(false);
  const [revokeOpen, setRevokeOpen] = useState(false);
  const [reason, setReason] = useState("");

  const status = deriveVerificationStatus(employer);
  const canApprove = status !== "APPROVED";
  const canReject = status === "PENDING" || status === "UNSUBMITTED";
  const canRevoke = status === "APPROVED";

  const closeReject = () => {
    setRejectOpen(false);
    setReason("");
  };

  const closeRevoke = () => {
    setRevokeOpen(false);
    setReason("");
  };

  return (
    <div className="flex flex-wrap items-center gap-2">
      {canApprove && (
        <>
          <Button onClick={() => setApproveOpen(true)} disabled={isSubmitting}>
            <CheckCircle2 className="size-4" />
            Duyệt hồ sơ
          </Button>

          {canReject && (
            <Button
              variant="outline"
              className="text-destructive"
              onClick={() => setRejectOpen(true)}
              disabled={isSubmitting}
            >
              <XCircle className="size-4" />
              Từ chối
            </Button>
          )}
        </>
      )}

      {canRevoke && (
        <Button
          variant="outline"
          className="text-destructive"
          onClick={() => setRevokeOpen(true)}
          disabled={isSubmitting}
        >
          <ShieldX className="size-4" />
          Thu hồi xác minh
        </Button>
      )}

      {/* XÁC NHẬN DUYỆT */}
      <ConfirmDialog
        open={approveOpen}
        onOpenChange={setApproveOpen}
        title="Duyệt hồ sơ nhà tuyển dụng"
        description={
          <>
            Hồ sơ <strong>{employer.displayName}</strong> sẽ được xác minh và
            nhà tuyển dụng có thể đăng tin tuyển dụng. Các tin đang chờ duyệt
            của họ sẽ được mở.
          </>
        }
        confirmLabel="Duyệt hồ sơ"
        isPending={isSubmitting}
        onConfirm={() => {
          setApproveOpen(false);
          onApprove(employer);
        }}
      />

      {/* TỪ CHỐI — bắt buộc có lý do */}
      <Dialog
        open={rejectOpen}
        onOpenChange={(open) => {
          if (!open) closeReject();
        }}
      >
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Từ chối hồ sơ nhà tuyển dụng</DialogTitle>
            <DialogDescription>
              Lý do sẽ được gửi tới nhà tuyển dụng và hiển thị trên trang thông
              tin tổ chức của họ.
            </DialogDescription>
          </DialogHeader>

          <Textarea
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            rows={4}
            maxLength={500}
            placeholder="VD: Mã số thuế chưa khớp với thông tin đăng ký, vui lòng kiểm tra lại..."
          />
          <p className="text-xs text-muted-foreground">
            {reason.length}/500 ký tự · Bắt buộc nhập lý do
          </p>

          <DialogFooter>
            <Button
              variant="outline"
              onClick={closeReject}
              disabled={isSubmitting}
            >
              Huỷ
            </Button>
            <Button
              variant="destructive"
              onClick={() => {
                onReject(employer, reason.trim());
                closeReject();
              }}
              disabled={isSubmitting || reason.trim().length === 0}
            >
              {isSubmitting ? "Đang xử lý..." : "Từ chối hồ sơ"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* THU HỒI XÁC MINH — bắt buộc có lý do */}
      <Dialog
        open={revokeOpen}
        onOpenChange={(open) => {
          if (!open) closeRevoke();
        }}
      >
        <DialogContent className="sm:max-w-lg">
          <DialogHeader>
            <DialogTitle>Thu hồi xác minh nhà tuyển dụng</DialogTitle>
            <DialogDescription>
              Nhà tuyển dụng sẽ không đăng được tin mới. Các tin đang chạy vẫn
              hiển thị vì sinh viên đã ứng tuyển.
            </DialogDescription>
          </DialogHeader>

          <Textarea
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            rows={4}
            maxLength={500}
            placeholder="VD: Thông tin doanh nghiệp thay đổi, cần xác minh lại..."
          />
          <p className="text-xs text-muted-foreground">
            {reason.length}/500 ký tự · Bắt buộc nhập lý do
          </p>

          <DialogFooter>
            <Button
              variant="outline"
              onClick={closeRevoke}
              disabled={isSubmitting}
            >
              Huỷ
            </Button>
            <Button
              variant="destructive"
              onClick={() => {
                onRevoke(employer, reason.trim());
                closeRevoke();
              }}
              disabled={isSubmitting || reason.trim().length === 0}
            >
              {isSubmitting ? "Đang xử lý..." : "Thu hồi xác minh"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

export default EmployerVerifyActions;
