SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS qrrepair DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE qrrepair;

CREATE TABLE IF NOT EXISTS users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role          VARCHAR(10)  NOT NULL COMMENT 'ADMIN | USER | VIEWER | QR',
  qr_manage     BIT(1)       NOT NULL DEFAULT b'0' COMMENT 'Tự đặt theo role: 1 khi role = QR'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS andon_cause (
  cause_id   INT PRIMARY KEY,
  cause_name VARCHAR(50) NOT NULL,
  sort_order INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS andon_device (
  qr_name   VARCHAR(50) PRIMARY KEY,
  note      VARCHAR(200) NULL,
  is_active BIT(1) NOT NULL DEFAULT b'1'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS andon_asset (
  asset_code VARCHAR(50)  NOT NULL PRIMARY KEY,
  qr_name    VARCHAR(50)  NOT NULL,
  note       VARCHAR(200) NULL,
  is_active  BIT(1)       NOT NULL DEFAULT b'1',
  INDEX idx_asset_qr (qr_name),
  CONSTRAINT fk_asset_device FOREIGN KEY (qr_name) REFERENCES andon_device(qr_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS technician (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  emp_code   VARCHAR(30)  NOT NULL,
  full_name  VARCHAR(100) NOT NULL,
  department VARCHAR(100) NULL,
  job_title  VARCHAR(100) NULL,
  UNIQUE KEY uk_technician_emp_code (emp_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS repair_record (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  qr_name     VARCHAR(50)  NOT NULL,
  asset_code  VARCHAR(50)  NULL,
  cause_id    INT          NOT NULL,
  start_time  DATETIME(6)  NOT NULL,
  finish_time DATETIME(6)  NOT NULL,
  worker_name VARCHAR(100) NOT NULL,
  emp_code    VARCHAR(30)  NOT NULL,
  note        VARCHAR(500) NULL,
  fault_type VARCHAR(20) NULL,
  symptom VARCHAR(500) NULL,
  root_cause VARCHAR(500) NULL,
  action_type VARCHAR(20) NULL,
  result_status VARCHAR(20) NULL,
  helpers VARCHAR(300) NULL,
  accepted_by VARCHAR(100) NULL,
  prevention VARCHAR(500) NULL,
  machine_stopped BIT(1) NULL,
  machine_stop_min INT NULL,
  line_stopped BIT(1) NULL,
  line_stop_min INT NULL,
  wait_part_min INT NULL,
  affected_workers INT NULL,
  lost_output INT NULL,
  material_cost DECIMAL(14,2) NULL,
  labor_cost DECIMAL(14,2) NULL,
  outsource_cost DECIMAL(14,2) NULL,
  created_at  DATETIME(6)  NULL,
  updated_at  DATETIME(6)  NULL,
  INDEX idx_rr_start (start_time),
  INDEX idx_rr_asset (asset_code),
  CONSTRAINT fk_rr_device FOREIGN KEY (qr_name)  REFERENCES andon_device(qr_name),
  CONSTRAINT fk_rr_asset  FOREIGN KEY (asset_code) REFERENCES andon_asset(asset_code),
  CONSTRAINT fk_rr_cause  FOREIGN KEY (cause_id) REFERENCES andon_cause(cause_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO andon_cause (cause_id, cause_name, sort_order) VALUES
  (1,'Machine',1),(2,'Leader',2),(3,'Material',3),(4,'Quality',4),(5,'Technical',5);

CREATE TABLE IF NOT EXISTS repair_part (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  record_id BIGINT        NOT NULL,
  part_code VARCHAR(50)   NULL,
  part_name VARCHAR(100)  NOT NULL,
  quantity  DECIMAL(10,2) NOT NULL,
  INDEX idx_part_record (record_id),
  CONSTRAINT fk_part_record FOREIGN KEY (record_id) REFERENCES repair_record(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS repair_draft (
  token      VARCHAR(32) PRIMARY KEY,
  qr_name    VARCHAR(50) NOT NULL,
  asset_code VARCHAR(50) NULL,
  username   VARCHAR(50) NOT NULL,
  start_time DATETIME(6) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  INDEX idx_draft_user (username, qr_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS repair_photo (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  record_id   BIGINT       NULL,
  draft_token VARCHAR(32)  NULL,
  phase       VARCHAR(10)  NOT NULL COMMENT 'BEFORE | AFTER',
  file_name   VARCHAR(100) NOT NULL,
  created_at  DATETIME(6)  NOT NULL,
  INDEX idx_photo_record (record_id),
  INDEX idx_photo_draft (draft_token),
  CONSTRAINT fk_photo_record FOREIGN KEY (record_id) REFERENCES repair_record(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fault_type (
  code       VARCHAR(20) PRIMARY KEY,
  name_vi    VARCHAR(50) NOT NULL,
  name_en    VARCHAR(50) NULL,
  name_zh    VARCHAR(50) NULL,
  sort_order INT NOT NULL,
  active     TINYINT(1) NOT NULL DEFAULT 1,
  cause_id   INT NULL COMMENT 'bộ phận được gọi; NULL = dùng cho mọi bộ phận'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO fault_type (code, name_vi, name_en, name_zh, sort_order, active, cause_id) VALUES
  ('MECH','Cơ khí','Mechanical','机械',1,1,1),
  ('ELEC','Điện','Electrical','电气',2,1,1),
  ('PNEU','Khí nén','Pneumatic','气动',3,1,1),
  ('SOFT','Phần mềm','Software','软件',4,1,1),
  ('OTHER','Khác','Other','其他',200,1,NULL),
  ('Q_ADH','Hở keo','Adhesion','粘着',1,1,4),
  ('Q_CLEAN','Vệ sinh','Cleanliness','清潔度',2,1,4),
  ('Q_STITCH','May','Stitching','针车',3,1,4),
  ('Q_WRINKLE','Cộm/nhăn','Lumps / Wrinkles','起鼓/皱折',4,1,4),
  ('Q_ROUGH','Mài thô, quét keo','Roughing / Priming / Cementing','打粗/洗/擦胶',5,1,4),
  ('Q_SOLE','Lỗi đế','Sole unit','大底部件',6,1,4);


CREATE OR REPLACE VIEW v_repair AS
  SELECT r.id, r.qr_name, c.cause_name, r.start_time, r.finish_time,
         TIMESTAMPDIFF(MINUTE, r.start_time, r.finish_time) AS repair_minutes,
         r.worker_name, r.emp_code, r.note, r.asset_code,
         r.fault_type,
         (SELECT f.name_vi FROM fault_type f WHERE f.code = r.fault_type) AS fault_type_name,
         r.symptom, r.root_cause, r.action_type,
         CASE r.action_type WHEN 'ADJUST' THEN 'Điều chỉnh' WHEN 'REPLACE' THEN 'Thay thế' WHEN 'REPAIR' THEN 'Sửa chữa' WHEN 'OTHER' THEN 'Khác' END AS action_type_name,
         r.result_status,
         CASE r.result_status WHEN 'DONE' THEN 'Đã khắc phục' WHEN 'TEMP' THEN 'Khắc phục tạm' WHEN 'WAIT_PART' THEN 'Chờ linh kiện' END AS result_name,
         r.helpers, r.accepted_by, r.prevention,
         r.machine_stopped+0 AS machine_stopped, r.machine_stop_min, r.line_stopped+0 AS line_stopped, r.line_stop_min,
         r.wait_part_min, r.affected_workers, r.lost_output,
         ROUND(r.affected_workers * r.line_stop_min / 60, 2) AS lost_labor_hours,
         r.material_cost, r.labor_cost, r.outsource_cost,
         COALESCE(r.material_cost,0)+COALESCE(r.labor_cost,0)+COALESCE(r.outsource_cost,0) AS total_cost,
         (SELECT COUNT(*) FROM repair_photo p WHERE p.record_id = r.id AND p.phase = 'BEFORE') AS photos_before,
         (SELECT COUNT(*) FROM repair_photo p WHERE p.record_id = r.id AND p.phase = 'AFTER') AS photos_after
  FROM repair_record r JOIN andon_cause c ON c.cause_id = r.cause_id;

CREATE OR REPLACE VIEW v_repair_part AS
  SELECT p.id, p.record_id, r.qr_name, r.asset_code, r.start_time, p.part_code, p.part_name, p.quantity
  FROM repair_part p JOIN repair_record r ON r.id = p.record_id;

INSERT IGNORE INTO technician (emp_code, full_name, department, job_title) VALUES
  ('1803969', 'Phạm Thị Hà', '寧平廠品管部QA/QC課', 'Quản đốc'),
  ('2405213', 'Trần Thị Bích Phương', '寧平廠品管部QA/QC課', 'Nhóm trưởng'),
  ('2002237', 'Nguyễn Thị Thu Linh', '寧平廠品管部QA/QC課', 'Nhóm trưởng'),
  ('1601427', 'Nguyễn Thị Hợp', '寧平廠品管部QA/QC課', 'Quản đốc'),
  ('1700875', 'Nguyễn Thị Quy', '寧平廠品管部QA/QC課', 'Tổ trưởng'),
  ('1700949', 'Phạm Hồng Thắm', '寧平廠品管部QA/QC課', 'Tổ trưởng'),
  ('1601360', 'Vũ Văn Chiến', '寧平廠工務動力安裝組', 'Quản đốc'),
  ('2501200', 'Vũ Văn Thắng', '寧平廠工務動力安裝組', 'Chuyên viên'),
  ('2004046', 'Phạm Đức Tỵ', '寧平廠工務動力安裝組', 'Quản đốc'),
  ('1702707', 'Nguyễn Văn Nghĩa', '寧平廠工務動力安裝組', 'Chuyên viên'),
  ('1600497', 'Đỗ Quang Thành', '寧平廠工務動力安裝組', 'Tổ trưởng'),
  ('1704310', 'Hoàng Đình Thục', '寧平廠工務動力安裝組', 'Chuyên viên'),
  ('2003664', 'Phạm Quang Ân', '寧平廠工務動力安裝組', 'Chuyên viên'),
  ('1804142', 'Hoàng Thị Thương', '寧平廠務一部廠務技轉課', 'Nhóm trưởng'),
  ('1700343', 'Trần Thị Dung', '寧平廠務一部廠務技轉課', 'Nhóm trưởng'),
  ('2500429', 'Phạm Văn Công', '寧平廠務一部廠務技轉課', 'Kỹ thuật viên'),
  ('1801350', 'Lê Thị Tuyết', '寧平廠務一部', 'Xưởng trưởng'),
  ('1701368', 'Đinh Thị Phương Thúy', '寧平廠務一部', 'Phó xưởng trưởng');
