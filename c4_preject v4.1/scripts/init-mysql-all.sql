-- OmniTrust MySQL bootstrap (Win11)
-- Creates databases and core tables for local development.

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS alert_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS attack_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS policy_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ========================
-- alert_db
-- ========================
USE alert_db;

CREATE TABLE IF NOT EXISTS alerts (
  id                VARCHAR(36)   NOT NULL,
  level             VARCHAR(20)   NOT NULL,
  title             VARCHAR(255)  NOT NULL,
  message           TEXT          NOT NULL,
  source_ip         VARCHAR(64)   NULL,
  attack_type       VARCHAR(128)  NULL,
  confidence        DOUBLE        NULL,
  event_id          VARCHAR(128)  NULL,
  status            VARCHAR(20)   NOT NULL,
  aggregation_key   VARCHAR(255)  NULL,
  aggregation_count INT           NULL DEFAULT 1,
  notification_sent TINYINT(1)    NULL DEFAULT 0,
  ws_sent           TINYINT(1)    NULL DEFAULT 0,
  created_at        DATETIME      NULL,
  acknowledged_at   DATETIME      NULL,
  acknowledged_by   VARCHAR(128)  NULL,
  metadata          TEXT          NULL,
  PRIMARY KEY (id),
  KEY idx_alerts_level_created_at (level, created_at),
  KEY idx_alerts_status_created_at (status, created_at),
  KEY idx_alerts_aggregation_key_created_at (aggregation_key, created_at),
  KEY idx_alerts_event_id (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================
-- attack_db
-- ========================
USE attack_db;

CREATE TABLE IF NOT EXISTS attack_reports (
  id            VARCHAR(36)   NOT NULL,
  name          VARCHAR(255)  NOT NULL,
  type          VARCHAR(100)  NOT NULL,
  status        VARCHAR(30)   NOT NULL,
  start_time    DATETIME      NULL,
  end_time      DATETIME      NULL,
  total_count   INT           NULL,
  success_count INT           NULL,
  failed_count  INT           NULL,
  blocked_count INT           NULL,
  created_at    DATETIME      NULL,
  updated_at    DATETIME      NULL,
  PRIMARY KEY (id),
  KEY idx_attack_reports_status_start (status, start_time),
  KEY idx_attack_reports_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS attack_results (
  id            VARCHAR(36)   NOT NULL,
  report_id     VARCHAR(36)   NOT NULL,
  type          VARCHAR(100)  NOT NULL,
  target        VARCHAR(255)  NULL,
  payload       TEXT          NULL,
  success       TINYINT(1)    NULL,
  blocked       TINYINT(1)    NULL,
  response_time INT           NULL,
  timestamp     DATETIME      NULL,
  created_at    DATETIME      NULL,
  PRIMARY KEY (id),
  KEY idx_attack_results_report_timestamp (report_id, timestamp),
  CONSTRAINT fk_attack_results_report FOREIGN KEY (report_id) REFERENCES attack_reports(id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================
-- policy_db
-- ========================
USE policy_db;

CREATE TABLE IF NOT EXISTS policies (
  id          VARCHAR(36)   NOT NULL,
  name        VARCHAR(255)  NOT NULL,
  description VARCHAR(500)  NULL,
  type        VARCHAR(50)   NOT NULL,
  content     TEXT          NOT NULL,
  status      VARCHAR(30)   NOT NULL,
  version     INT           NOT NULL,
  priority    INT           NULL DEFAULT 100,
  created_by  VARCHAR(128)  NOT NULL,
  updated_by  VARCHAR(128)  NULL,
  created_at  DATETIME      NULL,
  updated_at  DATETIME      NULL,
  tags        TEXT          NULL,
  metadata    TEXT          NULL,
  PRIMARY KEY (id),
  KEY idx_policies_status_priority (status, priority),
  KEY idx_policies_type (type),
  KEY idx_policies_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS policy_versions (
  id            VARCHAR(36)   NOT NULL,
  policy_id     VARCHAR(36)   NOT NULL,
  version       INT           NOT NULL,
  content       TEXT          NOT NULL,
  change_reason VARCHAR(500)  NULL,
  changed_by    VARCHAR(128)  NOT NULL,
  created_at    DATETIME      NULL,
  checksum      VARCHAR(128)  NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_policy_versions_policy_version (policy_id, version),
  KEY idx_policy_versions_policy_created (policy_id, created_at),
  CONSTRAINT fk_policy_versions_policy FOREIGN KEY (policy_id) REFERENCES policies(id)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS audit_logs (
  id                VARCHAR(36)   NOT NULL,
  action            VARCHAR(50)   NOT NULL,
  policy_id         VARCHAR(36)   NULL,
  policy_name       VARCHAR(255)  NULL,
  user_id           VARCHAR(128)  NOT NULL,
  user_name         VARCHAR(128)  NULL,
  old_value         TEXT          NULL,
  new_value         TEXT          NULL,
  description       VARCHAR(500)  NULL,
  ip_address        VARCHAR(64)   NULL,
  user_agent        VARCHAR(500)  NULL,
  created_at        DATETIME      NULL,
  blockchain_tx_hash VARCHAR(255) NULL,
  blockchain_status VARCHAR(30)   NULL,
  PRIMARY KEY (id),
  KEY idx_audit_logs_policy_created (policy_id, created_at),
  KEY idx_audit_logs_user_created (user_id, created_at),
  KEY idx_audit_logs_action_created (action, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET FOREIGN_KEY_CHECKS = 1;
