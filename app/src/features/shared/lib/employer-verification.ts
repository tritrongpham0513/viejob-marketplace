/**
 * Suy ra trạng thái quy trình duyệt hồ sơ nhà tuyển dụng.
 *
 * <p>Backend **không** lưu trạng thái này thành cột enum — nó suy ra từ
 * `(isVerified, submittedAt, rejectedReason)`. Frontend cũng vậy, để hồ sơ
 * hiển thị giống hệt những gì backend tính (ADR 0007).
 *
 * <p>Module này thuần tuý (pure) — không import React — nên test được bằng
 * Vitest mà không cần dựng component. Nằm ở `features/shared/lib/` vì cả
 * màn hình quản trị viên lẫn banner dùng chung đều cần.
 */

import type { EmployerVerificationStatus } from "@/features/shared/types";

/** Nguồn suy ra trạng thái — chỉ cần 3 trường, không phụ thuộc cả hồ sơ. */
export interface VerificationStatusInput {
  isVerified: boolean;
  submittedAt?: string | null;
  rejectedReason?: string | null;
}

/**
 * Suy ra trạng thái quy trình duyệt.
 *
 * <p>Quy tắc (khớp `EmployerVerificationStatus.of()` ở backend):
 *
 * <ul>
 *   <li>đã xác minh → `APPROVED`</li>
 *   <li>bị từ chối (có lý do) → `REJECTED`</li>
 *   <li>đã gửi duyệt → `PENDING`</li>
 *   <li>chưa gửi → `UNSUBMITTED`</li>
 * </ul>
 */
export const deriveVerificationStatus = ({
  isVerified,
  submittedAt,
  rejectedReason,
}: VerificationStatusInput): EmployerVerificationStatus => {
  if (isVerified) return "APPROVED";
  if (rejectedReason && rejectedReason.trim().length > 0) return "REJECTED";
  if (submittedAt) return "PENDING";
  return "UNSUBMITTED";
};

/** Nhãn tiếng Việt của từng trạng thái. */
export const VERIFICATION_STATUS_LABELS: Record<
  EmployerVerificationStatus,
  string
> = {
  UNSUBMITTED: "Chưa gửi duyệt",
  PENDING: "Chờ duyệt",
  REJECTED: "Bị từ chối",
  APPROVED: "Đã xác minh",
};

/** Trạng thái mà nhà tuyển dụng được phép đăng tin tuyển dụng. */
export const canPostJobs = (status: EmployerVerificationStatus): boolean =>
  status === "APPROVED";

/**
 * Thông điệp giải thích cho nhà tuyển dụng khi chưa được đăng tin.
 *
 * <p>Được dùng ở banner trang "Thông tin tổ chức" và ở form đăng tin.
 */
export const verificationHint = (
  status: EmployerVerificationStatus
): string | null => {
  switch (status) {
    case "UNSUBMITTED":
      return "Hoàn thiện hồ sơ tổ chức và lưu lại để gửu quản trị viên duyệt.";
    case "PENDING":
      return "Hồ sơ đang chờ quản trị viên duyệt. Bạn sẽ nhận được thông báo khi có kết quả.";
    case "REJECTED":
      return "Hồ sơ bị từ chối. Sửa lại thông tin theo lý do được thông báo rồi lưu lại để gửi duyệt lại.";
    case "APPROVED":
      return null;
  }
};
