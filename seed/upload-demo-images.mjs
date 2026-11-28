#!/usr/bin/env node
/**
 * Upload 10 ảnh preview trong `.agents/hinh-anh-viejob/` lên Cloudflare R2
 * cho các tin tuyển dụng demo trong `seed/demo_seed.sql`.
 *
 * Cách chạy:
 *   node seed/upload-demo-images.mjs
 *
 * Script tự đọc R2_ENDPOINT, R2_ACCESS_KEY, R2_SECRET_KEY, R2_BUCKET_PUBLIC
 * từ `.env` (hoặc `backend/.env` / biến môi trường).
 *
 * Vì `file_uploads.storage_key` có ràng buộc UNIQUE và mỗi file thuộc về
 * đúng `owner_user_id` của nhà tuyển dụng sở hữu tin, script sẽ upload
 * theo từng cặp (employer_id, img_idx) duy nhất có mặt trong `demo_seed.sql`
 * với key `seed/job-images/<employer_id>-<img_idx>.webp`.
 */

import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname, "..");
const IMAGES_DIR = path.join(ROOT_DIR, ".agents", "hinh-anh-viejob");
const SEED_SQL_PATH = path.join(ROOT_DIR, "seed", "demo_seed.sql");

const IMAGE_FILES = [
  "image.webp",
  "image (1).webp",
  "image (2).webp",
  "image (3).webp",
  "image (4).webp",
  "image (5).webp",
  "image (6).webp",
  "image (7).webp",
  "image (8).webp",
  "image (9).webp",
];

function loadEnvFile(filePath) {
  if (!fs.existsSync(filePath)) return;
  const content = fs.readFileSync(filePath, "utf8");
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;
    const eqIdx = line.indexOf("=");
    if (eqIdx === -1) continue;
    const key = line.slice(0, eqIdx).trim();
    let val = line.slice(eqIdx + 1).trim();
    if (
      (val.startsWith('"') && val.endsWith('"')) ||
      (val.startsWith("'") && val.endsWith("'"))
    ) {
      val = val.slice(1, -1);
    }
    if (!process.env[key]) {
      process.env[key] = val;
    }
  }
}

function sha256Hex(data) {
  return crypto.createHash("sha256").update(data).digest("hex");
}

function hmac(key, data) {
  return crypto.createHmac("sha256", key).update(data).digest();
}

function getSigningKey(secretKey, dateStamp, region, service) {
  const kDate = hmac(`AWS4${secretKey}`, dateStamp);
  const kRegion = hmac(kDate, region);
  const kService = hmac(kRegion, service);
  return hmac(kService, "aws4_request");
}

async function putObjectR2({ endpoint, accessKey, secretKey, bucket, key, body, contentType }) {
  const cleanEndpoint = endpoint.replace(/\/+$/, "");
  const url = new URL(`${cleanEndpoint}/${bucket}/${key}`);

  const now = new Date();
  const amzDate = now.toISOString().replace(/[:-]|\.\d{3}/g, "");
  const dateStamp = amzDate.slice(0, 8);
  const region = "auto";
  const service = "s3";

  const payloadHash = sha256Hex(body);
  const canonicalUri = url.pathname;
  const signedHeaders = "content-type;host;x-amz-content-sha256;x-amz-date";
  const canonicalHeaders =
    `content-type:${contentType}\n` +
    `host:${url.host}\n` +
    `x-amz-content-sha256:${payloadHash}\n` +
    `x-amz-date:${amzDate}\n`;

  const canonicalRequest = [
    "PUT",
    canonicalUri,
    "",
    canonicalHeaders,
    signedHeaders,
    payloadHash,
  ].join("\n");

  const credentialScope = `${dateStamp}/${region}/${service}/aws4_request`;
  const stringToSign = [
    "AWS4-HMAC-SHA256",
    amzDate,
    credentialScope,
    sha256Hex(canonicalRequest),
  ].join("\n");

  const signingKey = getSigningKey(secretKey, dateStamp, region, service);
  const signature = crypto
    .createHmac("sha256", signingKey)
    .update(stringToSign)
    .digest("hex");

  const authorization =
    `AWS4-HMAC-SHA256 Credential=${accessKey}/${credentialScope}, ` +
    `SignedHeaders=${signedHeaders}, Signature=${signature}`;

  const res = await fetch(url.toString(), {
    method: "PUT",
    headers: {
      "content-type": contentType,
      "x-amz-content-sha256": payloadHash,
      "x-amz-date": amzDate,
      Authorization: authorization,
    },
    body,
  });

  if (!res.ok) {
    const errText = await res.text().catch(() => "");
    throw new Error(`R2 PUT failed (${res.status} ${res.statusText}) for ${key}: ${errText}`);
  }
}

function extractDemoJobEmployers(sqlText) {
  const matches = [...sqlText.matchAll(/^\s*\((\d+),\s*'(demo-job-\d+)',\s*(\d+),/gm)];
  if (matches.length === 0) {
    throw new Error("Không tìm thấy dòng job_posts nào trong seed/demo_seed.sql");
  }
  return matches.map((m) => ({
    jobId: Number(m[1]),
    slug: m[2],
    employerId: Number(m[3]),
  }));
}

async function main() {
  loadEnvFile(path.join(ROOT_DIR, ".env"));
  loadEnvFile(path.join(ROOT_DIR, "backend", ".env"));

  const endpoint = process.env.R2_ENDPOINT;
  const accessKey = process.env.R2_ACCESS_KEY;
  const secretKey = process.env.R2_SECRET_KEY;
  const bucket = process.env.R2_BUCKET_PUBLIC || "viejob-public";

  if (!endpoint || !accessKey || !secretKey) {
    console.error("Thiếu R2_ENDPOINT, R2_ACCESS_KEY hoặc R2_SECRET_KEY trong .env");
    process.exit(1);
  }

  const images = IMAGE_FILES.map((fileName, idx) => {
    const fullPath = path.join(IMAGES_DIR, fileName);
    if (!fs.existsSync(fullPath)) {
      throw new Error(`Không tìm thấy ảnh: ${fullPath}`);
    }
    const buffer = fs.readFileSync(fullPath);
    return {
      idx,
      fileName,
      buffer,
      sizeBytes: buffer.length,
      checksum: sha256Hex(buffer),
    };
  });

  const sqlText = fs.readFileSync(SEED_SQL_PATH, "utf8");
  const jobs = extractDemoJobEmployers(sqlText);

  const uniqueUploads = new Map();
  for (const job of jobs) {
    const imgIdx = (job.jobId - 1001) % images.length;
    const key = `${job.employerId}-${String(imgIdx).padStart(2, "0")}`;
    if (!uniqueUploads.has(key)) {
      uniqueUploads.set(key, {
        employerId: job.employerId,
        imgIdx,
        slug: `demo-job-img-${key}`,
        storageKey: `seed/job-images/${key}.webp`,
        image: images[imgIdx],
      });
    }
  }

  console.log(`→ Chuẩn bị upload ${uniqueUploads.size} object lên bucket '${bucket}'...`);

  let count = 0;
  for (const item of uniqueUploads.values()) {
    await putObjectR2({
      endpoint,
      accessKey,
      secretKey,
      bucket,
      key: item.storageKey,
      body: item.image.buffer,
      contentType: "image/webp",
    });
    count++;
    console.log(`  [${count}/${uniqueUploads.size}] ✓ ${item.storageKey} (${item.image.sizeBytes} bytes)`);
  }

  console.log(`✓ Hoàn tất upload ${count} ảnh lên R2!`);
}

main().catch((err) => {
  console.error("✗ Lỗi:", err.message);
  process.exit(1);
});
