package com.uniwork.service.impl;

import com.uniwork.constant.JobStatuses;
import com.uniwork.dto.request.UpdateEmployerProfileRequest;
import com.uniwork.dto.request.UpdateStudentProfileRequest;
import com.uniwork.dto.response.EmployerOwnProfileResponse;
import com.uniwork.dto.response.EmployerProfileResponse;
import com.uniwork.dto.response.PublicEmployerProfileResponse;
import com.uniwork.dto.response.ReviewResponse;
import com.uniwork.dto.response.StudentExperienceResponse;
import com.uniwork.dto.response.StudentJobPreferenceResponse;
import com.uniwork.dto.response.StudentProfileResponse;
import com.uniwork.dto.response.WorkHistoryResponse;
import com.uniwork.entity.EmployerProfile;
import com.uniwork.entity.Province;
import com.uniwork.entity.Review;
import com.uniwork.entity.StudentExperience;
import com.uniwork.entity.StudentJobPreference;
import com.uniwork.entity.StudentProfile;
import com.uniwork.entity.User;
import com.uniwork.repository.EmployerProfileRepository;
import com.uniwork.repository.ProvinceRepository;
import com.uniwork.repository.ReviewRepository;
import com.uniwork.repository.StudentExperienceRepository;
import com.uniwork.repository.StudentJobPreferenceRepository;
import com.uniwork.repository.StudentProfileRepository;
import com.uniwork.repository.UserRepository;
import com.uniwork.repository.WorkAssignmentRepository;
import com.uniwork.service.EmployerVerificationService;
import com.uniwork.service.FileStorageService;
import com.uniwork.service.JobService;
import com.uniwork.service.ProfileService;
import com.uniwork.service.ReviewService;
import com.uniwork.service.WorkHistoryService;
import com.uniwork.util.ApiErrors;
import com.uniwork.util.DateTimeUtils;
import com.uniwork.util.EmployerVerificationStatus;
import com.uniwork.util.FileUrlValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Triển khai nghiệp vụ hồ sơ.
 */
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final StudentProfileRepository studentProfileRepository;
    private final EmployerProfileRepository employerProfileRepository;
    private final StudentExperienceRepository experienceRepository;
    private final StudentJobPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;
    private final ProvinceRepository provinceRepository;
    private final ReviewRepository reviewRepository;
    private final WorkAssignmentRepository workAssignmentRepository;
    private final JobService jobService;
    private final ReviewService reviewService;
    private final WorkHistoryService workHistoryService;
    private final FileStorageService fileStorageService;
    private final EmployerVerificationService employerVerificationService;

    // ------------------------------------------------------------------
    // SINH VIÊN
    // ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public StudentProfileResponse getStudentProfile(Long userId) {
        StudentProfile profile = studentProfileRepository.findById(userId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy hồ sơ sinh viên."));
        return toStudentResponse(profile);
    }

    @Override
    @Transactional
    public StudentProfileResponse updateStudentProfile(Long userId, UpdateStudentProfileRequest request) {
        StudentProfile profile = studentProfileRepository.findById(userId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy hồ sơ sinh viên."));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            profile.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) {
            profile.setPhone(request.getPhone());
        }
        if (request.getDateOfBirth() != null) {
            profile.setDateOfBirth(DateTimeUtils.parseDate(request.getDateOfBirth()));
        }
        if (request.getGender() != null) {
            profile.setGender(request.getGender());
        }
        if (request.getStudentCode() != null) {
            profile.setStudentCode(request.getStudentCode());
        }
        if (request.getUniversity() != null) {
            profile.setUniversity(request.getUniversity());
        }
        if (request.getMajor() != null) {
            profile.setMajor(request.getMajor());
        }
        if (request.getYearOfStudy() != null) {
            profile.setYearOfStudy(request.getYearOfStudy().shortValue());
        }
        if (request.getProvinceId() != null) {
            profile.setProvinceId(resolveProvinceId(request.getProvinceId()));
        }
        if (request.getAddress() != null) {
            profile.setAddress(request.getAddress());
        }
        if (request.getBio() != null) {
            profile.setBio(request.getBio());
        }
        if (request.getAvatarUrl() != null) {
            profile.setAvatarUrl(FileUrlValidator.normalize(request.getAvatarUrl()));
        }
        if (request.getCvUrl() != null) {
            profile.setCvUrl(FileUrlValidator.normalize(request.getCvUrl()));
        }
        if (request.getSkills() != null) {
            profile.setSkills(request.getSkills());
        }

        profile = studentProfileRepository.save(profile);

        // Kinh nghiệm làm việc — thay thế toàn bộ danh sách
        if (request.getExperiences() != null) {
            experienceRepository.deleteByStudentUserId(userId);
            List<StudentExperience> rows = new ArrayList<>();
            short order = 0;
            for (UpdateStudentProfileRequest.ExperienceItem item : request.getExperiences()) {
                if (item == null || item.getCompany() == null || item.getCompany().isBlank()) {
                    continue;
                }
                rows.add(StudentExperience.builder()
                        .student(profile)
                        .company(item.getCompany())
                        .position(item.getPosition() != null ? item.getPosition() : "")
                        .startDate(DateTimeUtils.parseDate(item.getStartDate()))
                        .endDate(DateTimeUtils.parseDate(item.getEndDate()))
                        .description(item.getDescription())
                        .sortOrder(order++)
                        .build());
            }
            experienceRepository.saveAll(rows);
        }

        // Mục tiêu việc làm
        if (request.getJobPreferences() != null) {
            UpdateStudentProfileRequest.JobPreferenceItem pref = request.getJobPreferences();
            StudentJobPreference entity = preferenceRepository.findByStudentId(userId)
                    .orElseGet(() -> StudentJobPreference.builder().studentId(userId).build());

            if (pref.getCategoryIds() != null) {
                entity.setCategoryIds(pref.getCategoryIds());
            }
            if (pref.getEmploymentTypes() != null) {
                entity.setEmploymentTypes(pref.getEmploymentTypes());
            }
            if (pref.getProvinceIds() != null) {
                entity.setProvinceIds(pref.getProvinceIds());
            }
            if (pref.getSalaryMin() != null) {
                entity.setSalaryMin(BigDecimal.valueOf(pref.getSalaryMin()));
            }
            if (pref.getSalaryMax() != null) {
                entity.setSalaryMax(BigDecimal.valueOf(pref.getSalaryMax()));
            }
            preferenceRepository.save(entity);
        }

        // Tên hiển thị đã được lưu trực tiếp vào hồ sơ (student_profiles.full_name)
        return toStudentResponse(profile);
    }

    // ------------------------------------------------------------------
    // NHÀ TUYỂN DỤNG
    // ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public EmployerOwnProfileResponse getEmployerProfile(Long userId) {
        EmployerProfile profile = employerProfileRepository.findById(userId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy hồ sơ nhà tuyển dụng."));
        return toOwnEmployerResponse(profile);
    }

    @Override
    @Transactional
    public EmployerOwnProfileResponse updateEmployerProfile(Long userId, UpdateEmployerProfileRequest request) {
        EmployerProfile profile = employerProfileRepository.findById(userId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy hồ sơ nhà tuyển dụng."));

        if (request.getEmployerType() != null && !request.getEmployerType().isBlank()) {
            profile.setEmployerType(request.getEmployerType());
        }
        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            profile.setDisplayName(request.getDisplayName().trim());
        }
        if (request.getContactName() != null) {
            profile.setContactName(request.getContactName());
        }
        if (request.getContactPhone() != null) {
            profile.setContactPhone(request.getContactPhone());
        }
        if (request.getTaxCode() != null) {
            profile.setTaxCode(request.getTaxCode());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getLogoUrl() != null) {
            profile.setLogoUrl(FileUrlValidator.normalize(request.getLogoUrl()));
        }
        if (request.getLogoVariant() != null && !request.getLogoVariant().isBlank()) {
            profile.setLogoVariant(request.getLogoVariant());
        }
        if (request.getWebsite() != null) {
            profile.setWebsite(request.getWebsite());
        }
        if (request.getAddress() != null) {
            profile.setAddress(request.getAddress());
        }
        if (request.getProvinceId() != null) {
            profile.setProvinceId(resolveProvinceId(request.getProvinceId()));
        }

        // Lưu hồ sơ = gửi duyệt (ADR 0007).
        //
        // Ngoại lệ: request chỉ đổi logo (mọi trường hồ sơ khác null) là cập
        // nhật ảnh, không phải gửi duyệt — người dùng thay logo thì không
        // phải chờ quản trị viên duyệt lại.
        boolean onlyLogoChanged = isLogoOnlyUpdate(request);
        boolean submitsForReview = !onlyLogoChanged
                && !Boolean.TRUE.equals(profile.getIsVerified());

        if (submitsForReview) {
            // Gửi duyệt lần đầu hoặc gửi lại sau khi bị từ chối.
            profile.setSubmittedAt(LocalDateTime.now());
            profile.setRejectedReason(null);
        }

        profile = employerProfileRepository.save(profile);

        // Hồ sơ mới gửi duyệt (hoặc gửi lại) -> báo cho các quản trị viên.
        if (submitsForReview) {
            employerVerificationService.notifyAdminsAboutPendingProfile(profile);
        }

        // Tên hiển thị đã được lưu trực tiếp vào hồ sơ (employer_profiles.display_name)
        return toOwnEmployerResponse(profile);
    }

    /**
     * Request chỉ đổi logo hay không — mọi trường hồ sơ khác đều null.
     *
     * <p>Logo được upload và lưu riêng (xem trang "Thông tin tổ chức") nên
     * việc thay ảnh không được làm hồ sơ quay lại hàng đợi duyệt.
     */
    private static boolean isLogoOnlyUpdate(UpdateEmployerProfileRequest request) {
        return request.getEmployerType() == null
                && request.getDisplayName() == null
                && request.getContactName() == null
                && request.getContactPhone() == null
                && request.getTaxCode() == null
                && request.getDescription() == null
                && request.getWebsite() == null
                && request.getProvinceId() == null
                && request.getAddress() == null;
    }

    @Override
    @Transactional(readOnly = true)
    public PublicEmployerProfileResponse getPublicEmployerProfile(String employerId) {
        EmployerProfile profile = employerProfileRepository.findBySlug(employerId)
                .orElseThrow(() -> ApiErrors.notFound("Không tìm thấy nhà tuyển dụng này."));

        var jobs = jobService.listByEmployer(profile.getUserId(), null).stream()
                .filter(job -> JobStatuses.isRecruiting(job.getStatus()))
                .toList();

        List<ReviewResponse> reviews = reviewRepository
                .findByRevieweeIdAndTargetTypeAndIsHiddenFalseOrderByCreatedAtDesc(profile.getUserId(), "EMPLOYER")
                .stream()
                .map(reviewService::toResponse)
                .toList();

        return PublicEmployerProfileResponse.builder()
                .profile(toEmployerResponse(profile))
                .jobs(jobs)
                .reviews(reviews)
                .build();
    }

    // ------------------------------------------------------------------
    // HELPERS
    // ------------------------------------------------------------------

    /** Chuyển public id của tỉnh ("hcm") sang mã số trong DB. */
    private Short resolveProvinceId(String provinceCode) {
        if (provinceCode == null || provinceCode.isBlank()) {
            return null;
        }
        return provinceRepository.findByCode(provinceCode).map(Province::getId).orElse(null);
    }

    /** Chuyển mã số tỉnh trong DB sang public id ("hcm"). */
    private String resolveProvinceCode(Short provinceId) {
        if (provinceId == null) {
            return null;
        }
        return provinceRepository.findById(provinceId).map(Province::getCode).orElse(null);
    }

    // ------------------------------------------------------------------
    // MAPPERS
    // ------------------------------------------------------------------

    private StudentProfileResponse toStudentResponse(StudentProfile profile) {
        List<StudentExperienceResponse> experiences = experienceRepository
                .findByStudentUserIdOrderBySortOrderAsc(profile.getUserId()).stream()
                .map(e -> StudentExperienceResponse.builder()
                        .id("exp-" + e.getId())
                        .company(Objects.requireNonNullElse(e.getCompany(), ""))
                        .position(Objects.requireNonNullElse(e.getPosition(), ""))
                        .startDate(Objects.requireNonNullElse(DateTimeUtils.toDate(e.getStartDate()), ""))
                        .endDate(DateTimeUtils.toDate(e.getEndDate()))
                        .description(Objects.requireNonNullElse(e.getDescription(), ""))
                        .build())
                .toList();

        // Lịch sử làm việc do hệ thống tự ghi khi đơn ứng tuyển hoàn thành.
        List<WorkHistoryResponse> workHistories = workHistoryService
                .listForStudent(profile.getUserId());

        StudentJobPreferenceResponse preferences = preferenceRepository.findByStudentId(profile.getUserId())
                .map(p -> StudentJobPreferenceResponse.builder()
                        .categoryIds(Objects.requireNonNullElse(p.getCategoryIds(), List.of()))
                        .employmentTypes(Objects.requireNonNullElse(p.getEmploymentTypes(), List.of()))
                        .salaryMin(p.getSalaryMin() != null ? p.getSalaryMin().intValue() : 0)
                        .salaryMax(p.getSalaryMax() != null ? p.getSalaryMax().intValue() : 0)
                        .provinceIds(Objects.requireNonNullElse(p.getProvinceIds(), List.of()))
                        .build())
                .orElseGet(() -> StudentJobPreferenceResponse.builder()
                        .categoryIds(List.of())
                        .employmentTypes(List.of("PART_TIME"))
                        .salaryMin(0)
                        .salaryMax(0)
                        .provinceIds(List.of())
                        .build());

        return StudentProfileResponse.builder()
                .id(profile.getSlug())
                .userId(profile.getUserId())
                .fullName(Objects.requireNonNullElse(profile.getFullName(), ""))
                .phone(Objects.requireNonNullElse(profile.getPhone(), ""))
                .dateOfBirth(DateTimeUtils.toDate(profile.getDateOfBirth()))
                .gender(profile.getGender())
                .studentCode(Objects.requireNonNullElse(profile.getStudentCode(), ""))
                .university(Objects.requireNonNullElse(profile.getUniversity(), ""))
                .major(Objects.requireNonNullElse(profile.getMajor(), ""))
                .yearOfStudy(profile.getYearOfStudy() != null ? profile.getYearOfStudy().intValue() : null)
                .provinceId(resolveProvinceCode(profile.getProvinceId()))
                .address(Objects.requireNonNullElse(profile.getAddress(), ""))
                .bio(Objects.requireNonNullElse(profile.getBio(), ""))
                .avatarUrl(profile.getAvatarUrl())
                .cvUrl(profile.getCvUrl())
                .cvFileName(fileStorageService.resolveOriginalFileName(profile.getCvUrl()))
                .cvMimeType(fileStorageService.resolveMimeType(profile.getCvUrl()))
                .skills(profile.getSkills() != null ? profile.getSkills() : List.of())
                .experiences(experiences)
                .workHistories(workHistories)
                .jobPreferences(preferences)
                .avgRating(profile.getAvgRating() != null ? profile.getAvgRating().doubleValue() : 0.0)
                .ratingCount(profile.getRatingCount() != null ? profile.getRatingCount() : 0)
                .createdAt(DateTimeUtils.toIso(profile.getCreatedAt()))
                .build();
    }

    private EmployerProfileResponse toEmployerResponse(EmployerProfile profile) {
        return EmployerProfileResponse.builder()
                .id(profile.getSlug())
                .userId(profile.getUserId())
                .employerType(profile.getEmployerType())
                .displayName(Objects.requireNonNullElse(profile.getDisplayName(), ""))
                .contactName(Objects.requireNonNullElse(profile.getContactName(), ""))
                .contactPhone(Objects.requireNonNullElse(profile.getContactPhone(), ""))
                .taxCode(profile.getTaxCode())
                .description(Objects.requireNonNullElse(profile.getDescription(), ""))
                .logoUrl(profile.getLogoUrl())
                .website(profile.getWebsite())
                .provinceId(resolveProvinceCode(profile.getProvinceId()))
                .address(Objects.requireNonNullElse(profile.getAddress(), ""))
                .isVerified(Boolean.TRUE.equals(profile.getIsVerified()))
                .avgRating(profile.getAvgRating() != null ? profile.getAvgRating().doubleValue() : 0.0)
                .ratingCount(profile.getRatingCount() != null ? profile.getRatingCount() : 0)
                .createdAt(DateTimeUtils.toIso(profile.getCreatedAt()))
                .build();
    }

    /**
     * Hồ sơ của chính nhà tuyển dụng — kèm thông tin quy trình duyệt.
     *
     * <p>Tách riêng khỏi {@link #toEmployerResponse} vì DTO công khai không
     * được lộ trạng thái quy trình (lý do từ chối là thông tin nội bộ).
     */
    private EmployerOwnProfileResponse toOwnEmployerResponse(EmployerProfile profile) {
        return EmployerOwnProfileResponse.builder()
                .id(profile.getSlug())
                .userId(profile.getUserId())
                .employerType(profile.getEmployerType())
                .displayName(Objects.requireNonNullElse(profile.getDisplayName(), ""))
                .contactName(Objects.requireNonNullElse(profile.getContactName(), ""))
                .contactPhone(Objects.requireNonNullElse(profile.getContactPhone(), ""))
                .taxCode(profile.getTaxCode())
                .description(Objects.requireNonNullElse(profile.getDescription(), ""))
                .logoUrl(profile.getLogoUrl())
                .website(profile.getWebsite())
                .provinceId(resolveProvinceCode(profile.getProvinceId()))
                .address(Objects.requireNonNullElse(profile.getAddress(), ""))
                .isVerified(Boolean.TRUE.equals(profile.getIsVerified()))
                .verificationStatus(EmployerVerificationStatus.of(profile).name())
                .submittedAt(DateTimeUtils.toIso(profile.getSubmittedAt()))
                .rejectedReason(profile.getRejectedReason())
                .avgRating(profile.getAvgRating() != null ? profile.getAvgRating().doubleValue() : 0.0)
                .ratingCount(profile.getRatingCount() != null ? profile.getRatingCount() : 0)
                .createdAt(DateTimeUtils.toIso(profile.getCreatedAt()))
                .build();
    }
}
