package com.uniwork.service;

import com.uniwork.dto.request.EmployerVerifyRequest;
import com.uniwork.dto.response.AdminEmployerResponse;
import com.uniwork.entity.EmployerProfile;
import com.uniwork.entity.JobPost;
import com.uniwork.entity.User;
import com.uniwork.exception.AppException;
import com.uniwork.repository.EmployerProfileRepository;
import com.uniwork.repository.JobPostRepository;
import com.uniwork.repository.ProvinceRepository;
import com.uniwork.repository.UserRepository;
import com.uniwork.service.impl.EmployerVerificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test cho {@link EmployerVerificationServiceImpl} — quy trình duyệt hồ sơ
 * nhà tuyển dụng (ADR 0007).
 */
@ExtendWith(MockitoExtension.class)
class EmployerVerificationServiceImplTest {

    private static final Long EMPLOYER_ID = 100L;
    private static final Long ADMIN_ID = 1L;

    @Mock
    private EmployerProfileRepository employerProfileRepository;
    @Mock
    private JobPostRepository jobPostRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProvinceRepository provinceRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private EmployerVerificationServiceImpl service;

    private EmployerProfile profile;

    @BeforeEach
    void setUp() {
        profile = EmployerProfile.builder()
                .userId(EMPLOYER_ID)
                .slug("emp-abc")
                .employerType("COMPANY")
                .displayName("Công ty TNHH ABC")
                .contactName("Nguyễn Văn A")
                .contactPhone("0901234567")
                .isVerified(false)
                .submittedAt(LocalDateTime.now().minusHours(3))
                .rejectedReason(null)
                .build();
    }

    // ================================================================
    // A. DUYỆT
    // ================================================================

    @Test
    @DisplayName("Duyệt hồ sơ -> set isVerified/verifiedAt/verifiedBy, xoá rejected_reason")
    void approve_SetsVerifiedFields_AndClearsRejectedReason() {
        profile.setRejectedReason("MST chưa khớp");
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of());
        when(userRepository.findById(ADMIN_ID))
                .thenReturn(Optional.of(User.builder().id(ADMIN_ID).email("admin@uniwork.vn").build()));

        AdminEmployerResponse res = service.approve(EMPLOYER_ID, ADMIN_ID);

