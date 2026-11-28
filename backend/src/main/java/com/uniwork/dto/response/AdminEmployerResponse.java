package com.uniwork.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Hồ sơ nhà tuyển dụng dành cho quản trị viên — mirror `AdminEmployer`.
 *
 * <p>Khác {@link EmployerProfileResponse} ở chỗ có thêm thông tin quy trình
 * duyệt: trạng thái, thời điểm gửi duyệt, lý do từ chối và tên quản trị
 * viên đã duyệt.
 *
 * <p>Chỉ endpoint {@code GET /api/v1/admin/employers} trả DTO này — trạng
 * thái quy trình là thông tin nội bộ, không lộ ra API công khai.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminEmployerResponse {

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

    /** Token màu avatar — frontend dùng làm class nền. */
    private String logoVariant;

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

    /** Thời điểm được duyệt (null nếu chưa được duyệt). */
    private String verifiedAt;

    /** Tên quản trị viên đã duyệt (null nếu chưa được duyệt). */
    private String verifiedByName;

    private Double avgRating;

    private Integer ratingCount;

    private String createdAt;
}
