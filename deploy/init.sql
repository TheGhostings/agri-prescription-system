CREATE DATABASE IF NOT EXISTS agri_prescription
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE agri_prescription;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(256) NOT NULL,
  real_name VARCHAR(64),
  role_code VARCHAR(32) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB COMMENT='用户表';

CREATE TABLE IF NOT EXISTS kb_document (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  doc_no VARCHAR(32),
  title VARCHAR(200) NOT NULL,
  crop VARCHAR(64) NOT NULL,
  disease VARCHAR(64),
  source_name VARCHAR(200),
  source_url VARCHAR(512),
  source_level VARCHAR(16),
  key_threshold TEXT,
  content TEXT NOT NULL,
  status TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB COMMENT='知识文档';

CREATE TABLE IF NOT EXISTS kb_chunk (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  document_id BIGINT NOT NULL,
  chunk_no INT NOT NULL,
  content TEXT NOT NULL,
  embedding_id VARCHAR(128),
  source_label VARCHAR(64),
  document_title VARCHAR(200),
  crop VARCHAR(64),
  disease VARCHAR(64)
) ENGINE=InnoDB COMMENT='知识切片';

CREATE TABLE IF NOT EXISTS pest_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  crop VARCHAR(64) NOT NULL,
  disease VARCHAR(64) NOT NULL,
  min_leaf_rate DECIMAL(6,2),
  min_disease_index DECIMAL(6,2),
  risk_level VARCHAR(16),
  action VARCHAR(32),
  start_condition VARCHAR(255),
  agent_name VARCHAR(128),
  formulation VARCHAR(64),
  concentration VARCHAR(64),
  dosage_per_mu VARCHAR(64),
  application_window VARCHAR(128),
  precautions TEXT,
  document_id BIGINT
) ENGINE=InnoDB COMMENT='防治阈值规则';

CREATE TABLE IF NOT EXISTS symptom_session (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  crop VARCHAR(64),
  disease_guess VARCHAR(64),
  symptom_text TEXT,
  image_urls TEXT,
  leaf_rate DECIMAL(6,2),
  disease_index DECIMAL(6,2),
  input_type VARCHAR(16),
  create_time VARCHAR(32)
) ENGINE=InnoDB COMMENT='症状会话';

CREATE TABLE IF NOT EXISTS prescription (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  disease_name VARCHAR(64) NOT NULL,
  start_condition VARCHAR(255) NOT NULL,
  agent_name VARCHAR(128) NOT NULL,
  formulation VARCHAR(64) NOT NULL,
  concentration VARCHAR(64) NOT NULL,
  dosage_per_mu VARCHAR(64) NOT NULL,
  application_window VARCHAR(128) NOT NULL,
  precautions TEXT NOT NULL,
  rag_refs TEXT NOT NULL,
  rule_hit TEXT NOT NULL,
  status VARCHAR(16) NOT NULL,
  reviewer_id BIGINT,
  reviewer_note VARCHAR(500),
  create_time VARCHAR(32)
) ENGINE=InnoDB COMMENT='处方主表';

CREATE TABLE IF NOT EXISTS consultation_trace (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trace_id VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  session_id BIGINT,
  request_payload TEXT,
  response_payload TEXT,
  rule_hit TEXT,
  result_status VARCHAR(16),
  degraded TINYINT NOT NULL DEFAULT 0,
  degrade_reason VARCHAR(255),
  create_time VARCHAR(32)
) ENGINE=InnoDB COMMENT='问诊留痕';

CREATE TABLE IF NOT EXISTS expert_appointment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  expert_name VARCHAR(64),
  appointment_time VARCHAR(32),
  topic VARCHAR(255),
  calendar_trace VARCHAR(512),
  status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
  create_time VARCHAR(32)
) ENGINE=InnoDB COMMENT='专家预约';

CREATE TABLE IF NOT EXISTS audit_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  trace_id VARCHAR(64),
  operator_id BIGINT,
  operation VARCHAR(64),
  detail TEXT,
  create_time VARCHAR(32)
) ENGINE=InnoDB COMMENT='审计日志';

INSERT IGNORE INTO sys_user(id, username, password_hash, real_name, role_code, status) VALUES
(1,'farmer','ZGVtby1zYWx0LWZhcm1lcjE=:tsIkOYVeOW/HiQ0wLXVyrZfFljG21StRspqwbBTj2Gw=','农户1','FARMER',1),
(2,'agronomist','ZGVtby1zYWx0LWFncm9ub20=:xin24iiY+7PaC9ZG06Sw/3IuFGHX+zNMqw8v9VjKlrs=','农技员1','AGRONOMIST',1),
(3,'admin','ZGVtby1zYWx0LWFkbWluMDE=:6+Qk0kelgO2Wid9AcUSw8GY24PmU9X9ZvRRk3IYu7+8=','管理员','ADMIN',1);

INSERT IGNORE INTO pest_rule(id, crop, disease, min_leaf_rate, min_disease_index, risk_level, action, start_condition, agent_name, formulation, concentration, dosage_per_mu, application_window, precautions, document_id) VALUES
(1,'玉米','玉米大斑病',5,12,'MEDIUM','PRESCRIBE','病叶率达到5%或病情指数达到12','吡唑醚菌酯','25%悬浮剂','1500倍液','30-40毫升/亩','发病初期、晴暖无雨时段','轮换用药，遵守安全间隔期【资料1】',1),
(2,'玉米','玉米小斑病',6,14,'MEDIUM','PRESCRIBE','病叶率达到6%或病情指数达到14','吡唑醚菌酯','25%悬浮剂','1500倍液','30-40毫升/亩','发病初期、晴暖无雨时段','轮换用药，遵守安全间隔期【资料2】',2),
(3,'玉米','玉米锈病',4,10,'MEDIUM','PRESCRIBE','病叶率达到4%或病情指数达到10','吡唑醚菌酯','25%悬浮剂','1500倍液','30-40毫升/亩','发病初期、晴暖无雨时段','轮换用药，遵守安全间隔期【资料3】',3);
