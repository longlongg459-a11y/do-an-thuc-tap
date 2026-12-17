-- Hệ thống Quản lý Hồ sơ Số hóa TDS - MySQL Schema (Chương 3 - Mục 3.2.3)
CREATE DATABASE IF NOT EXISTS tds_digitization CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tds_digitization;

-- a. Bảng users (Người dùng & Tài khoản)
CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(150) NOT NULL,
  email VARCHAR(120) NOT NULL,
  role ENUM('STAFF', 'MANAGER', 'ADMIN') NOT NULL DEFAULT 'STAFF',
  status ENUM('ACTIVE', 'LOCKED') NOT NULL DEFAULT 'ACTIVE',
  department VARCHAR(150) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- b. Bảng categories (Danh mục lưu trữ & Vị trí kho)
CREATE TABLE IF NOT EXISTS categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  prefix VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(150) NOT NULL,
  shelf_location VARCHAR(200) NOT NULL,
  description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- c. Bảng records (Hồ sơ, sổ sách số hóa)
CREATE TABLE IF NOT EXISTS records (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(50) NOT NULL UNIQUE,
  name VARCHAR(255) NOT NULL,
  category_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  digitized_date DATE NOT NULL,
  status VARCHAR(50) NOT NULL DEFAULT 'Đang xử lý',
  note TEXT,
  review_note TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_records_category FOREIGN KEY (category_id) REFERENCES categories(id),
  CONSTRAINT fk_records_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- d. Bảng digitized_files (Tệp tài liệu điện tử / Bản Scan)
CREATE TABLE IF NOT EXISTS digitized_files (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  record_id BIGINT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  file_path VARCHAR(500) NOT NULL,
  file_size VARCHAR(30) NOT NULL,
  resolution_dpi VARCHAR(20) NOT NULL,
  page_count INT NOT NULL DEFAULT 1,
  original_condition VARCHAR(100) NOT NULL,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_files_record FOREIGN KEY (record_id) REFERENCES records(id) ON DELETE CASCADE
);

-- e. Bảng reports (Báo cáo thống kê tiến độ)
CREATE TABLE IF NOT EXISTS reports (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_code VARCHAR(50) NOT NULL UNIQUE,
  title VARCHAR(255) NOT NULL,
  created_by BIGINT NOT NULL,
  total_records INT NOT NULL DEFAULT 0,
  approved_records INT NOT NULL DEFAULT 0,
  total_pages INT NOT NULL DEFAULT 0,
  exported_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_reports_user FOREIGN KEY (created_by) REFERENCES users(id)
);

-- Cấu hình quy chuẩn lưu trữ (UC Quản lý lưu trữ - Quản lý)
CREATE TABLE IF NOT EXISTS storage_settings (
  id BIGINT PRIMARY KEY,
  code_pattern VARCHAR(100) NOT NULL DEFAULT 'HS-{PREFIX}-{YEAR}-{SEQ}',
  min_dpi INT NOT NULL DEFAULT 300,
  allowed_formats VARCHAR(120) NOT NULL DEFAULT 'PDF, JPG, PNG, TIFF',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
