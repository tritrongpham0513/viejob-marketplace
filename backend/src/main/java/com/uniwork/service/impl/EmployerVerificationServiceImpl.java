package com.uniwork.service.impl;

import com.uniwork.dto.request.EmployerVerifyRequest;
import com.uniwork.dto.response.AdminEmployerResponse;
import com.uniwork.entity.EmployerProfile;
import com.uniwork.entity.JobPost;
import com.uniwork.entity.User;
import com.uniwork.repository.EmployerProfileRepository;
import com.uniwork.repository.JobPostRepository;
import com.uniwork.repository.ProvinceRepository;
import com.uniwork.repository.UserRepository;
import com.uniwork.service.AuditLogService;
import com.uniwork.service.EmployerVerificationService;
import com.uniwork.service.NotificationService;
import com.uniwork.util.ApiErrors;
import com.uniwork.util.DateTimeUtils;
import com.uniwork.util.EmployerVerificationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Triển khai nghiệp vụ duyệt hồ sơ nhà tuyển dụng.
 *
 * <p>Xem ADR 0007 — quy trình duyệt doanh nghiệp chạy trước quy trình duyệt
 * tin, và hành vi là **một chiều**: chặn tin mới, không động vào tin cũ.
 */
@Service
@RequiredArgsConstructor
public class EmployerVerificationServiceImpl implements EmployerVerificationService {

    /** Loại thông báo dùng cho mọi sự kiện xác minh hồ sơ. */
    private static final String NOTIFICATION_TYPE = "EMPLOYER_VERIFICATION";

    private static final String ADMIN_EMPLOYERS_LINK = "/admin/employers";
    private static final String EMPLOYER_ORGANIZATION_LINK = "/employer/organization";

    private final EmployerProfileRepository employerProfileRepository;
    private final JobPostRepository jobPostRepository;
    private final UserRepository userRepository;
    private final ProvinceRepository provinceRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    // ------------------------------------------------------------------
    // ĐỌC
    // ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<AdminEmployerResponse> list(String status, String keyword) {
        String cleanStatus = status == null || status.isBlank()
                ? "ALL"
                : status.trim().toUpperCase();
        String cleanKeyword = keyword == null ? "" : keyword.trim();

        List<EmployerProfile> profiles = new ArrayList<>(
                employerProfileRepository.findForAdmin(cleanStatus, cleanKeyword));

        // Sắp xếp tại tầng service: hồ sơ gửi duyệt gần nhất lên đầu; hồ sơ
        // chưa gửi duyệt thì theo thời điểm tạo (mới đăng ký lên đầu).
        profiles.sort((a, b) -> {
            LocalDateTime left = a.getSubmittedAt() != null ? a.getSubmittedAt() : a.getCreatedAt();
            LocalDateTime right = b.getSubmittedAt() != null ? b.getSubmittedAt() : b.getCreatedAt();
            if (left == null && right == null) {
                return 0;
            }
            if (left == null) {
                return 1;
            }
            if (right == null) {
                return -1;
            }
            return right.compareTo(left);
        });

