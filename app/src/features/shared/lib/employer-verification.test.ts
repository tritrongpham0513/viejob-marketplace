import { describe, it, expect } from "vitest";
import {
  VERIFICATION_STATUS_LABELS,
  canPostJobs,
  deriveVerificationStatus,
  verificationHint,
} from "./employer-verification";

describe("employer-verification", () => {
  describe("deriveVerificationStatus", () => {
    it("suy ra APPROVED khi đã xác minh", () => {
      expect(
        deriveVerificationStatus({
          isVerified: true,
          submittedAt: "2026-01-01T10:00:00",
          rejectedReason: null,
        })
      ).toBe("APPROVED");
    });

    it("suy ra APPROVED kể cả khi còn lý do từ chối cũ (đã xác minh lại)", () => {
      expect(
        deriveVerificationStatus({
          isVerified: true,
          submittedAt: "2026-01-01T10:00:00",
          rejectedReason: "MST chưa khớp",
        })
      ).toBe("APPROVED");
    });

    it("suy ra REJECTED khi có lý do từ chối và chưa xác minh", () => {
      expect(
        deriveVerificationStatus({
          isVerified: false,
          submittedAt: "2026-01-01T10:00:00",
          rejectedReason: "MST chưa khớp",
        })
      ).toBe("REJECTED");
    });

    it("suy ra PENDING khi đã gửi duyệt và chưa có lý do từ chối", () => {
      expect(
        deriveVerificationStatus({
          isVerified: false,
          submittedAt: "2026-01-01T10:00:00",
          rejectedReason: null,
        })
      ).toBe("PENDING");
    });

    it("suy ra UNSUBMITTED khi chưa gửi duyệt", () => {
      expect(
        deriveVerificationStatus({
          isVerified: false,
          submittedAt: null,
          rejectedReason: null,
        })
      ).toBe("UNSUBMITTED");
    });

    it("coi lý do từ chối chỉ gồm khoảng trắng là không có lý do", () => {
      expect(
        deriveVerificationStatus({
          isVerified: false,
          submittedAt: "2026-01-01T10:00:00",
          rejectedReason: "   ",
        })
      ).toBe("PENDING");
    });

    it("thiếu submittedAt và rejectedReason -> UNSUBMITTED", () => {
      expect(deriveVerificationStatus({ isVerified: false })).toBe(
        "UNSUBMITTED"
      );
    });
  });

  describe("canPostJobs", () => {
    it("chỉ trạng thái APPROVED mới được đăng tin", () => {
      expect(canPostJobs("APPROVED")).toBe(true);
      expect(canPostJobs("PENDING")).toBe(false);
      expect(canPostJobs("REJECTED")).toBe(false);
      expect(canPostJobs("UNSUBMITTED")).toBe(false);
    });
  });

  describe("VERIFICATION_STATUS_LABELS", () => {
    it("có nhãn tiếng Việt cho cả 4 trạng thái", () => {
      expect(VERIFICATION_STATUS_LABELS.UNSUBMITTED).toBe("Chưa gửi duyệt");
      expect(VERIFICATION_STATUS_LABELS.PENDING).toBe("Chờ duyệt");
      expect(VERIFICATION_STATUS_LABELS.REJECTED).toBe("Bị từ chối");
      expect(VERIFICATION_STATUS_LABELS.APPROVED).toBe("Đã xác minh");
    });
  });

  describe("verificationHint", () => {
    it("không có gợi ý khi đã xác minh", () => {
      expect(verificationHint("APPROVED")).toBeNull();
    });

    it("có gợi ý cho các trạng thái chưa được duyệt", () => {
      expect(verificationHint("UNSUBMITTED")).toContain("lưu lại");
      expect(verificationHint("PENDING")).toContain("chờ quản trị viên");
      expect(verificationHint("REJECTED")).toContain("Sửa lại");
    });
  });
});
