# Spec — Duyệt doanh nghiệp trước khi đăng tin tuyển dụng

> Tài liệu đặc tả cho tính năng **quản trị viên duyệt nhà tuyển dụng**, sau đó nhà tuyển dụng mới được đăng tin tuyển dụng.
> Nguồn sự thật về thuật ngữ: [`../../GLOSSARY.md`](../../GLOSSARY.md).
> Quyết định kiến trúc liên quan: [`../../docs/adr/0003-job-requires-admin-review-before-going-live.md`](../../docs/adr/0003-job-requires-admin-review-before-going-live.md), [`../../docs/adr/0001-cloudflare-r2-for-file-storage.md`](../../docs/adr/0001-cloudflare-r2-for-file-storage.md).

**Trạng thái:** đã chốt thiết kế, chưa implement.
**Phạm vi:** đúng một tính năng — nhà tuyển dụng phải được quản trị viên duyệt trước khi đăng tin tuyển dụng. Không có giấy tờ, không có hạn xác minh, không tự động duyệt.

---

## Problem Statement

Bảng `employer_profiles` **đã có sẵn** cột trạng thái xác minh:

```sql
is_verified   BOOLEAN      NOT NULL DEFAULT FALSE,
verified_at   DATETIME(6)  NULL,
verified_by   BIGINT       NULL,   -- admin xác minh
```

(`backend/src/main/resources/db/migration/V1__init_schema.sql:159-161`, entity `EmployerProfile.java:83-92`)

Nhưng **không có cơ chế nào để duyệt**:

- `AdminController` chỉ có `dashboard`, `users`, `categories`, `positions`, `jobs`, `reviews`, `work-history` — không có endpoint nào cho hồ sơ nhà tuyển dụng.
- Không có trang UI nào cho quản trị viên xem danh sách nhà tuyển dụng chờ duyệt (`app/src/pages/admin/` chỉ có `index`, `jobs`, `categories`, `users`, `reviews`).
- `is_verified` chỉ được **đọc** để hiện badge "đã xác minh" (`ProfileServiceImpl.java:358`, `JobServiceImpl.java:1062`) — không có đường nào **ghi** nó.

Hệ quả:

1. **Nhà tuyển dụng không có uy tín nào trước khi đăng tin.** Sinh viên nhìn thấy một logo và một cái tên, không biết quán đó có thật không. Mọi tin đều chỉ được kiểm duyệt _sau khi_ đã đăng, và khi đó tin đã kịp thu hút lượt xem.
2. **Quy trình duyệt hiện tại là một nửa.** ADR 0003 chốt "tin tuyển dụng phải duyệt admin trước khi đi live" với lý do _chống spam_, _chất lượng_, _pháp lý_ — nhưng đối tượng bị spam là **nhà tuyển dụng**, không phải tin. Một tài khoản spam có thể đăng vô hạn tin, mỗi tin lại phải chờ admin duyệt tay.
3. **Tin tuyển dụng giả vẫn "đi live" được** nếu admin duyệt tin mà không biết nhà tuyển dụng chưa từng được xác minh.

Đã có sẵn hạ tầng để làm việc này: bảng `audit_logs`, `notificationService.push`, realtime websocket. Thiếu mỗi quy trình.

---

## Solution

Bổ sung quy trình **duyệt nhà tuyển dụng** chạy **trước** quy trình duyệt tin.

- Nhà tuyển dụng lưu hồ sơ → tự động gửi duyệt → quản trị viên xét ở `/admin/employers`.
- Chưa được duyệt → **không đăng được tin tuyển dụng** (`403` với mã lỗi `EMPLOYER_NOT_VERIFIED`).
- Được duyệt → mọi tin đang chờ duyệt của họ **tự mở**, không phải duyệt lại từng tin.
- Bị từ chối → nhà tuyển dụng sửa hồ sơ, lưu lại → gửi duyệt lại. Không giới hạn số lần.

Cơ chế hiện có **không bị thay đổi**: duyệt tin vẫn là duyệt tin. Điểm khác biệt là tin của nhà tuyển dụng **đã được duyệt** thì admin chỉ cần duyệt nội dung tin, không cần điều tra doanh nghiệp từ đầu.

---

## User Stories

