package com.uniwork.repository;

import com.uniwork.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository cho bảng `audit_logs` — nhật ký thao tác của quản trị viên.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
