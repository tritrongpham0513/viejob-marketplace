package com.uniwork.service;

import com.uniwork.dto.request.EmployerRevokeRequest;
import com.uniwork.dto.request.EmployerVerifyRequest;
import com.uniwork.dto.response.AdminEmployerResponse;
import com.uniwork.entity.EmployerProfile;

import java.util.List;

/**
 * Nghiệp vụ duyệt hồ sơ nhà tuyển dụng.
 *
 * <p>Quy trình duyệt doanh nghiệp chạy **trước** quy trình duyệt tin: nhà
 * tuyển dụng phải được duyệt trước khi được đăng tin. Xem ADR 0007.
 */
public interface EmployerVerificationService {

    /**
     * Danh sách hồ sơ nhà tuyển dụng cho màn hình duyệt.
     *
     * @param status  {@code PENDING | APPROVED | REJECTED | UNSUBMITTED | ALL};
     *               null hoặc {@code ALL} = không lọc
     * @param keyword từ khoá tìm theo tên hiển thị
     */
    List<AdminEmployerResponse> list(String status, String keyword);

    /** Chi tiết 1 hồ sơ (theo {@code users.id}). */
    AdminEmployerResponse detail(Long userId);

    /** Duyệt hồ sơ — mở các tin {@code PENDING_REVIEW} của nhà tuyển dụng. */
    AdminEmployerResponse approve(Long userId, Long adminId);

    /** Từ chối hồ sơ — bắt buộc có lý do. */
    AdminEmployerResponse reject(Long userId, Long adminId, String reason);

    /** Thu hồi xác minh — bắt buộc có lý do. */
    AdminEmployerResponse revoke(Long userId, Long adminId, String reason);

    /**
     * Duyệt / từ chối theo hành động trong request.
     *
     * <p>Ở đây để tách riêng khỏi {@link #approve} / {@link #reject} vì
     * controller nhận {@link EmployerVerifyRequest} chung cho cả hai.
     */
    AdminEmployerResponse verify(Long userId, Long adminId, EmployerVerifyRequest request);

    /**
     * Báo cho các quản trị viên biết có hồ sơ nhà tuyển dụng mới chờ duyệt.
     *
     * <p>Gọi khi nhà tuyển dụng lưu hồ sơ lần đầu hoặc gửi lại sau khi bị
     * từ chối (ADR 0007).
     */
    void notifyAdminsAboutPendingProfile(EmployerProfile profile);
}
