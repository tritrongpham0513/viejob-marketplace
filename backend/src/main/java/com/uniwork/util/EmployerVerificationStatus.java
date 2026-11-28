package com.uniwork.util;

import com.uniwork.entity.EmployerProfile;

/**
 * Trạng thái quy trình duyệt hồ sơ nhà tuyển dụng.
 *
 * <p>Trạng thái **không** lưu thành cột riêng mà được suy ra từ cặp
 * {@code (submitted_at, is_verified, rejected_reason)} — xem ADR 0007.
 * Lý do: trạng thái đã lộ ra từ dữ liệu, thêm cột thứ 4 là lặp lại cùng một
 * sự thật ở hai nơi → thêm một đường hỏng.
 */
public enum EmployerVerificationStatus {

    /** Chưa gửi duyệt — hồ sơ mới tạo, chưa lưu lần nào. */
    UNSUBMITTED,

    /** Đã gửi duyệt, đang chờ quản trị viên xét. */
    PENDING,

    /** Bị từ chối hoặc bị thu hồi xác minh — nhà tuyển dụng cần sửa lại. */
    REJECTED,

    /** Đã được quản trị viên xác minh. */
    APPROVED;

    /**
     * Suy ra trạng thái từ hồ sơ.
     *
     * <p>Thứ tự kiểm tra quan trọng: {@code is_verified = TRUE} thắng trước,
     * vì một hồ sơ đã xác minh không có thể đồng thời "chờ duyệt".
     */
    public static EmployerVerificationStatus of(EmployerProfile profile) {
        if (profile == null) {
            return UNSUBMITTED;
        }
        if (Boolean.TRUE.equals(profile.getIsVerified())) {
            return APPROVED;
        }
        if (profile.getRejectedReason() != null && !profile.getRejectedReason().isBlank()) {
            return REJECTED;
        }
        if (profile.getSubmittedAt() != null) {
            return PENDING;
        }
        return UNSUBMITTED;
    }
}