        return profiles.stream().map(this::toAdminResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminEmployerResponse detail(Long userId) {
        return toAdminResponse(findProfile(userId));
    }

    // ------------------------------------------------------------------
    // GHI
    // ------------------------------------------------------------------

    @Override
    @Transactional
    public AdminEmployerResponse verify(Long userId, Long adminId, EmployerVerifyRequest request) {
        String action = request != null && request.getAction() != null
                ? request.getAction().trim().toUpperCase()
                : "";

        if ("APPROVE".equals(action)) {
            return approve(userId, adminId);
        }
        if ("REJECT".equals(action)) {
            return reject(userId, adminId, request.getReason());
        }

        throw ApiErrors.badRequest("Hành động không hợp lệ.",
                ApiErrors.errors("action", "Chỉ hỗ trợ APPROVE hoặc REJECT"));
    }

    @Override
    @Transactional
    public AdminEmployerResponse approve(Long userId, Long adminId) {
        EmployerProfile profile = findProfile(userId);
        Map<String, Object> oldData = snapshot(profile);

        profile.setIsVerified(true);
        profile.setVerifiedAt(LocalDateTime.now());
        profile.setVerifiedBy(adminId);
        profile.setRejectedReason(null);

        profile = employerProfileRepository.save(profile);

        // Tin đang chờ duyệt của nhà tuyển dụng được duyệt -> mở luôn,
        // quản trị viên không phải duyệt lại từng tin.
        openPendingJobs(profile.getUserId());

        auditLogService.record(adminId, "EMPLOYER_VERIFY", "EMPLOYER",
                profile.getUserId(), oldData, snapshot(profile));

        notifyEmployer(profile, "Hồ sơ của bạn đã được duyệt",
                "Doanh nghiệp của bạn đã được xác minh. Bạn có thể đăng tin tuyển dụng.");

        return toAdminResponse(profile);
    }

    @Override
    @Transactional
    public AdminEmployerResponse reject(Long userId, Long adminId, String reason) {
        String cleanReason = requireReason(reason, "Lý do từ chối là bắt buộc.");

        EmployerProfile profile = findProfile(userId);
        Map<String, Object> oldData = snapshot(profile);

        profile.setIsVerified(false);
        profile.setRejectedReason(cleanReason);
        profile.setVerifiedAt(null);
        profile.setVerifiedBy(null);

        profile = employerProfileRepository.save(profile);

        auditLogService.record(adminId, "EMPLOYER_REJECT", "EMPLOYER",
                profile.getUserId(), oldData, snapshot(profile));

        notifyEmployer(profile, "Hồ sơ của bạn bị từ chối",
                "Hồ sơ của bạn bị từ chối. Lý do: " + cleanReason);

        return toAdminResponse(profile);
    }

    @Override
    @Transactional
    public AdminEmployerResponse revoke(Long userId, Long adminId, String reason) {
        String cleanReason = requireReason(reason, "Lý do thu hồi là bắt buộc.");

        EmployerProfile profile = findProfile(userId);
        Map<String, Object> oldData = snapshot(profile);

        // Tin đã đăng giữ nguyên — thu hồi là biện pháp tạm, không nên làm
        // tin biến mất khỏi sinh viên đã ứng tuyển.
        profile.setIsVerified(false);
        profile.setRejectedReason(cleanReason);
        profile.setVerifiedAt(null);
        profile.setVerifiedBy(null);

        profile = employerProfileRepository.save(profile);

        auditLogService.record(adminId, "EMPLOYER_REVOKE", "EMPLOYER",
                profile.getUserId(), oldData, snapshot(profile));

        notifyEmployer(profile, "Xác minh doanh nghiệp của bạn đã bị thu hồi",
                "Xác minh doanh nghiệp của bạn đã bị thu hồi. Lý do: " + cleanReason
                        + " Bạn không thể đăng tin mới cho tới khi hồ sơ được duyệt lại.");

        return toAdminResponse(profile);
    }

    // ------------------------------------------------------------------
    // HELPERS
    // ------------------------------------------------------------------

    private EmployerProfile findProfile(Long userId) {
        return employerProfileRepository.findById(userId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy hồ sơ nhà tuyển dụng."));
    }

    /** Lý do bắt buộc — thiếu hoặc rỗng thì 400. */
    private static String requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) {
            throw ApiErrors.badRequest(message, ApiErrors.errors("reason", message));
        }
        return reason.trim();
    }

