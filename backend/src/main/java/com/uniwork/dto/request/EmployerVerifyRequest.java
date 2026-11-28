package com.uniwork.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Quyết định duyệt / từ chối hồ sơ nhà tuyển dụng.
 *
 * <p>{@code REJECT} bắt buộc có {@code reason} — thiếu sẽ trả 400.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployerVerifyRequest {

    /** Hành động duyệt hồ sơ. */
    public static final String ACTION_APPROVE = "APPROVE";

    /** Hành động từ chối hồ sơ. */
    public static final String ACTION_REJECT = "REJECT";

    /** APPROVE | REJECT */
    private String action;

    /** Lý do từ chối — bắt buộc khi action = REJECT. */
    private String reason;
}