### Nhà tuyển dụng (EMPLOYER)

1. As a nhà tuyển dụng, I want biết hồ sơ của tôi đang ở trạng thái nào (chờ duyệt / đã xác minh / bị từ chối), so that tôi không phải đoán vì sao mình không đăng được tin.
2. As a nhà tuyển dụng, I want đọc được lý do bị từ chối, so that tôi biết cần sửa gì thay vì gửi lại y hệt.
3. As a nhà tuyển dụng, I want sửa hồ sơ rồi gửi duyệt lại không cần hỏi admin, so that tôi không phải chờ mỗi vòng.
4. As a nhà tuyển dụng, I want vẫn quản lý tin cũ và trả lời đơn ứng tuyển khi chưa được duyệt, so that tôi không bị đứt nguồn thu nhập.
5. As a nhà tuyển dụng, I want được báo rõ ngay khi bấm Đăng tin mà chưa được duyệt, so that tôi hiểu vì sao nút bị chặn.
6. As a nhà tuyển dụng, I want tin của tôi tự mở khi doanh nghiệp được duyệt, so that tôi không phải gửi duyệt lại từng tin.

### Quản trị viên (ADMIN)

7. As a quản trị viên, I want xem danh sách nhà tuyển dụng chờ duyệt, so that tôi xử lý được hàng đợi.
8. As a quản trị viên, I want tìm theo tên và lọc theo trạng thái, so that tôi không phải cuộn toàn bộ danh sách.
9. As a quản trị viên, I want xem hồ sơ đầy đủ ở một trang riêng, so that tôi xét được thông tin pháp lý (mã số thuế, địa chỉ, website).
10. As a quản trị viên, I want bắt buộc gõ lý do khi từ chối, so that nhà tuyển dụng biết phải sửa gì.
11. As a quản trị viên, I want thu hồi được xác minh khi phát hiện doanh nghiệp sai, so that tôi không bị khoá vào một quyết định cũ.
12. As a quản trị viên, I want có vết ai duyệt lúc nào, so that tôi truy vết được khi có khiếu nại.

### Kỹ thuật / vận hành

13. As a người kỹ thuật, I want phân biệt được "chưa gửi duyệt" với "đã bị từ chối", so that hàng đợi duyệt không chứa nhà tuyển dụng mới đăng ký.
14. As a người kỹ thuật, I want một mã lỗi riêng, so that frontend hiện đúng hướng dẫn thay vì thông báo chung chung.
15. As a người kỹ thuật, I want dùng lại cột `is_verified` sẵn có, so that không phải viết lại toàn bộ phần hiển thị badge.

---

## Implementation Decisions

### 1. Model trạng thái: boolean + 2 cột bổ sung

Giữ `is_verified` làm **cờ hiển thị** (đã dùng ở `PublicEmployerProfileResponse`, `JobResponse.employer.verified`) và thêm 2 cột để phân biệt các trạng thái.

Migration mới `backend/src/main/resources/db/migration/V20__employer_verification.sql`:

```sql
ALTER TABLE employer_profiles
    ADD COLUMN submitted_at    DATETIME(6) NULL AFTER verified_by,
    ADD COLUMN rejected_reason VARCHAR(500) NULL AFTER submitted_at;
```

Ba trạng thái suy ra được từ dữ liệu, **không cần cột status enum, không cần bảng riêng**:

| Trạng thái         | Điều kiện                                                                      |
| ------------------ | ------------------------------------------------------------------------------ |
| **Chưa gửi duyệt** | `submitted_at IS NULL`                                                         |
| **Chờ duyệt**      | `submitted_at IS NOT NULL AND is_verified = FALSE AND rejected_reason IS NULL` |
| **Bị từ chối**     | `is_verified = FALSE AND rejected_reason IS NOT NULL`                          |
| **Đã xác minh**    | `is_verified = TRUE`                                                           |

> Vì sao không dùng `verification_status` enum: trạng thái đã lộ ra từ cặp `(is_verified, rejected_reason, submitted_at)`. Thêm cột thứ 4 là lặp lại cùng một sự thật ở hai nơi — mọi lần ghi trạng thái phải giữ cả hai đồng bộ, nghĩa là thêm một đường hỏng.

### 2. Vòng đời gửi duyệt