        assertTrue(profile.getIsVerified());
        assertNotNull(profile.getVerifiedAt());
        assertEquals(ADMIN_ID, profile.getVerifiedBy());
        assertNull(profile.getRejectedReason());
        assertEquals("APPROVED", res.getVerificationStatus());
    }

    @Test
    @DisplayName("Duyệt hồ sơ -> mở các tin PENDING_REVIEW của nhà tuyển dụng (set publishedAt nếu null)")
    void approve_OpensPendingJobs() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        JobPost pending = JobPost.builder()
                .id(9L)
                .slug("job-pending")
                .status("PENDING_REVIEW")
                .publishedAt(null)
                .build();
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of(pending));
        when(jobPostRepository.saveAll(any(List.class))).thenAnswer(inv -> inv.getArgument(0));

        service.approve(EMPLOYER_ID, ADMIN_ID);

        assertEquals("OPEN", pending.getStatus());
        assertNotNull(pending.getPublishedAt());
        verify(jobPostRepository).saveAll(any(List.class));
    }

    @Test
    @DisplayName("Duyệt hồ sơ -> không đụng vào tin đang OPEN")
    void approve_DoesNotTouchOpenJobs() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of());

        service.approve(EMPLOYER_ID, ADMIN_ID);

        verify(jobPostRepository, never()).saveAll(any(List.class));
    }

    @Test
    @DisplayName("Duyệt hồ sơ -> ghi 1 bản ghi audit với actor_id = quản trị viên")
    void approve_WritesAuditLog() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of());

        service.approve(EMPLOYER_ID, ADMIN_ID);

        ArgumentCaptor<String> actionCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Map<String, Object>> oldDataCaptor = ArgumentCaptor.forClass(Map.class);
        ArgumentCaptor<Map<String, Object>> newDataCaptor = ArgumentCaptor.forClass(Map.class);

        verify(auditLogService).record(
                eq(ADMIN_ID),
                actionCaptor.capture(),
                eq("EMPLOYER"),
                eq(EMPLOYER_ID),
                oldDataCaptor.capture(),
                newDataCaptor.capture());

        assertEquals("EMPLOYER_VERIFY", actionCaptor.getValue());
        assertEquals(Boolean.FALSE, oldDataCaptor.getValue().get("isVerified"));
        assertEquals(Boolean.TRUE, newDataCaptor.getValue().get("isVerified"));
    }

    @Test
    @DisplayName("Duyệt hồ sơ -> báo cho nhà tuyển dụng biết kết quả")
    void approve_NotifiesEmployer() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of());

        service.approve(EMPLOYER_ID, ADMIN_ID);

        verify(notificationService).push(
                eq(EMPLOYER_ID),
                eq("EMPLOYER_VERIFICATION"),
                anyString(),
                anyString(),
                eq("/employer/organization"));
    }

    // ================================================================
    // B. TỪ CHỐI
    // ================================================================

    @Test
    @DisplayName("Từ chối hồ sơ không nêu lý do -> Ném 400 BAD_REQUEST")
    void reject_ThrowsBadRequest_WhenReasonMissing() {
        AppException ex = assertThrows(AppException.class,
                () -> service.reject(EMPLOYER_ID, ADMIN_ID, "   "));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(employerProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Từ chối hồ sơ -> is_verified = false, lưu lý do, xoá verified_at/verified_by")
    void reject_SetsRejectedReason_AndClearsVerifiedFields() {
        profile.setIsVerified(true);
        profile.setVerifiedAt(LocalDateTime.now().minusDays(1));
        profile.setVerifiedBy(ADMIN_ID);

        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AdminEmployerResponse res = service.reject(EMPLOYER_ID, ADMIN_ID, "MST chưa khớp");

        assertEquals(Boolean.FALSE, profile.getIsVerified());
        assertEquals("MST chưa khớp", profile.getRejectedReason());
        assertNull(profile.getVerifiedAt());
        assertNull(profile.getVerifiedBy());
        assertEquals("REJECTED", res.getVerificationStatus());
    }

    @Test
    @DisplayName("Từ chối hồ sơ -> KHÔNG đụng vào tin tuyển dụng")
    void reject_DoesNotTouchJobs() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.reject(EMPLOYER_ID, ADMIN_ID, "MST chưa khớp");

        verify(jobPostRepository, never()).saveAll(any(List.class));
    }

    @Test
    @DisplayName("Từ chối hồ sơ -> ghi audit EMPLOYER_REJECT và báo nhà tuyển dụng")
    void reject_WritesAuditAndNotifies() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.reject(EMPLOYER_ID, ADMIN_ID, "MST chưa khớp");

        verify(auditLogService).record(
                eq(ADMIN_ID), eq("EMPLOYER_REJECT"), eq("EMPLOYER"), eq(EMPLOYER_ID),
                any(), any());
        verify(notificationService).push(
                eq(EMPLOYER_ID), eq("EMPLOYER_VERIFICATION"), anyString(), anyString(),
                eq("/employer/organization"));
    }

    // ================================================================
    // C. THU HỒI
    // ================================================================

    @Test
    @DisplayName("Thu hồi xác minh không nêu lý do -> Ném 400 BAD_REQUEST")
    void revoke_ThrowsBadRequest_WhenReasonMissing() {
        AppException ex = assertThrows(AppException.class,
                () -> service.revoke(EMPLOYER_ID, ADMIN_ID, null));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(employerProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Thu hồi xác minh -> is_verified = false, xoá verified_at/verified_by, giữ lý do")
    void revoke_ClearsVerifiedFields() {
        profile.setIsVerified(true);
        profile.setVerifiedAt(LocalDateTime.now().minusDays(1));
        profile.setVerifiedBy(ADMIN_ID);

        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.revoke(EMPLOYER_ID, ADMIN_ID, "Thông tin doanh nghiệp thay đổi");

        assertEquals(Boolean.FALSE, profile.getIsVerified());
        assertNull(profile.getVerifiedAt());
        assertNull(profile.getVerifiedBy());
        assertEquals("Thông tin doanh nghiệp thay đổi", profile.getRejectedReason());
    }

    @Test
    @DisplayName("Thu hồi xác minh -> tin đang chạy giữ nguyên, ghi audit EMPLOYER_REVOKE")
    void revoke_KeepsJobsAndWritesAudit() {
        profile.setIsVerified(true);

        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.revoke(EMPLOYER_ID, ADMIN_ID, "Thông tin doanh nghiệp thay đổi");

        verify(jobPostRepository, never()).saveAll(any(List.class));
        verify(auditLogService).record(
                eq(ADMIN_ID), eq("EMPLOYER_REVOKE"), eq("EMPLOYER"), eq(EMPLOYER_ID),
                any(), any());
    }

    // ================================================================
    // D. REQUEST / ROUTING
    // ================================================================

    @Test
    @DisplayName("Duyệt / từ chối theo hành động trong request -> verify() điều hướng đúng")
    void verify_ApproveAction_DelegatesToApprove() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(jobPostRepository
                .findByEmployerUserIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        EMPLOYER_ID, "PENDING_REVIEW"))
                .thenReturn(List.of());

        service.verify(EMPLOYER_ID, ADMIN_ID,
                EmployerVerifyRequest.builder().action("APPROVE").build());

        assertTrue(profile.getIsVerified());
    }

    @Test
    @DisplayName("verify với action = REJECT -> gọi reject")
    void verify_RejectAction_DelegatesToReject() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.of(profile));
        when(employerProfileRepository.save(any(EmployerProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.verify(EMPLOYER_ID, ADMIN_ID,
                EmployerVerifyRequest.builder().action("REJECT").reason("Thiếu thông tin").build());

        assertEquals("Thiếu thông tin", profile.getRejectedReason());
    }

    @Test
    @DisplayName("verify với action không hợp lệ -> Ném 400 BAD_REQUEST")
    void verify_ThrowsBadRequest_WhenActionInvalid() {
        AppException ex = assertThrows(AppException.class,
                () -> service.verify(EMPLOYER_ID, ADMIN_ID,
                        EmployerVerifyRequest.builder().action("XOA").build()));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    // ================================================================
    // E. ĐỌC DANH SÁCH
    // ================================================================

    @Test
    @DisplayName("Danh sách hồ sơ -> sắp xếp hồ sơ gửi duyệt gần nhất lên đầu")
    void list_SortsBySubmittedAtDesc() {
        EmployerProfile older = EmployerProfile.builder()
                .userId(101L).displayName("Cũ").submittedAt(LocalDateTime.now().minusDays(5)).build();
        EmployerProfile newer = EmployerProfile.builder()
                .userId(102L).displayName("Mới").submittedAt(LocalDateTime.now().minusHours(1)).build();

        when(employerProfileRepository.findForAdmin("PENDING", "")).thenReturn(List.of(older, newer));

        List<AdminEmployerResponse> res = service.list("PENDING", "");

        assertEquals(102L, res.get(0).getUserId());
        assertEquals(101L, res.get(1).getUserId());
    }

    @Test
    @DisplayName("Danh sách hồ sơ -> hồ sơ chưa gửi duyệt xếp theo created_at, xuống cuối")
    void list_PutsUnsubmittedLast() {
        EmployerProfile unsubmitted = EmployerProfile.builder()
                .userId(101L).displayName("Chưa gửi").submittedAt(null).build();
        EmployerProfile submitted = EmployerProfile.builder()
                .userId(102L).displayName("Đã gửi").submittedAt(LocalDateTime.now().minusHours(1)).build();

        when(employerProfileRepository.findForAdmin("ALL", "")).thenReturn(List.of(unsubmitted, submitted));

        List<AdminEmployerResponse> res = service.list("ALL", "");

        assertEquals(102L, res.get(0).getUserId());
        assertEquals(101L, res.get(1).getUserId());
        assertEquals("UNSUBMITTED", res.get(1).getVerificationStatus());
    }

    @Test
    @DisplayName("Danh sách hồ sơ -> lọc theo keyword (tìm trong display_name)")
    void list_FiltersByKeyword() {
        when(employerProfileRepository.findForAdmin("ALL", "abc")).thenReturn(List.of(profile));

        List<AdminEmployerResponse> res = service.list("ALL", "abc");

        assertEquals(1, res.size());
        verify(employerProfileRepository).findForAdmin("ALL", "abc");
    }

    @Test
    @DisplayName("Chi tiết hồ sơ không tồn tại -> Ném 404 NOT_FOUND")
    void detail_ThrowsNotFound_WhenProfileMissing() {
        when(employerProfileRepository.findById(EMPLOYER_ID)).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> service.detail(EMPLOYER_ID));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    // ================================================================
    // F. BÁO CHO QUẢN TRỊ VIÊN
    // ================================================================

    @Test
    @DisplayName("Nhà tuyển dụng gửi hồ sơ -> báo cho toàn bộ quản trị viên")
    void notifyAdminsAboutPendingProfile_NotifiesAllAdmins() {
        when(userRepository.findByRoleCode("ADMIN")).thenReturn(List.of(
                User.builder().id(1L).build(),
                User.builder().id(2L).build()));

        service.notifyAdminsAboutPendingProfile(profile);

        verify(notificationService).pushToAll(
                eq(List.of(1L, 2L)),
                eq("EMPLOYER_VERIFICATION"),
                anyString(),
                anyString(),
                eq("/admin/employers"));
    }

    @Test
    @DisplayName("Không có quản trị viên nào -> không gửi thông báo")
    void notifyAdminsAboutPendingProfile_DoesNothing_WhenNoAdmins() {
        when(userRepository.findByRoleCode("ADMIN")).thenReturn(List.of());

        service.notifyAdminsAboutPendingProfile(profile);

        verify(notificationService, never()).pushToAll(
                org.mockito.ArgumentMatchers.anyList(),
                anyString(),
                anyString(),
                anyString(),
                anyString());
    }
}
