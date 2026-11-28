package com.uniwork.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Thu hồi xác minh hồ sơ nhà tuyển dụng.
 *
 * <p>{@code reason} bắt buộc — thiếu sẽ trả 400.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployerRevokeRequest {

    /** Lý do thu hồi — bắt buộc. */
    private String reason;
}