**Không có nút "Gửi duyệt".** Lưu hồ sơ là gửi duyệt.

- Đăng ký mới → hồ sơ tạo với `submitted_at = NULL` (chưa gửi duyệt, **không** vào hàng đợi duyệt).
- Nhà tuyển dụng lưu hồ sơ lần đầu (`PUT /api/v1/employer/profile`) → `submitted_at = now()`, `rejected_reason = NULL` → vào hàng đợi.
- Sau khi bị từ chối: nhà tuyển dụng sửa hồ sơ → lưu lại → `submitted_at = now()`, `rejected_reason = NULL` → gửi duyệt lại.
- Không giới hạn số lần gửi lại.

Hệ quả cần xử lý: `updateEmployerProfile` hiện được gọi bởi form hồ sơ. Mỗi lần lưu đều là một lần gửi duyệt — kể cả khi nhà tuyển dụng đã được duyệt. Xem mục 4.

### 3. Quy trình duyệt ở tầng quản trị

**Quy trình duyệt doanh nghiệp chạy trước quy trình duyệt tin.**

- **Duyệt doanh nghiệp**: nhà tuyển dụng gửi hồ sơ → quản trị viên xét hồ sơ → duyệt hoặc từ chối. Tiêu chí là **thông tin pháp lý trên hồ sơ** (tên hiển thị, mã số thuế, địa chỉ, website, thông tin liên hệ). Không yêu cầu giấy tờ, không upload ảnh MST.
- **Duyệt tin**: nhà tuyển dụng **đã được duyệt** → đăng tin → tin ở `PENDING_REVIEW` → quản trị viên duyệt nội dung tin. Đây là quy trình hiện có (ADR 0003), **không thay đổi**.

Quan hệ nhân quả: quy trình duyệt tin bảo vệ **sinh viên** khỏi nội dung tin xấu; quy trình duyệt doanh nghiệp bảo vệ **sinh viên** khỏi nhà tuyển dụng giả. Hai quy trình độc lập, cùng người quản trị viên thực hiện.

Khi nhà tuyển dụng được duyệt, các tin đang ở `PENDING_REVIEW` của họ **tự chuyển `OPEN`** — quản trị viên không phải duyệt lại từng tin.

### 4. Chặn đăng tin

Chặn tại `JobServiceImpl.create()` (`backend/src/main/java/com/uniwork/service/impl/JobServiceImpl.java:241`), trước khi dựng entity:

```java
if (!Boolean.TRUE.equals(employer.getIsVerified())) {
    throw ApiErrors.forbidden(
        "Hồ sơ của bạn chưa được duyệt. Vui lòng hoàn thiện hồ sơ để quản trị viên duyệt.",
        "EMPLOYER_NOT_VERIFIED");
}
```

- `ApiErrors` hiện chỉ có `forbidden(message)` → thêm overload `forbidden(message, code)`.
- **Chỉ chặn tạo tin** (`POST /api/v1/employer/jobs`). Sửa tin (`PUT`), quản lý tin cũ, xem/trả lời đơn ứng tuyển, xem đánh giá — **không bị chặn**. Nhà tuyển dụng chưa được duyệt vẫn kiếm được từ những đơn đã có.
- Tin đã đăng của nhà tuyển dụng chưa được duyệt **giữ nguyên trạng thái** — không ẩn, không xoá. Đây là hành vi một chiều: chặn tin **mới**, không động vào tin **cũ**.
- Nhà tuyển dụng bị từ chối **không** ảnh hưởng tin nào đã có.

### 5. Sửa hồ sơ sau khi đã được duyệt

Nhà tuyển dụng đã được duyệt sửa hồ sơ → **giữ nguyên cờ `is_verified`**, không reset về chờ duyệt.

Lý do: quyết định duyệt là về **danh tính doanh nghiệp** (tên, mã số thuế, địa chỉ), không phải về từng lần sửa mô tả. Reset mỗi lần sửa sẽ tạo tình huống vô lý: một doanh nghiệp đã xác minh phải xin duyệt lại chỉ vì sửa câu mô tả.

Nhưng vẫn cần phân biệt "lần gửi duyệt đầu tiên" với "gửi lại sau khi bị từ chối", nên logic cập nhật:

