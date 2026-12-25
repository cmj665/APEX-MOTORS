-- =============================================================
-- APEX MOTORS 豪华超跑商城 - 04 分类种子数据
-- 来源：PRD §4.3 两级商品分类（固定两级，BR-02）
-- 一级分类 6 个（id 1~6），每级 4 个二级分类（id 7~30）
-- 执行顺序：01 → 02 → 03 → 04
-- =============================================================

SET NAMES utf8mb4;
USE apex_motors;

START TRANSACTION;

-- 一级分类（parent_id = 0, level = 1）
INSERT INTO category (id, code, name, parent_id, level, sort_order) VALUES
(1, 'SUPERCARS',  '超级跑车',   0, 1, 1),
(2, 'HYPERCARS',  '顶级超跑',   0, 1, 2),
(3, 'PERFORMANCE','高性能汽车', 0, 1, 3),
(4, 'LUXURY',     '豪华座驾',   0, 1, 4),
(5, 'CLASSICS',   '经典收藏',   0, 1, 5),
(6, 'ACCESSORIES','精品配件',   0, 1, 6)
ON DUPLICATE KEY UPDATE id = category.id;

-- 二级分类（level = 2）
INSERT INTO category (id, code, name, parent_id, level, sort_order) VALUES
-- 超级跑车
(7,  'SUPERCARS_CLASSIC',      '经典超跑',     1, 2, 1),
(8,  'SUPERCARS_MODERN',       '现代超跑',     1, 2, 2),
(9,  'SUPERCARS_HYBRID',       '混动超跑',     1, 2, 3),
(10, 'SUPERCARS_EV',           '纯电超跑',     1, 2, 4),
-- 顶级超跑
(11, 'HYPERCARS_LIMITED',      '限量超跑',     2, 2, 1),
(12, 'HYPERCARS_FLAGSHIP',     '旗舰超跑',     2, 2, 2),
(13, 'HYPERCARS_TRACK',        '赛道专属',     2, 2, 3),
(14, 'HYPERCARS_CUSTOM',       '定制收藏',     2, 2, 4),
-- 高性能汽车
(15, 'PERFORMANCE_SEDAN',      '高性能轿车',   3, 2, 1),
(16, 'PERFORMANCE_SUV',        '高性能SUV',    3, 2, 2),
(17, 'PERFORMANCE_MPV',        '高性能MPV',    3, 2, 3),
(18, 'PERFORMANCE_TRACK',      '赛道取向版本', 3, 2, 4),
-- 豪华座驾
(19, 'LUXURY_SEDAN',           '豪华轿车',     4, 2, 1),
(20, 'LUXURY_GT',              '豪华GT跑车',   4, 2, 2),
(21, 'LUXURY_SUV',             '豪华SUV',      4, 2, 3),
(22, 'LUXURY_LIMO',            '加长定制',     4, 2, 4),
-- 经典收藏
(23, 'CLASSICS_OLD',           '经典老爷车',   5, 2, 1),
(24, 'CLASSICS_SPORTS',        '经典跑车',     5, 2, 2),
(25, 'CLASSICS_COMMEMORATIVE', '限量纪念车型', 5, 2, 3),
(26, 'CLASSICS_VINTAGE',       '古董车',       5, 2, 4),
-- 精品配件
(27, 'ACCESSORIES_WHEELS',     '轮毂与轮胎',   6, 2, 1),
(28, 'ACCESSORIES_CARBON',     '碳纤维套件',   6, 2, 2),
(29, 'ACCESSORIES_INTERIOR',   '内饰与座椅',   6, 2, 3),
(30, 'ACCESSORIES_BOUTIQUE',   '汽车精品周边', 6, 2, 4)
ON DUPLICATE KEY UPDATE id = category.id;
COMMIT;
