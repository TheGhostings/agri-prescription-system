SET NAMES utf8mb4;
USE agri_prescription;

UPDATE sys_user SET real_name = '农户1' WHERE id = 1;
UPDATE sys_user SET real_name = '农技员1' WHERE id = 2;
UPDATE sys_user SET real_name = '管理员' WHERE id = 3;

UPDATE pest_rule
SET crop = '玉米',
    disease = '玉米大斑病',
    start_condition = '病叶率达到5%或病情指数达到12',
    agent_name = '吡唑醚菌酯',
    formulation = '25%悬浮剂',
    concentration = '1500倍液',
    dosage_per_mu = '30-40毫升/亩',
    application_window = '发病初期、晴暖无雨时段',
    precautions = '轮换用药，遵守安全间隔期【资料1】'
WHERE id = 1;

UPDATE pest_rule
SET crop = '玉米',
    disease = '玉米小斑病',
    start_condition = '病叶率达到6%或病情指数达到14',
    agent_name = '吡唑醚菌酯',
    formulation = '25%悬浮剂',
    concentration = '1500倍液',
    dosage_per_mu = '30-40毫升/亩',
    application_window = '发病初期、晴暖无雨时段',
    precautions = '轮换用药，遵守安全间隔期【资料2】'
WHERE id = 2;

UPDATE pest_rule
SET crop = '玉米',
    disease = '玉米锈病',
    start_condition = '病叶率达到4%或病情指数达到10',
    agent_name = '吡唑醚菌酯',
    formulation = '25%悬浮剂',
    concentration = '1500倍液',
    dosage_per_mu = '30-40毫升/亩',
    application_window = '发病初期、晴暖无雨时段',
    precautions = '轮换用药，遵守安全间隔期【资料3】'
WHERE id = 3;