```
nếu is_verified == FALSE:
    submitted_at    = now()      // gửi duyệt (lần đầu hoặc gửi lại)
    rejected_reason = NULL
ngược lại (đã được duyệt):
    giữ nguyên is_verified, submitted_at, rejected_reason
```

### 6. Admin có thể thu hồi xác minh

Admin được gỡ cờ `is_verified` bất kỳ lúc nào (doanh nghiệp sai pháp lý phát hiện sau khi duyệt).

- `is_verified = FALSE`, `rejected_reason = <lý do thu hồi>`, `verified_at = NULL`, `verified_by = NULL`.
- Sau khi bị thu hồi, nhà tuyển dụng sửa hồ sơ và lưu lại → gửi duyệt lại như bình thường.
- Tin đã đăng của nhà tuyển dụng bị thu hồi: **giữ nguyên**. Đây là hậu quả có chủ ý — thu hồi là biện pháp tạm, không nên làm tin biến mất khỏi sinh viên đã ứng tuyển.

### 7. API contract

Mới, dưới `/api/v1/admin/employers` (`ApiEndpoints.V1_ADMIN` đã tồn tại, `SecurityConfig` đã chặn `V1_ADMIN/**` cho role `ADMIN` — không cần sửa cấu hình bảo mật):

```
GET   /api/v1/admin/employers?status=&keyword=
      → danh sách hồ sơ NTD
      status: PENDING | APPROVED | REJECTED | UNSUBMITTED | ALL
      keyword: lọc theo tên hiển thị

GET   /api/v1/admin/employers/{id}
      → chi tiết hồ sơ (id = user_id dạng Long)

PATCH /api/v1/admin/employers/{id}/verify
      body: { action: "APPROVE" | "REJECT", reason?: string }
      → duyệt / từ chối

PATCH /api/v1/admin/employers/{id}/revoke
      body: { reason: string }
      → thu hồi xác minh
```

`REJECT` **bắt buộc** có `reason` — thiếu → `400`.

DTO mới:

- `dto/response/AdminEmployerResponse` — hồ sơ + trạng thái duyệt + tên người duyệt.
- `dto/request/EmployerVerifyRequest` — `{ action, reason }`.
- `dto/request/EmployerRevokeRequest` — `{ reason }`.

`EmployerProfileResponse` (trả về cho nhà tuyển dụng ở `/employer/profile`) thêm: `submittedAt`, `rejectedReason`, `verificationStatus` — để banner trên UI biết hiển thị gì.

### 8. API contract — chặn đăng tin

Response lỗi `403` với mã riêng, theo envelope hiện có:

```json
{
  "timestamp": "2026-11-28T10:00:00",
  "status": 403,
  "success": false,
  "code": "EMPLOYER_NOT_VERIFIED",
  "message": "Hồ sơ của bạn chưa được duyệt. Vui lòng hoàn thiện hồ sơ để quản trị viên duyệt.",
  "errors": []
}
```

`app/src/lib/api-error.ts` đọc `code` — frontend dùng mã này để hiện banner hướng dẫn thay vì toast lỗi chung.

### 9. Thông báo

Chỉ thông báo **trong ứng dụng** (`notificationService.push` + realtime websocket đã có sẵn). **Không gửi email** — `MailService` hiện chỉ có `sendVerificationEmail`, và thêm email cho một sự kiện admin xử lý trong vài giờ là độ trễ không ai đọc.

| Sự kiện                  | Người nhận     | Nội dung                                                                              |
| ------------------------ | -------------- | ------------------------------------------------------------------------------------- |
| Nhà tuyển dụng gửi hồ sơ | Mọi admin      | "Có hồ sơ nhà tuyển dụng mới chờ duyệt" → link `/admin/employers`                     |
| Được duyệt               | Nhà tuyển dụng | "Hồ sơ của bạn đã được duyệt" → link `/employer/organization`                         |
| Bị từ chối               | Nhà tuyển dụng | "Hồ sơ của bạn bị từ chối" + lý do → link `/employer/organization`                    |
| Bị thu hồi               | Nhà tuyển dụng | "Xác minh doanh nghiệp của bạn đã bị thu hồi" + lý do → link `/employer/organization` |

