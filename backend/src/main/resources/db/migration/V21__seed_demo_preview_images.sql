-- ---------------------------------------------------------------------
-- V21 — ẢNH PREVIEW CHO TIN TUYỂN DỤNG DEMO (V17)
--
-- Tự động gắn preview_image_url + metadata file_uploads (đã upload
-- sẵn lên Cloudflare R2 bucket viejob-public) khi Flyway chạy lúc
-- deploy (Render / production), không cần chạy script seed thủ công.
--
-- An toàn & idempotent:
--   - INSERT IGNORE bỏ qua nếu file_uploads đã có bản ghi từ demo_seed.
--   - Chỉ cập nhật job_posts khi preview_image_url IS NULL.
-- ---------------------------------------------------------------------

INSERT IGNORE INTO file_uploads (slug, owner_user_id, kind, storage_key, bucket, checksum, original_name, mime_type, size_bytes, created_at, deleted_at, blob_kept) VALUES
  ('demo-job-img-1002-00', 1002, 'JOB_IMAGE', 'seed/job-images/1002-00.webp', 'viejob-public', 'd80f5a0a297af1bc31506567c3412ab33133efc98e35e1d750d34115779e4256', 'image.webp', 'image/webp', 57220, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-01', 1102, 'JOB_IMAGE', 'seed/job-images/1102-01.webp', 'viejob-public', 'd2ca24e1471fb91e6a02a4952354ad3bc5a6a4e5e62054055136224735413fb1', 'image (1).webp', 'image/webp', 46576, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1104-02', 1104, 'JOB_IMAGE', 'seed/job-images/1104-02.webp', 'viejob-public', '5b647591cae76d33cfaa2e88e50b3c18a1791dcfb84f245a7abf423b38c324eb', 'image (2).webp', 'image/webp', 61330, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1107-03', 1107, 'JOB_IMAGE', 'seed/job-images/1107-03.webp', 'viejob-public', '15afec3470b9ba4f1963c7e5c44596a6a0bf8b6803be25ec204a853a067e2ac6', 'image (3).webp', 'image/webp', 55792, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-04', 1102, 'JOB_IMAGE', 'seed/job-images/1102-04.webp', 'viejob-public', '18b3152eb61761056bbeb96faad45a3ab1fcea17d68fc8caa8c16c51c0ff932b', 'image (4).webp', 'image/webp', 82340, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1103-05', 1103, 'JOB_IMAGE', 'seed/job-images/1103-05.webp', 'viejob-public', 'c1045764ae2a57767b358956646bce6a3fa40fdc7d17df36057751c06d4ee34e', 'image (5).webp', 'image/webp', 131774, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1107-06', 1107, 'JOB_IMAGE', 'seed/job-images/1107-06.webp', 'viejob-public', 'c2e8de7db3375c87eb827e335cf6abab62ac94f779855917fbaffe2d4a34fa56', 'image (6).webp', 'image/webp', 60268, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-07', 1100, 'JOB_IMAGE', 'seed/job-images/1100-07.webp', 'viejob-public', 'd0b0138ccde09de474dd23669c9693451fcf51f8780070eb81ed56574d1cca00', 'image (7).webp', 'image/webp', 69066, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-08', 1101, 'JOB_IMAGE', 'seed/job-images/1101-08.webp', 'viejob-public', '31c09dca752fed195fc7bc5177ddedee2faf7da23e2a9629864fd83b176c6f66', 'image (8).webp', 'image/webp', 111610, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-09', 1102, 'JOB_IMAGE', 'seed/job-images/1102-09.webp', 'viejob-public', '92b7db2ea5389e586ed2f17fa6f9acfd63c1703c6213bab009b31b592f6ef948', 'image (9).webp', 'image/webp', 65984, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-00', 1102, 'JOB_IMAGE', 'seed/job-images/1102-00.webp', 'viejob-public', 'd80f5a0a297af1bc31506567c3412ab33133efc98e35e1d750d34115779e4256', 'image.webp', 'image/webp', 57220, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1106-01', 1106, 'JOB_IMAGE', 'seed/job-images/1106-01.webp', 'viejob-public', 'd2ca24e1471fb91e6a02a4952354ad3bc5a6a4e5e62054055136224735413fb1', 'image (1).webp', 'image/webp', 46576, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1103-02', 1103, 'JOB_IMAGE', 'seed/job-images/1103-02.webp', 'viejob-public', '5b647591cae76d33cfaa2e88e50b3c18a1791dcfb84f245a7abf423b38c324eb', 'image (2).webp', 'image/webp', 61330, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1106-03', 1106, 'JOB_IMAGE', 'seed/job-images/1106-03.webp', 'viejob-public', '15afec3470b9ba4f1963c7e5c44596a6a0bf8b6803be25ec204a853a067e2ac6', 'image (3).webp', 'image/webp', 55792, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1103-04', 1103, 'JOB_IMAGE', 'seed/job-images/1103-04.webp', 'viejob-public', '18b3152eb61761056bbeb96faad45a3ab1fcea17d68fc8caa8c16c51c0ff932b', 'image (4).webp', 'image/webp', 82340, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1105-05', 1105, 'JOB_IMAGE', 'seed/job-images/1105-05.webp', 'viejob-public', 'c1045764ae2a57767b358956646bce6a3fa40fdc7d17df36057751c06d4ee34e', 'image (5).webp', 'image/webp', 131774, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-06', 1101, 'JOB_IMAGE', 'seed/job-images/1101-06.webp', 'viejob-public', 'c2e8de7db3375c87eb827e335cf6abab62ac94f779855917fbaffe2d4a34fa56', 'image (6).webp', 'image/webp', 60268, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-07', 1101, 'JOB_IMAGE', 'seed/job-images/1101-07.webp', 'viejob-public', 'd0b0138ccde09de474dd23669c9693451fcf51f8780070eb81ed56574d1cca00', 'image (7).webp', 'image/webp', 69066, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-08', 1102, 'JOB_IMAGE', 'seed/job-images/1102-08.webp', 'viejob-public', '31c09dca752fed195fc7bc5177ddedee2faf7da23e2a9629864fd83b176c6f66', 'image (8).webp', 'image/webp', 111610, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-09', 1100, 'JOB_IMAGE', 'seed/job-images/1100-09.webp', 'viejob-public', '92b7db2ea5389e586ed2f17fa6f9acfd63c1703c6213bab009b31b592f6ef948', 'image (9).webp', 'image/webp', 65984, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-00', 1100, 'JOB_IMAGE', 'seed/job-images/1100-00.webp', 'viejob-public', 'd80f5a0a297af1bc31506567c3412ab33133efc98e35e1d750d34115779e4256', 'image.webp', 'image/webp', 57220, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-01', 1100, 'JOB_IMAGE', 'seed/job-images/1100-01.webp', 'viejob-public', 'd2ca24e1471fb91e6a02a4952354ad3bc5a6a4e5e62054055136224735413fb1', 'image (1).webp', 'image/webp', 46576, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-02', 1100, 'JOB_IMAGE', 'seed/job-images/1100-02.webp', 'viejob-public', '5b647591cae76d33cfaa2e88e50b3c18a1791dcfb84f245a7abf423b38c324eb', 'image (2).webp', 'image/webp', 61330, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-03', 1101, 'JOB_IMAGE', 'seed/job-images/1101-03.webp', 'viejob-public', '15afec3470b9ba4f1963c7e5c44596a6a0bf8b6803be25ec204a853a067e2ac6', 'image (3).webp', 'image/webp', 55792, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-04', 1100, 'JOB_IMAGE', 'seed/job-images/1100-04.webp', 'viejob-public', '18b3152eb61761056bbeb96faad45a3ab1fcea17d68fc8caa8c16c51c0ff932b', 'image (4).webp', 'image/webp', 82340, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-05', 1101, 'JOB_IMAGE', 'seed/job-images/1101-05.webp', 'viejob-public', 'c1045764ae2a57767b358956646bce6a3fa40fdc7d17df36057751c06d4ee34e', 'image (5).webp', 'image/webp', 131774, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1002-06', 1002, 'JOB_IMAGE', 'seed/job-images/1002-06.webp', 'viejob-public', 'c2e8de7db3375c87eb827e335cf6abab62ac94f779855917fbaffe2d4a34fa56', 'image (6).webp', 'image/webp', 60268, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1002-07', 1002, 'JOB_IMAGE', 'seed/job-images/1002-07.webp', 'viejob-public', 'd0b0138ccde09de474dd23669c9693451fcf51f8780070eb81ed56574d1cca00', 'image (7).webp', 'image/webp', 69066, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-08', 1100, 'JOB_IMAGE', 'seed/job-images/1100-08.webp', 'viejob-public', '31c09dca752fed195fc7bc5177ddedee2faf7da23e2a9629864fd83b176c6f66', 'image (8).webp', 'image/webp', 111610, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1002-09', 1002, 'JOB_IMAGE', 'seed/job-images/1002-09.webp', 'viejob-public', '92b7db2ea5389e586ed2f17fa6f9acfd63c1703c6213bab009b31b592f6ef948', 'image (9).webp', 'image/webp', 65984, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-00', 1101, 'JOB_IMAGE', 'seed/job-images/1101-00.webp', 'viejob-public', 'd80f5a0a297af1bc31506567c3412ab33133efc98e35e1d750d34115779e4256', 'image.webp', 'image/webp', 57220, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1002-01', 1002, 'JOB_IMAGE', 'seed/job-images/1002-01.webp', 'viejob-public', 'd2ca24e1471fb91e6a02a4952354ad3bc5a6a4e5e62054055136224735413fb1', 'image (1).webp', 'image/webp', 46576, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-03', 1100, 'JOB_IMAGE', 'seed/job-images/1100-03.webp', 'viejob-public', '15afec3470b9ba4f1963c7e5c44596a6a0bf8b6803be25ec204a853a067e2ac6', 'image (3).webp', 'image/webp', 55792, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-04', 1101, 'JOB_IMAGE', 'seed/job-images/1101-04.webp', 'viejob-public', '18b3152eb61761056bbeb96faad45a3ab1fcea17d68fc8caa8c16c51c0ff932b', 'image (4).webp', 'image/webp', 82340, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1002-05', 1002, 'JOB_IMAGE', 'seed/job-images/1002-05.webp', 'viejob-public', 'c1045764ae2a57767b358956646bce6a3fa40fdc7d17df36057751c06d4ee34e', 'image (5).webp', 'image/webp', 131774, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1101-02', 1101, 'JOB_IMAGE', 'seed/job-images/1101-02.webp', 'viejob-public', '5b647591cae76d33cfaa2e88e50b3c18a1791dcfb84f245a7abf423b38c324eb', 'image (2).webp', 'image/webp', 61330, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1103-03', 1103, 'JOB_IMAGE', 'seed/job-images/1103-03.webp', 'viejob-public', '15afec3470b9ba4f1963c7e5c44596a6a0bf8b6803be25ec204a853a067e2ac6', 'image (3).webp', 'image/webp', 55792, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1105-04', 1105, 'JOB_IMAGE', 'seed/job-images/1105-04.webp', 'viejob-public', '18b3152eb61761056bbeb96faad45a3ab1fcea17d68fc8caa8c16c51c0ff932b', 'image (4).webp', 'image/webp', 82340, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1106-05', 1106, 'JOB_IMAGE', 'seed/job-images/1106-05.webp', 'viejob-public', 'c1045764ae2a57767b358956646bce6a3fa40fdc7d17df36057751c06d4ee34e', 'image (5).webp', 'image/webp', 131774, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1100-06', 1100, 'JOB_IMAGE', 'seed/job-images/1100-06.webp', 'viejob-public', 'c2e8de7db3375c87eb827e335cf6abab62ac94f779855917fbaffe2d4a34fa56', 'image (6).webp', 'image/webp', 60268, '2026-10-01 09:00:00', NULL, 0),
  ('demo-job-img-1102-07', 1102, 'JOB_IMAGE', 'seed/job-images/1102-07.webp', 'viejob-public', 'd0b0138ccde09de474dd23669c9693451fcf51f8780070eb81ed56574d1cca00', 'image (7).webp', 'image/webp', 69066, '2026-10-01 09:00:00', NULL, 0);

UPDATE job_posts
SET preview_image_url = CASE id
  WHEN 1001 THEN '/api/v1/files/demo-job-img-1002-00'
  WHEN 1002 THEN '/api/v1/files/demo-job-img-1102-01'
  WHEN 1003 THEN '/api/v1/files/demo-job-img-1104-02'
  WHEN 1004 THEN '/api/v1/files/demo-job-img-1107-03'
  WHEN 1005 THEN '/api/v1/files/demo-job-img-1102-04'
  WHEN 1006 THEN '/api/v1/files/demo-job-img-1103-05'
  WHEN 1007 THEN '/api/v1/files/demo-job-img-1107-06'
  WHEN 1008 THEN '/api/v1/files/demo-job-img-1100-07'
  WHEN 1009 THEN '/api/v1/files/demo-job-img-1101-08'
  WHEN 1010 THEN '/api/v1/files/demo-job-img-1102-09'
  WHEN 1011 THEN '/api/v1/files/demo-job-img-1102-00'
  WHEN 1012 THEN '/api/v1/files/demo-job-img-1106-01'
  WHEN 1013 THEN '/api/v1/files/demo-job-img-1103-02'
  WHEN 1014 THEN '/api/v1/files/demo-job-img-1106-03'
  WHEN 1015 THEN '/api/v1/files/demo-job-img-1103-04'
  WHEN 1016 THEN '/api/v1/files/demo-job-img-1105-05'
  WHEN 1017 THEN '/api/v1/files/demo-job-img-1101-06'
  WHEN 1018 THEN '/api/v1/files/demo-job-img-1101-07'
  WHEN 1019 THEN '/api/v1/files/demo-job-img-1102-08'
  WHEN 1020 THEN '/api/v1/files/demo-job-img-1100-09'
  WHEN 1021 THEN '/api/v1/files/demo-job-img-1100-00'
  WHEN 1022 THEN '/api/v1/files/demo-job-img-1100-01'
  WHEN 1023 THEN '/api/v1/files/demo-job-img-1100-02'
  WHEN 1024 THEN '/api/v1/files/demo-job-img-1101-03'
  WHEN 1025 THEN '/api/v1/files/demo-job-img-1100-04'
  WHEN 1026 THEN '/api/v1/files/demo-job-img-1101-05'
  WHEN 1027 THEN '/api/v1/files/demo-job-img-1002-06'
  WHEN 1028 THEN '/api/v1/files/demo-job-img-1002-07'
  WHEN 1029 THEN '/api/v1/files/demo-job-img-1100-08'
  WHEN 1030 THEN '/api/v1/files/demo-job-img-1002-09'
  WHEN 1031 THEN '/api/v1/files/demo-job-img-1101-00'
  WHEN 1032 THEN '/api/v1/files/demo-job-img-1002-01'
  WHEN 1033 THEN '/api/v1/files/demo-job-img-1100-02'
  WHEN 1034 THEN '/api/v1/files/demo-job-img-1100-03'
  WHEN 1035 THEN '/api/v1/files/demo-job-img-1101-04'
  WHEN 1036 THEN '/api/v1/files/demo-job-img-1002-05'
  WHEN 1037 THEN '/api/v1/files/demo-job-img-1101-06'
  WHEN 1038 THEN '/api/v1/files/demo-job-img-1100-07'
  WHEN 1039 THEN '/api/v1/files/demo-job-img-1100-08'
  WHEN 1040 THEN '/api/v1/files/demo-job-img-1002-09'
  WHEN 1041 THEN '/api/v1/files/demo-job-img-1100-00'
  WHEN 1042 THEN '/api/v1/files/demo-job-img-1100-01'
  WHEN 1043 THEN '/api/v1/files/demo-job-img-1101-02'
  WHEN 1044 THEN '/api/v1/files/demo-job-img-1103-03'
  WHEN 1045 THEN '/api/v1/files/demo-job-img-1105-04'
  WHEN 1046 THEN '/api/v1/files/demo-job-img-1106-05'
  WHEN 1047 THEN '/api/v1/files/demo-job-img-1100-06'
  WHEN 1048 THEN '/api/v1/files/demo-job-img-1102-07'
  ELSE preview_image_url
END
WHERE id IN (1001, 1002, 1003, 1004, 1005, 1006, 1007, 1008, 1009, 1010, 1011, 1012, 1013, 1014, 1015, 1016, 1017, 1018, 1019, 1020, 1021, 1022, 1023, 1024, 1025, 1026, 1027, 1028, 1029, 1030, 1031, 1032, 1033, 1034, 1035, 1036, 1037, 1038, 1039, 1040, 1041, 1042, 1043, 1044, 1045, 1046, 1047, 1048)
  AND slug LIKE 'demo-job-%'
  AND preview_image_url IS NULL;
