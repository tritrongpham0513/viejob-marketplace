package com.uniwork.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hồ sơ nhà tuyển dụng **của chính người đang đăng nhập**.
 *
 * <p>Mở rộng {@link EmployerProfileResponse} bằng thông tin quy trình duyệt
 * ({@code submittedAt}, {@code rejectedReason}, {@code verificationStatus}) để
 * giao diện biết hiển thị banner nào.
 *
 * <p>Phải tách riêng khỏi {@link EmployerProfileResponse} vì DTO đó được dùng
 * lại cho {@link PublicEmployerProfileResponse} — thêm ở đó sẽ làm lộ lý do
 * từ chối ra API công khai.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployerOwnProfileResponse {

    private String id;

    private Long userId;

    /** COMPANY | INDIVIDUAL */
    private String employerType;

    private String displayName;

    private String contactName;

    private String contactPhone;

    private String taxCode;

    private String description;

    private String logoUrl;

    private String website;

    private String provinceId;

    private String address;

    private Boolean isVerified;

    /**
     * Trạng thái quy trình duyệt — UNSUBMITTED | PENDING | REJECTED | APPROVED.
     */
    private String verificationStatus;

    /** Thời điểm gửi duyệt (null = chưa gửi duyệt). */
    private String submittedAt;

    /** Lý do từ chối / thu hồi (null nếu không có). */
    private String rejectedReason;

    private Double avgRating;

    private Integer ratingCount;

    private String createdAt;
}