Bản ghi thông báo dùng `type = "EMPLOYER_VERIFICATION"`, `refType = "EMPLOYER"`.

### 10. Vết audit

Bảng `audit_logs` đã tồn tại (`V1__init_schema.sql:430-438`) nhưng **chưa có entity/service nào** trong codebase — cần tạo mới:

```
action      = EMPLOYER_VERIFY | EMPLOYER_REJECT | EMPLOYER_REVOKE
entity_type = EMPLOYER
entity_id   = user_id
old_data    = { isVerified, rejectedReason }
new_data    = { isVerified, rejectedReason }
actor_id    = admin.id
```

Lý do: duyệt doanh nghiệp là hành động pháp lý nhẹ — khiếu nại "tôi không xin duyệt mà bị chặn" phải truy được.

### 11. Giao diện quản trị

**Trang mới** `/admin/employers` (không gộp vào `/admin/users` — khối lượng và mục đích khác nhau, và `/admin/users` đang phục vụ việc khoá/đổi vai trò).

- Tìm kiếm theo tên hiển thị + bộ lọc trạng thái (Chờ duyệt / Đã xác minh / Bị từ chối / Chưa gửi duyệt / Tất cả).
- Bảng: logo + tên, loại (công ty / cá nhân), mã số thuế, địa chỉ, thời điểm gửi duyệt, trạng thái.
- Sắp xếp mặc định: mới gửi duyệt nhất lên đầu.

**Trang chi tiết** `/admin/employers/:id` — hiển thị **chỉ hồ sơ**: tên hiển thị, loại, mã số thuế, địa chỉ, website, tên/điện thoại liên hệ, mô tả, thời điểm gửi duyệt, lý do từ chối (nếu có). **Không** xem tin đã đăng, đơn ứng tuyển, điểm đánh giá — quyết định duyệt dựa trên danh tính doanh nghiệp, không phải vận hành của họ.

Nút hành động:

- **Duyệt** → xác nhận, không cần nhập gì.
- **Từ chối** → hộp thoại bắt buộc nhập lý do (textarea, không có mặc định).
- **Thu hồi xác minh** → chỉ hiện khi đang ở trạng thái đã xác minh, hộp thoại bắt buộc nhập lý do.

### 12. Giao diện nhà tuyển dụng

**`/employer/organization`** — banner trạng thái ngay trên đầu form:

| Trạng thái     | Nội dung banner                                                                          |
| -------------- | ---------------------------------------------------------------------------------------- |
| Chưa gửi duyệt | "Hoàn thiện hồ sơ và lưu lại để gửi duyệt. Lưu hồ sơ là gửi duyệt — không có nút riêng." |
| Chờ duyệt      | "Hồ sơ của bạn đang chờ quản trị viên duyệt. Bạn sẽ được thông báo khi có kết quả."      |
| Bị từ chối     | "Hồ sơ của bạn bị từ chối: _<lý do>_. Sửa hồ sơ và lưu lại để gửi duyệt lại."            |
| Đã xác minh    | "Doanh nghiệp của bạn đã được xác minh. Bạn có thể đăng tin tuyển dụng."                 |

**`/employer/jobs/new`** (form đăng tin) — khi nhà tuyển dụng chưa được duyệt:

- Nút "Đăng tin" bị vô hiệu hoá kèm giải thích ngay dưới nút, link tới `/employer/organization`.
- Backend vẫn là nơi **thực thi** luật — frontend chỉ để trải nghiệm dễ chịu, không phải hàng rào.

**`/employer/:id`** (hồ sơ công khai) — chỉ hiện badge "Đã xác minh" khi `is_verified = true`. Hồ sơ chưa duyệt hoặc bị từ chối **không hiện gì** — không gắn nhãn "chưa xác minh" công khai, vì đó là trạng thái của quy trình nội bộ, không phải thông tin hữu ích cho sinh viên.

### 13. Route frontend

```
paths.ts:   ADMIN.EMPLOYERS = "/admin/employers"
            ADMIN.EMPLOYER_DETAIL(id) = `/admin/employers/${id}`
router.tsx: 2 route mới trong khối ADMIN (RequireRole roles={["ADMIN"]})
```

Sidebar quản trị: thêm mục "Nhà tuyển dụng" — kiểm tra `app/src/components/layout/` để thêm đúng chỗ.