    /**
     * Mở các tin đang chờ duyệt của nhà tuyển dụng.
     *
     * <p>`publishedAt` được set nếu còn null — tương ứng cách
     * {@code JobServiceImpl.review()} mở tin.
     */
    private void openPendingJobs(Long employerUserId) {
        List<JobPost> pendingJobs = jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(employerUserId, "PENDING_REVIEW");

        if (pendingJobs.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        for (JobPost job : pendingJobs) {
            job.setStatus("OPEN");
            job.setReviewedAt(now);
            job.setRejectReason(null);
            job.setClosedAt(null);
            if (job.getPublishedAt() == null) {
                job.setPublishedAt(now);
            }
        }
        jobPostRepository.saveAll(pendingJobs);
    }

    /** Báo cho nhà tuyển dụng biết kết quả xử lý hồ sơ. */
    private void notifyEmployer(EmployerProfile profile, String title, String body) {
        notificationService.push(
                profile.getUserId(),
                NOTIFICATION_TYPE,
                title,
                body,
                EMPLOYER_ORGANIZATION_LINK);
    }

    /**
     * Báo cho các quản trị viên biết có hồ sơ mới chờ duyệt.
     *
     * <p>Được gọi từ {@code ProfileServiceImpl} khi nhà tuyển dụng lưu hồ sơ.
     */
    @Override
    public void notifyAdminsAboutPendingProfile(EmployerProfile profile) {
        List<Long> adminIds = userRepository.findByRoleCode("ADMIN").stream()
                .map(User::getId)
                .toList();

        if (adminIds.isEmpty()) {
            return;
        }

        String employerName = profile.getDisplayName() != null
                ? profile.getDisplayName()
                : "Một nhà tuyển dụng";

        notificationService.pushToAll(
                adminIds,
                NOTIFICATION_TYPE,
                "Có hồ sơ nhà tuyển dụng mới chờ duyệt",
                employerName + " vừa gửi hồ sơ để duyệt.",
                ADMIN_EMPLOYERS_LINK);
    }

    /** Trạng thái quy trình trước/sau thao tác — ghi vào audit log. */
    private static Map<String, Object> snapshot(EmployerProfile profile) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("isVerified", Boolean.TRUE.equals(profile.getIsVerified()));
        data.put("rejectedReason", profile.getRejectedReason());
        return data;
    }

    private AdminEmployerResponse toAdminResponse(EmployerProfile profile) {
        return AdminEmployerResponse.builder()
                .id(profile.getSlug())
                .userId(profile.getUserId())
                .employerType(profile.getEmployerType())
                .displayName(Objects.requireNonNullElse(profile.getDisplayName(), ""))
                .contactName(Objects.requireNonNullElse(profile.getContactName(), ""))
                .contactPhone(Objects.requireNonNullElse(profile.getContactPhone(), ""))
                .taxCode(profile.getTaxCode())
                .description(Objects.requireNonNullElse(profile.getDescription(), ""))
                .logoUrl(profile.getLogoUrl())
                .logoVariant(profile.getLogoVariant())
                .website(profile.getWebsite())
                .provinceId(resolveProvinceCode(profile.getProvinceId()))
                .address(Objects.requireNonNullElse(profile.getAddress(), ""))
                .isVerified(Boolean.TRUE.equals(profile.getIsVerified()))
                .verificationStatus(EmployerVerificationStatus.of(profile).name())
                .submittedAt(DateTimeUtils.toIso(profile.getSubmittedAt()))
                .rejectedReason(profile.getRejectedReason())
                .verifiedAt(DateTimeUtils.toIso(profile.getVerifiedAt()))
                .verifiedByName(resolveVerifierName(profile.getVerifiedBy()))
                .avgRating(profile.getAvgRating() != null ? profile.getAvgRating().doubleValue() : 0.0)
                .ratingCount(profile.getRatingCount() != null ? profile.getRatingCount() : 0)
                .createdAt(DateTimeUtils.toIso(profile.getCreatedAt()))
                .build();
    }

    /**
     * Tên quản trị viên đã duyệt.
     *
     * <p>Tài khoản quản trị viên không có hồ sơ tên hiển thị riêng nên dùng
     * email làm nhãn nhận diện — cũng đủ để truy vết.
     */
    private String resolveVerifierName(Long verifiedBy) {
        if (verifiedBy == null) {
            return null;
        }
        return userRepository.findById(verifiedBy).map(User::getEmail).orElse(null);
    }

    /** Chuyển mã số tỉnh trong DB sang public id ("hcm"). */
    private String resolveProvinceCode(Short provinceId) {
        if (provinceId == null) {
            return null;
        }
        return provinceRepository.findById(provinceId).map(p -> p.getCode()).orElse(null);
    }
}
