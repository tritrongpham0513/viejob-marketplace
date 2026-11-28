# Nha tuyen dung phai duyet ho so truoc khi duoc dang tin tuyen dung

Hoi so nhà tuyển dụng phải được quản trị viên duyệt trước khi được đăng tin tuyển dụng. Hồ sơ chưa được duyệt thì nhà tuyển dụng không đăng được tin mới.

**Ly do**:

1. **Chat luong**: tin tuyển dụng của doanh nghiệp chua kiem tra gay mot lan nua thi sinh vien phai ganh hai tang rui ro (tin gia + tin co nội dung vi pham).
2. **Uy tin**: dau "Da xac minh" chi co y nghia khi co nguoi thuong thuc kiem tra.
3. **Phap ly**: mot so nganh (du lich, an uong) can chung cu so doanh nghiep truoc khi tuyen.

**Quy trinh**:

- Nha tuyen dung luu ho so (khac logo) -> ho so duoc gui duyet, cac quan tri vien nhan thong bao.
- Quan tri vien vao `/admin/employers` -> duyet / tu choi (bat buoc co ly do) / thu hoi xac minh.
- Ho so duyet -> nha tuyen dung duoc dang tin. Cac tin dang cho duyet (PENDING_REVIEW) cua ho se duoc mo luon.
- Ho so bi tu choi -> nha tuyen dung sua va luu lai de gui duyet lai, ly do cu bi xoa.
- Xac minh bi thu hoi -> nha tuyen dung khong duoc dang tin moi, nhung tin dang chay van hien thi.

**Vong doi trang thai** (suy ra, khong them cot enum):

| Trang thai     | Dieu kien                                                                      |
| -------------- | ------------------------------------------------------------------------------ |
| Chua gui duyet | `submitted_at IS NULL`                                                         |
| Cho duyet      | `submitted_at IS NOT NULL AND is_verified = FALSE AND rejected_reason IS NULL` |
| Bi tu choi     | `is_verified = FALSE AND rejected_reason IS NOT NULL`                          |
| Da xac minh    | `is_verified = TRUE`                                                           |

**Diem chot**:

1. **Quy trinh duyet doanh nghiep chay truoc quy trinh duyet tin**. Tin dang sau khi nha tuyen dung duoc duyet VAN phai qua duyet noi dung tin (`PENDING_REVIEW`) nhu ADR 0003. Quy tac "tu mo" chi ap dung cho cac tin `PENDING_REVIEW` da ton tai tai thoi diem duyet ho so.
2. **Luu ho so = gui duyet**. Request chi doi logo (moi truong ho so khac null) khong kich hoat gui duyet - thay logo khong phai ly do de cho lai.
3. **Khong ro ri trang thai qua trinh noi bo ra API cong khai**. API cong khai `/api/v1/public/employers/{id}` khong tra ly do tu choi hay trang thai qua trinh. Chi API "ho so cua toi" moi tra.
4. **Chi chan tao tin moi**. Sua tin, doi trang thai tin, xem va tra loi don ung tuyen, danh gia deu khong bi chan - nha tuyen dung khong bi mat quyen quan ly tin da dang khi xac minh bi thu hoi.
5. **Moi thao tac duyet / tu choi / thu hoi deu ghi audit log** (`audit_logs`) de truy duoc khi nha tuyen dung khiếu nại.