### 14. Query keys

`features/shared/query-keys.ts` — bổ sung (giữ nguyên quy tắc: mọi định nghĩa nằm ở `shared`, feature chỉ re-export):

```ts
employers: (status?: string, keyword?: string) =>
  [...ADMIN_KEYS.all, "employers", status ?? "ALL", keyword ?? ""] as const,
employerDetail: (id: string) =>
  [...ADMIN_KEYS.all, "employers", "detail", id] as const,
```

### 15. Seed demo

Các nhà tuyển dụng demo (`V17__demo_seed.sql:489-498`) đã có `is_verified = 1`, `verified_at`, `verified_by = 1003` — nhưng **chưa có `submitted_at`**. Migration `V20` bổ sung:

```sql
UPDATE employer_profiles
SET submitted_at = COALESCE(verified_at, created_at)
WHERE is_verified = TRUE AND submitted_at IS NULL;
```

Mục tiêu: không phá kịch bản demo hiện tại (nhà tuyển dụng demo phải đăng được tin ngay). **Không** seed thêm nhà tuyển dụng ở trạng thái "chờ duyệt" trong `V20` — nếu muốn demo luồng duyệt, tạo tài khoản qua `/register` khi trình diễn.

### 16. Vòng đời tin khi duyệt / thu hồi

| Sự kiện                   | Tin `PENDING_REVIEW` | Tin `OPEN` | Tin khác   |
| ------------------------- | -------------------- | ---------- | ---------- |
| Nhà tuyển dụng được duyệt | → `OPEN`             | giữ nguyên | giữ nguyên |
| Nhà tuyển dụng bị từ chối | giữ nguyên           | giữ nguyên | giữ nguyên |
| Xác minh bị thu hồi       | giữ nguyên           | giữ nguyên | giữ nguyên |

Chuyển tin sang `OPEN` khi duyệt: dùng `jobPostRepository` cập nhật hàng loạt theo `employer.user_id` + `status = 'PENDING_REVIEW'`.

### 17. Thứ tự triển khai

1. Migration `V20` + entity `EmployerProfile` (2 cột mới) + entity `AuditLog` + repository.
2. DTO: `AdminEmployerResponse`, `EmployerVerifyRequest`, `EmployerRevokeRequest`; thêm field vào `EmployerProfileResponse`.
3. `AuditLogService` (mới, tối giản) + `EmployerVerificationService` (duyệt / từ chối / thu hồi / danh sách).
4. `AdminController` — 4 endpoint mới.
5. Chặn `JobServiceImpl.create` + `ApiErrors.forbidden(message, code)`.
6. `ProfileServiceImpl.updateEmployerProfile` — set `submitted_at` khi chưa được duyệt.
7. Frontend: types + `admin.service.ts` + query keys + hooks.
8. Frontend: trang `/admin/employers` + `/admin/employers/:id`.
9. Frontend: banner `/employer/organization` + chặn form đăng tin.
10. Docs: ADR `0007-employer-requires-admin-verification-before-posting-jobs.md` + `GLOSSARY` + `feature-map` + `system-guide`.

---

## Testing Decisions

### Nguyên tắc

- Kiểm tra **hành vi**, không kiểm tra implementation detail.
- Backend test ở `backend/src/test/java/com/uniwork/`; frontend test ở `app/src/**/*.test.ts` theo pattern hiện có.

### Backend

