package com.uniwork.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Entity ánh xạ bảng `audit_logs` — nhật ký thao tác nhạy cảm của quản trị viên.
 *
 * <p>Bảng đã có sẵn trong schema ({@code V1__init_schema.sql}) nhưng chưa có
 * entity nào sử dụng. Hiện dùng cho quy trình duyệt hồ sơ nhà tuyển dụng
 * (xem ADR 0007) — cần truy vết "ai duyệt lúc nào" khi có khiếu nại.
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Người thực hiện thao tác (quản trị viên). Null nếu tài khoản đã bị xoá. */
    @Column(name = "actor_id")
    private Long actorId;

    /** EMPLOYER_VERIFY | EMPLOYER_REJECT | EMPLOYER_REVOKE */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /** Loại đối tượng bị tác động — ví dụ "EMPLOYER". */
    @Column(name = "entity_type", length = 30)
    private String entityType;

    /** Id của đối tượng bị tác động — ở đây là `employer_profiles.user_id`. */
    @Column(name = "entity_id")
    private Long entityId;

    /** Trạng thái trước khi thao tác (dạng JSON object). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_data", columnDefinition = "json")
    private Map<String, Object> oldData;

    /** Trạng thái sau khi thao tác (dạng JSON object). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_data", columnDefinition = "json")
    private Map<String, Object> newData;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
