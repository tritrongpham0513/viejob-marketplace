-- ---------------------------------------------------------------------------
-- V20 — DUYỆT NHÀ TUYỂN DỤNG TRƯỚC KHI ĐĂNG TIN TUYỂN DỤNG
--
-- Thêm 2 cột để phân biệt 4 trạng thái quy trình duyệt hồ sơ NTD
-- (xem docs/adr/0007-employer-requires-admin-verification-before-posting-jobs.md):
--
--   Chưa gửi duyệt : submitted_at IS NULL
--   Chờ duyệt      : submitted_at IS NOT NULL AND is_verified = FALSE AND rejected_reason IS NULL
--   Bị từ chối     : is_verified = FALSE AND rejected_reason IS NOT NULL
--   Đã xác minh    : is_verified = TRUE
--
-- `rejected_reason` dùng chung cho cả "từ chối" và "thu hồi xác minh"
-- vì cả hai đều là "không còn được duyệt + cần lý do".
-- ---------------------------------------------------------------------------

ALTER TABLE employer_profiles
    ADD COLUMN submitted_at    DATETIME(6)  NULL AFTER verified_by,
    ADD COLUMN rejected_reason VARCHAR(500) NULL AFTER submitted_at;

-- Hồ sơ NTD demo đã được duyệt sẵn (seed V3 + V17) nhưng chưa có
-- `submitted_at` -> gán lại để trạng thái "Đã xác minh" suy ra đúng,
-- đồng thời không phá kịch bản demo (NTD demo vẫn đăng được tin ngay).
UPDATE employer_profiles
   SET submitted_at = COALESCE(verified_at, created_at)
 WHERE is_verified = TRUE
   AND submitted_at IS NULL;