1. `POST /api/v1/employer/jobs` với hồ sơ `is_verified = false` → `403`, `code = EMPLOYER_NOT_VERIFIED`, **không** tạo tin.
2. `POST /api/v1/employer/jobs` với hồ sơ `is_verified = true` → `201`, tin ở `PENDING_REVIEW`.
3. `PUT /api/v1/employer/jobs/{id}` (sửa tin) với hồ sơ chưa duyệt → vẫn thành công (không chặn).
4. `PUT /api/v1/employer/profile` lần đầu → `submitted_at` được set, `rejected_reason = null`.
5. `PUT /api/v1/employer/profile` khi đã được duyệt → `is_verified` **không** đổi, `submitted_at` **không** đổi.
6. `PUT /api/v1/employer/profile` sau khi bị từ chối → `submitted_at` cập nhật, `rejected_reason` bị xoá.
7. `GET /api/v1/admin/employers?status=PENDING` → chỉ trả về hồ sơ chờ duyệt (đã gửi, chưa duyệt, không bị từ chối).
8. `GET /api/v1/admin/employers?status=PENDING` → **không** trả về hồ sơ `submitted_at IS NULL`.
9. `GET /api/v1/admin/employers?keyword=` → lọc theo tên hiển thị, không phân biệt hoa thường.
10. `PATCH /api/v1/admin/employers/{id}/verify` action `APPROVE` → `is_verified = true`, `verified_at`/`verified_by` set, `rejected_reason = null`.
11. Sau (10): các tin `PENDING_REVIEW` của nhà tuyển dụng chuyển `OPEN`.
12. `PATCH .../verify` action `REJECT` **không có** `reason` → `400`.
13. `PATCH .../verify` action `REJECT` có `reason` → `is_verified = false`, `rejected_reason` set, tin **không** đổi trạng thái.
14. `PATCH .../revoke` trên hồ sơ đã xác minh → `is_verified = false`, `verified_at`/`verified_by` null, tin giữ nguyên.
15. Mỗi thao tác duyệt/từ chối/thu hồi → có 1 bản ghi `audit_logs` với `actor_id` = admin đang đăng nhập.
16. `POST /api/v1/employer/jobs` với hồ sơ `is_verified = false` **và** token không phải EMPLOYER → `403` (RBAC ở `SecurityConfig` chặn trước).
17. `GET /api/v1/employer/profile` → trả `verificationStatus`, `submittedAt`, `rejectedReason`.

### Frontend

18. Trang `/admin/employers`: bộ lọc trạng thái đổi → gọi lại API với `status` tương ứng.
19. Trang `/admin/employers`: tìm kiếm → gọi lại API với `keyword`.
20. Hộp thoại từ chối: bấm "Từ chối" mà chưa nhập lý do → nút xác nhận bị vô hiệu hoá.
21. Trang `/employer/organization`: hồ sơ ở trạng thái bị từ chối → banner hiện lý do từ chối.
22. Form đăng tin: hồ sơ chưa duyệt → nút "Đăng tin" bị vô hiệu hoá + hiện giải thích.
23. Hồ sơ công khai: `isVerified = false` → không render badge "Đã xác minh".

### Kiểm tra tay

- Nhà tuyển dụng mới đăng ký → lưu hồ sơ → xuất hiện trong tab "Chờ duyệt" của admin.
- Admin từ chối kèm lý do → nhà tuyển dụng nhận thông báo, thấy lý do trên banner.
- Nhà tuyển dụng sửa + lưu lại → hồ sơ quay lại "Chờ duyệt", lý do cũ biến mất.
- Admin duyệt → nhà tuyển dụng nhận thông báo → đăng tin → tin **tự mở** (không phải chờ duyệt lần 2).
- Admin thu hồi xác minh → nhà tuyển dụng không đăng được tin nữa, nhưng tin cũ vẫn hiện.

---

## Out of Scope

- Upload giấy tờ (ảnh MST, giấy phép kinh doanh).
- Tự động duyệt theo mã số thuế, đối chiếu từ cơ sở dữ liệu doanh nghiệp bên ngoài.
- Hạn xác minh (verified hết hạn sau 12 tháng phải duyệt lại).
- Quy trình duyệt nhiều bước / nhiều cấp duyệt.
- Hồ sơ xác minh cho **sinh viên** (chỉ nhà tuyển dụng).
- Chặn nhà tuyển dụng chưa duyệt đăng **bình luận/đánh giá** — đánh giá là quyền của sinh viên sau khi làm việc, không liên quan tới trạng thái xác minh.
- Gửi email khi duyệt/từ chối.
- Ẩn tin của nhà tuyển dụng bị từ chối hoặc bị thu hồi xác minh.
- Xem lịch sử các lần gửi duyệt (chỉ giữ lần gần nhất).

---

## Further Notes

### Rủi ro còn lại

