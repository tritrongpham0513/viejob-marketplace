package com.uniwork.service;

import com.uniwork.entity.AuditLog;
import com.uniwork.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Nghiệp vụ nhật ký thao tác nhạy cảm của quản trị viên.
 *
 * <p>Duyệt hồ sơ nhà tuyển dụng là hành động "pháp lý nhẹ": khiếu nại
 * "tôi không xin duyệt mà bị chặn" phải truy được. Vì vậy mỗi thao tác duyệt /
 * từ chối / thu hồi đều ghi 1 bản ghi.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Ghi 1 bản ghi nhật ký.
     *
     * @param actorId   quản trị viên thực hiện thao tác
     * @param action    mã hành động, ví dụ {@code EMPLOYER_VERIFY}
     * @param entityType loại đối tượng, ví dụ {@code EMPLOYER}
     * @param entityId  id của đối tượng bị tác động
     * @param oldData   trạng thái trước khi thao tác
     * @param newData   trạng thái sau khi thao tác
     */
    @Transactional
    public void record(Long actorId,
                       String action,
                       String entityType,
                       Long entityId,
                       Map<String, Object> oldData,
                       Map<String, Object> newData) {
        auditLogRepository.save(AuditLog.builder()
                .actorId(actorId)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldData(oldData)
                .newData(newData)
                .createdAt(java.time.LocalDateTime.now())
                .build());
    }
}
