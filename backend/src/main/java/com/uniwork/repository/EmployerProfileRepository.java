package com.uniwork.repository;

import com.uniwork.entity.EmployerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho bảng `employer_profiles`.
 * PK = user_id (Long).
 */
@Repository
public interface EmployerProfileRepository extends JpaRepository<EmployerProfile, Long> {

    Optional<EmployerProfile> findBySlug(String slug);

    /**
     * Lọc hồ sơ nhà tuyển dụng cho màn hình duyệt của quản trị viên.
     *
     * <p>Trạng thái duyệt được **suy ra** từ cặp
     * {@code (submitted_at, is_verified, rejected_reason)} — không có cột
     * status riêng (xem ADR 0007). Vì vậy điều kiện lọc phải nằm ngay trong
     * truy vấn, không lọc ở tầng Java.
     *
     * @param status {@code PENDING | APPROVED | REJECTED | UNSUBMITTED | ALL} —
     *               {@code null} hoặc {@code ALL} = không lọc
     * @param keyword từ khoá tìm trong tên hiển thị, không phân biệt hoa thường
     */
    @Query("""
            SELECT e FROM EmployerProfile e
            WHERE (
                    :status IS NULL
                 OR :status = 'ALL'
                 OR (:status = 'PENDING'
                        AND e.submittedAt IS NOT NULL
                        AND e.isVerified = false
                        AND e.rejectedReason IS NULL)
                 OR (:status = 'APPROVED'
                        AND e.isVerified = true)
                 OR (:status = 'REJECTED'
                        AND e.isVerified = false
                        AND e.rejectedReason IS NOT NULL)
                 OR (:status = 'UNSUBMITTED'
                        AND e.submittedAt IS NULL)
            )
              AND (
                    :keyword IS NULL
                 OR LOWER(e.displayName) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    List<EmployerProfile> findForAdmin(@Param("status") String status,
                                       @Param("keyword") String keyword);
}