- **Chặn đăng tin là nghẽn cổ chai vận hành.** Mỗi nhà tuyển dụng mới phải chờ admin duyệt trước lần đăng tin đầu tiên. Nếu admin không duyệt kịp, nhà tuyển dụng có thể bỏ luôn nền tảng. Cần cân nhắc **SLA** (ví dụ duyệt trong 24 giờ) và đếm số hồ sơ chờ trên dashboard quản trị.
- **Hàng đợi duyệt có thể dồn ứng** khi làn đăng ký tăng. Chưa có giới hạn số hồ sơ chờ duyệt — nếu cần, thêm `employer_profiles.verification_requested_at` để đo tuổi hàng đợi.
- **Hồ sơ trùng lặp**: một người có thể đăng ký nhiều tài khoản nhà tuyển dụng để né chặn. Duyệt bằng mắt không chặn được trường hợp này — cần so khớp mã số thuế ở tầng khác nếu thấy dấu hiệu.
- **Cột `verified_by` trỏ tới `users.id` không có FK** (giống `verified_at` hiện tại) — đồng bộ với schema sẵn có, nhưng không được bảo đảm toàn vẹn tham chiếu.

### Câu hỏi đã chốt trong phiên thiết kế

| #   | Quyết định                                                                                                                  |
| --- | --------------------------------------------------------------------------------------------------------------------------- |
| Q1  | Mục đích: **chặn đăng tin**, không chỉ hiện badge                                                                           |
| Q2  | Model trạng thái: boolean `is_verified` + thêm `submitted_at` và `rejected_reason` (không dùng bảng riêng, không dùng enum) |
| Q3  | Chặn tại lúc **tạo tin**; tin cũ của NTD chưa duyệt giữ nguyên                                                              |
| Q4  | Tiêu chí duyệt: **admin tự đối chiếu**, không ràng buộc trường nào trên hồ sơ                                               |
| Q5  | Bị từ chối → sửa hồ sơ → lưu lại → gửi duyệt lại; **không giới hạn** số lần                                                 |
| Q6  | Admin UI: **trang mới** `/admin/employers`, có **trang chi tiết** `/admin/employers/:id`                                    |
| Q7  | Thông báo cho cả duyệt và từ chối, **không gửi email**                                                                      |
| Q8  | Nhà tuyển dụng demo được duyệt sẵn, không phá kịch bản demo                                                                 |
| Q9  | **Không yêu cầu giấy tờ** — admin xét hồ sơ trên web                                                                        |
| Q10 | Admin xét **chỉ hồ sơ**, không xem tin/đơn/đánh giá                                                                         |
| Q11 | NTD chưa duyệt vẫn quản lý tin cũ và đơn ứng tuyển bình thường                                                              |
| Q12 | Admin **có thể thu hồi** xác minh bất kỳ lúc nào                                                                            |
| Q13 | **Không có nút "Gửi duyệt"** — lưu hồ sơ là gửi duyệt                                                                       |
| Q14 | Admin thấy nhà tuyển dụng **đã gửi duyệt** trong danh sách chờ duyệt                                                        |
| Q15 | Lý do từ chối: **admin gõ tự do**, bắt buộc nhập                                                                            |
| Q16 | NTD đã duyệt sửa hồ sơ → **giữ cờ xác minh**                                                                                |
| Q17 | Công cụ trang admin: **tìm kiếm + lọc trạng thái**                                                                          |
| Q18 | Khi NTD được duyệt → tin `PENDING_REVIEW` **tự chuyển `OPEN`**                                                              |
| Q19 | Lỗi chặn đăng tin: mã riêng **`EMPLOYER_NOT_VERIFIED`** (403)                                                               |
| Q20 | Ghi **audit log** cho mọi thao tác duyệt/từ chối/thu hồi                                                                    |
| Q21 | Hồ sơ công khai: chỉ hiện badge khi **đã xác minh**; chưa duyệt không hiện gì                                               |
| Q22 | Gửi duyệt lại → `submitted_at` cập nhật, `rejected_reason` bị **xoá**                                                       |
| Q23 | Từ chối **không** ảnh hưởng tin đã đăng                                                                                     |
| Q24 | Migration `V20` chỉ thêm cột + set `submitted_at` cho NTD demo đã duyệt                                                     |
| Q25 | Viết **ADR 0007** + cập nhật `feature-map`, `GLOSSARY`, `system-guide`                                                      |
