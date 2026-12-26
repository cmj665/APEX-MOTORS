-- =============================================================
-- APEX MOTORS 豪华超跑商城 - 01 创建数据库
-- 版本：V1.0（Phase 0.5 重设计）
-- 执行方式（显式执行，应用启动不会自动执行本脚本，PRD §3.4）：
--   mysql -u <用户名> -p < 01_create_database.sql
-- =============================================================

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS apex_motors
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE apex_motors;

-- =============================================================
-- APEX MOTORS 豪华超跑商城 - 02 建表
-- 版本：V1.0（Phase 0.5 重设计，13 张表）
-- 设计说明见 docs/database/DATABASE_DESIGN.md 与 TABLE_DICTIONARY.md
-- 仅创建缺失表。已有库须先核对结构。
SET NAMES utf8mb4;
USE apex_motors;

-- ---------------------------------------------------------------
-- 1. 用户表
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(50)     NOT NULL                COMMENT '登录名',
  password_hash VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码哈希（不存明文，NFR-03）',
  display_name  VARCHAR(50)     DEFAULT NULL            COMMENT '显示昵称',
  role          VARCHAR(20)     NOT NULL DEFAULT 'CUSTOMER' COMMENT '角色：CUSTOMER/ADMIN',
  status        VARCHAR(20)     NOT NULL DEFAULT 'ENABLED'  COMMENT '账号状态：ENABLED/DISABLED',
  phone         VARCHAR(20)     DEFAULT NULL            COMMENT '手机号',
  email         VARCHAR(100)    DEFAULT NULL            COMMENT '邮箱',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- ---------------------------------------------------------------
-- 2. 品牌表（品牌与分类是独立维度，BR-02）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS brand (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code         VARCHAR(30)     NOT NULL                COMMENT '品牌编码（英文小写）',
  country VARCHAR(50) NULL,
  name         VARCHAR(50)     NOT NULL                COMMENT '品牌中文名',
  name_en      VARCHAR(50)     DEFAULT NULL            COMMENT '品牌英文名',
  official_url VARCHAR(255)    DEFAULT NULL            COMMENT '官方网站（资料来源追踪）',
  logo_path    VARCHAR(255)    DEFAULT NULL            COMMENT '品牌标识图片路径（静态资源相对路径）',
  description  VARCHAR(1000)   DEFAULT NULL            COMMENT '品牌介绍（基于官方资料改写）',
  sort_order   INT             NOT NULL DEFAULT 0      COMMENT '展示排序',
  status       VARCHAR(20)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED/DISABLED（停用即前台隐藏）',
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                               ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='品牌表';

-- ---------------------------------------------------------------
-- 3. 两级分类表（parent_id=0 表示一级分类，BR-02）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS category (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code       VARCHAR(40)     NOT NULL                COMMENT '分类编码',
  name       VARCHAR(50)     NOT NULL                COMMENT '分类名称',
  parent_id  BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '0=一级分类；否则为父分类 id',
  level      TINYINT         NOT NULL                COMMENT '层级：1=一级，2=二级（服务端推导并校验）',
  status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  sort_order INT             NOT NULL DEFAULT 0      COMMENT '展示排序',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                             ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code),
  UNIQUE KEY uk_parent_name (parent_id, name),
  KEY idx_parent_id (parent_id),
  CONSTRAINT chk_category_level CHECK (level IN (1, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类表（固定两级）';

-- ---------------------------------------------------------------
-- 4. 汽车车型表（通用性能字段；异构扩展规格在 car_spec 表）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS car (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  sku                VARCHAR(40)     NOT NULL                COMMENT '商品编号（唯一）',
  brand_id           BIGINT UNSIGNED NOT NULL                COMMENT '品牌 id → brand.id',
  category_id        BIGINT UNSIGNED NOT NULL                COMMENT '二级分类 id → category.id（必须二级）',
  name               VARCHAR(100)    NOT NULL                COMMENT '车型名称（如 SF90 Stradale）',
  series             VARCHAR(100)    DEFAULT NULL            COMMENT '所属系列（如 911）',
  model_year         VARCHAR(40)     DEFAULT NULL            COMMENT '适用版本/年款（参数口径）',
  production_status  VARCHAR(20)     DEFAULT NULL
                    COMMENT '生产状态：IN_PRODUCTION/DISCONTINUED，NULL 未核实',
  summary            VARCHAR(255)    DEFAULT NULL            COMMENT '一句话卖点',
  description        TEXT                                     COMMENT '详情介绍（基于官方资料改写，页面转义输出）',
  cover_image        VARCHAR(255)    DEFAULT NULL            COMMENT '封面图路径（相对 static/）',
  price              DECIMAL(14,2)   NOT NULL                COMMENT '商城价格（演示参考价，见 price_note）',
  price_note         VARCHAR(100)    NOT NULL DEFAULT '演示参考价，非官方报价'
                    COMMENT '价格性质标识：不得冒充官方报价',
  power_type         VARCHAR(20)     NOT NULL                COMMENT '动力类型：GASOLINE/HYBRID/ELECTRIC',
  max_power_ps       INT             DEFAULT NULL            COMMENT '综合最大功率（PS，排序维度）',
  max_power_kw       INT             DEFAULT NULL            COMMENT '综合最大功率（kW，官方口径）',
  max_torque_nm      INT             DEFAULT NULL            COMMENT '综合最大扭矩（N·m）',
  acceleration_0_100 DECIMAL(4,1)    DEFAULT NULL            COMMENT '0-100km/h 加速（秒）',
  top_speed_kmh      INT             DEFAULT NULL            COMMENT '最高车速（km/h）',
  drive_type         VARCHAR(30)     DEFAULT NULL            COMMENT '驱动形式（如 四驱/AWD）',
  seats              TINYINT UNSIGNED DEFAULT NULL           COMMENT '座位数',
  stock              INT             NOT NULL DEFAULT 0      COMMENT '库存（非负，下单扣减/取消恢复/补货增加）',
  status             VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT '上架状态：DRAFT/ON_SALE/OFF_SALE',
  version            INT             NOT NULL DEFAULT 0      COMMENT '乐观锁版本号（后台编辑防覆盖）',
  sort_order         INT             NOT NULL DEFAULT 0      COMMENT '首页推荐排序',
  recommended TINYINT(1) NOT NULL DEFAULT 1,
  source_url         VARCHAR(500)    DEFAULT NULL            COMMENT '官方车型页 URL（资料来源追踪）',
  verified_at        DATE            DEFAULT NULL            COMMENT '资料核验日期（资料来源追踪）',
  created_at         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                                      ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_sku (sku),
  KEY idx_brand_id (brand_id),
  KEY idx_category_id (category_id),
  KEY idx_status (status),
  KEY idx_power_type (power_type),
  KEY idx_max_power_ps (max_power_ps),
  KEY idx_price (price),
  CONSTRAINT chk_car_price CHECK (price > 0),
  CONSTRAINT chk_car_stock CHECK (stock >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='汽车车型表';

-- ---------------------------------------------------------------
-- 5. 汽车扩展规格表（异构参数 EAV：燃油=排量/气缸，混动=电机组合，纯电=电池/续航）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS car_spec (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  car_id     BIGINT UNSIGNED NOT NULL                COMMENT '车型 id → car.id',
  group_name VARCHAR(40)     NOT NULL DEFAULT '基础参数' COMMENT '规格分组：动力系统/性能/电池/车身等',
  spec_key   VARCHAR(50)     NOT NULL                COMMENT '规格键（同车唯一，如 ENGINE_DISPLACEMENT）',
  spec_label VARCHAR(60)     NOT NULL                COMMENT '规格显示名（如 发动机排量）',
  spec_value VARCHAR(100)    NOT NULL                COMMENT '规格值（如 4.0）',
  unit       VARCHAR(20)     DEFAULT NULL            COMMENT '单位（如 L），官方未给单位则为 NULL',
  sort_order INT             NOT NULL DEFAULT 0      COMMENT '组内展示排序',
  remarks    VARCHAR(200)    DEFAULT NULL            COMMENT '适用版本/配置备注（防止参数混用）',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_car_key (car_id, spec_key),
  KEY idx_car_id (car_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='汽车扩展规格表（异构参数）';

-- ---------------------------------------------------------------
-- 6. 汽车图片表（含图片来源与许可追踪）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS car_image (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  car_id     BIGINT UNSIGNED NOT NULL                COMMENT '车型 id → car.id',
  view_type  VARCHAR(20)     DEFAULT NULL            COMMENT '视角：COVER/FRONT/SIDE/REAR/INTERIOR/DETAIL',
  image_path VARCHAR(255)    NOT NULL                COMMENT '图片路径（相对 static/，如 images/cars/ferrari/sf90-stradale/cover.jpg）',
  alt_text   VARCHAR(100)    DEFAULT NULL            COMMENT '无障碍替代文本',
  sort_order INT             NOT NULL DEFAULT 0      COMMENT '图集展示排序',
  source_type VARCHAR(30)    DEFAULT NULL            COMMENT '来源类型：OFFICIAL_MEDIA/OFFICIAL_WEBSITE/OFFICIAL_NEWS/LICENSED_THIRD_PARTY/WIKIMEDIA/AI_GENERATED',
  source_url VARCHAR(500)    DEFAULT NULL            COMMENT '图片原始来源 URL（来源追踪）',
  author     VARCHAR(100)    DEFAULT NULL            COMMENT '作者署名（CC 协议要求署名）',
  license    VARCHAR(100)    DEFAULT NULL            COMMENT '许可/使用条款（如 CC BY-SA 4.0 / Public domain / 官方媒体素材-教学演示用）',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_car_image_path (car_id,image_path)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='汽车图片表';

-- ---------------------------------------------------------------
-- 7. 收藏表（用户-车型唯一，FR-C-01）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS favorite (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id    BIGINT UNSIGNED NOT NULL                COMMENT '用户 id',
  car_id     BIGINT UNSIGNED NOT NULL                COMMENT '车型 id',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_car (user_id, car_id),
  KEY idx_car_id (car_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表';

-- ---------------------------------------------------------------
-- 8. 购车意向清单表（用户-车型唯一；数量 1~3；每人最多 5 种车型由应用层校验，FR-C-02）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS garage_item (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id    BIGINT UNSIGNED NOT NULL                COMMENT '用户 id',
  car_id     BIGINT UNSIGNED NOT NULL                COMMENT '车型 id',
  quantity   INT             NOT NULL                COMMENT '购买数量',
  version    INT             NOT NULL DEFAULT 0      COMMENT '乐观锁（并发调整数量）',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                             ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_car (user_id, car_id),
  KEY idx_user_id (user_id),
  CONSTRAINT chk_garage_quantity CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购车意向清单表';

-- ---------------------------------------------------------------
-- 9. 预约试驾表（预约不扣库存，PRD §7.5）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS appointment (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  appointment_no   VARCHAR(40)     NOT NULL                COMMENT '预约编号（唯一）',
  user_id          BIGINT UNSIGNED NOT NULL                COMMENT '预约用户 id',
  car_id           BIGINT UNSIGNED NOT NULL                COMMENT '预约车型 id',
  store_name       VARCHAR(100)    NOT NULL                COMMENT '预约地点（默认单一地点文本，PRD §14）',
  appointment_time DATETIME        NOT NULL                COMMENT '预约时间',
  contact_name     VARCHAR(50)     NOT NULL                COMMENT '联系人',
  contact_phone    VARCHAR(20)     NOT NULL                COMMENT '联系电话',
  status           VARCHAR(20)     NOT NULL DEFAULT 'PENDING_REVIEW'
                   COMMENT '状态：PENDING_REVIEW/CONFIRMED/REJECTED/CANCELLED',
  admin_remark     VARCHAR(255)    DEFAULT NULL            COMMENT '管理员处理备注',
  created_at       DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  processed_at     DATETIME(3)     DEFAULT NULL            COMMENT '管理员处理时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_appointment_no (appointment_no),
  KEY idx_user_id (user_id),
  KEY idx_car_id (car_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预约试驾表';

-- ---------------------------------------------------------------
-- 10. 订单表（金额服务端计算，创建后不可改，BR-05/11）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sales_order (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_no      VARCHAR(40)     NOT NULL                COMMENT '订单编号（唯一）',
  user_id       BIGINT UNSIGNED NOT NULL                COMMENT '下单用户 id',
  status        VARCHAR(20)     NOT NULL DEFAULT 'PENDING_PAYMENT'
                COMMENT '状态：PENDING_PAYMENT/PAID/PROCESSING/COMPLETED/CANCELLED',
  total_amount  DECIMAL(14,2)   NOT NULL                COMMENT '订单总额 = Σ行小计',
  contact_name  VARCHAR(50)     NOT NULL                COMMENT '联系人',
  contact_phone VARCHAR(20)     NOT NULL                COMMENT '联系电话',
  purchase_note VARCHAR(500)    DEFAULT NULL            COMMENT '购车备注',
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  paid_at       DATETIME(3)     DEFAULT NULL            COMMENT '支付时间',
  cancelled_at  DATETIME(3)     DEFAULT NULL            COMMENT '取消时间',
  completed_at  DATETIME(3)     DEFAULT NULL            COMMENT '完成时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_user_id (user_id),
  KEY idx_status (status),
  KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';

-- ---------------------------------------------------------------
-- 11. 订单明细表（成交快照：车辆信息与价格全部快照化，PRD §8.3）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sales_order_item (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id           BIGINT UNSIGNED NOT NULL                COMMENT '订单 id → sales_order.id',
  car_id             BIGINT UNSIGNED NOT NULL                COMMENT '车型 id（追溯用，展示价格不看现表）',
  sku_snapshot       VARCHAR(40)     NOT NULL                COMMENT 'SKU 快照',
  brand_snapshot     VARCHAR(50)     NOT NULL                COMMENT '品牌名快照',
  car_name_snapshot  VARCHAR(100)    NOT NULL                COMMENT '车型名快照',
  cover_snapshot     VARCHAR(255)    DEFAULT NULL            COMMENT '封面图路径快照',
  unit_price         DECIMAL(14,2)   NOT NULL                COMMENT '成交单价快照',
  quantity           INT             NOT NULL                COMMENT '购买数量',
  line_amount        DECIMAL(14,2)   NOT NULL                COMMENT '行小计 = unit_price × quantity',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_car (order_id, car_id),
  KEY idx_order_id (order_id),
  CONSTRAINT chk_order_item_quantity CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细表（快照）';

-- ---------------------------------------------------------------
-- 12. 支付记录表（仅保存成功流水；一单最多一笔，PRD §8.3）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id     BIGINT UNSIGNED NOT NULL                COMMENT '订单 id（唯一：一单一笔）',
  payment_no   VARCHAR(40)     NOT NULL                COMMENT '支付凭证号（唯一）',
  payment_type VARCHAR(20)     NOT NULL DEFAULT 'SIMULATED' COMMENT '支付类型（教学模拟）',
  amount       DECIMAL(14,2)   NOT NULL                COMMENT '支付金额 = 订单总额',
  status       VARCHAR(20)     NOT NULL DEFAULT 'SUCCESS' COMMENT '状态：SUCCESS（仅落成功流水）',
  paid_at      DATETIME(3)     NOT NULL                COMMENT '支付时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_id (order_id),
  UNIQUE KEY uk_payment_no (payment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='模拟支付记录表';

-- ---------------------------------------------------------------
-- 13. 库存变动流水表（审计与对账；与库存变更同事务写入）
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS stock_log (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  car_id      BIGINT UNSIGNED NOT NULL                COMMENT '车型 id → car.id',
  change_qty  INT             NOT NULL                COMMENT '变动量（正=补货/恢复，负=扣减）',
  change_type VARCHAR(30)     NOT NULL
              COMMENT '类型：ORDER_DEDUCT/ORDER_CANCEL_RESTORE/ADMIN_REPLENISH/ADMIN_ADJUST',
  ref_order_no VARCHAR(40)    DEFAULT NULL            COMMENT '关联订单号（订单扣减/恢复时填写）',
  stock_after INT NULL,
  stock_before INT NULL,
  operator_id BIGINT UNSIGNED NULL,
  remark      VARCHAR(200)    DEFAULT NULL            COMMENT '备注',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_car_id (car_id),
  KEY idx_ref_order_no (ref_order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存变动流水表';

-- 兼容 Phase 1，保留原表数据。仅在旧列仍为 NOT NULL 时调整。
SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='car'
      AND column_name='production_status' AND is_nullable='NO'
), 'ALTER TABLE car MODIFY production_status VARCHAR(20) DEFAULT NULL COMMENT ''生产状态，NULL 未核实''', 'DO 0');
PREPARE phase2_schema FROM @upgrade;
EXECUTE phase2_schema;
DEALLOCATE PREPARE phase2_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.statistics
    WHERE table_schema=DATABASE() AND table_name='car_image' AND index_name='uk_car_image_path'
), 'DO 0', 'ALTER TABLE car_image ADD UNIQUE KEY uk_car_image_path (car_id,image_path)');
PREPARE phase2_schema FROM @upgrade;
EXECUTE phase2_schema;
DEALLOCATE PREPARE phase2_schema;

-- 14. 车型对比，按加入顺序恢复同一用户的选择
CREATE TABLE IF NOT EXISTS comparison_item (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  car_id BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_compare_user_car (user_id, car_id),
  KEY idx_compare_user_order (user_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET NAMES utf8mb4;
USE apex_motors;
-- 品牌资料来自 BRAND_RESEARCH.md。保留已有启停状态。
START TRANSACTION;
INSERT INTO brand (id,code,name,name_en,official_url,logo_path,description,sort_order) VALUES
(1, 'ferrari', '法拉利', 'Ferrari', 'https://www.ferrari.com', 'images/brands/ferrari.svg', '意大利超跑制造商，以中后置 V8/V12 跑车与赛道技术闻名，产品线涵盖内燃机跑车与插电混动超跑', 1),
(2, 'lamborghini', '兰博基尼', 'Lamborghini', 'https://www.lamborghini.com', 'images/brands/lamborghini.svg', '1963 年由费鲁吉欧·兰博基尼创立、总部位于意大利圣亚加塔·波隆尼的意大利汽车制造商，以卓越设计与超级跑车性能著称', 2),
(3, 'maserati', '玛莎拉蒂', 'Maserati', 'https://www.maserati.com', 'images/brands/maserati.svg', '意大利豪华汽车品牌，车型覆盖超级跑车（MC20）、GranTurismo（含 Folgore 纯电版）与 Grecale SUV 等系列', 3),
(4, 'mclaren', '迈凯伦', 'McLaren', 'https://cars.mclaren.com', 'images/brands/mclaren.svg', '迈凯伦汽车总部位于英国萨里郡沃金，2010 年起专注高性能超级跑车、跑车与混合动力车型的研发与制造', 4),
(5, 'porsche', '保时捷', 'Porsche', 'https://www.porsche.com/international/', 'images/brands/porsche.svg', '德国豪华跑车制造商，总部位于斯图加特，以 911 等运动车型闻名于世', 5),
(6, 'bugatti', '布加迪', 'Bugatti', 'https://www.bugatti.com', 'images/brands/bugatti.svg', '布加迪是源自法国莫尔塞姆的超豪华跑车制造商，以极致性能、空气动力学设计与手工艺闻名；现隶属 Bugatti Rimac（CEO Mate Rimac）', 6)
ON DUPLICATE KEY UPDATE id = brand.id;
UPDATE brand SET official_url=COALESCE(official_url,'https://www.ferrari.com'), logo_path=COALESCE(logo_path,'images/brands/ferrari.svg'), description=COALESCE(description,'意大利超跑制造商，以中后置 V8/V12 跑车与赛道技术闻名，产品线涵盖内燃机跑车与插电混动超跑') WHERE id=1 AND code='ferrari';
UPDATE brand SET official_url=COALESCE(official_url,'https://www.lamborghini.com'), logo_path=COALESCE(logo_path,'images/brands/lamborghini.svg'), description=COALESCE(description,'1963 年由费鲁吉欧·兰博基尼创立、总部位于意大利圣亚加塔·波隆尼的意大利汽车制造商，以卓越设计与超级跑车性能著称') WHERE id=2 AND code='lamborghini';
UPDATE brand SET official_url=COALESCE(official_url,'https://www.maserati.com'), logo_path=COALESCE(logo_path,'images/brands/maserati.svg'), description=COALESCE(description,'意大利豪华汽车品牌，车型覆盖超级跑车（MC20）、GranTurismo（含 Folgore 纯电版）与 Grecale SUV 等系列') WHERE id=3 AND code='maserati';
UPDATE brand SET official_url=COALESCE(official_url,'https://cars.mclaren.com'), logo_path=COALESCE(logo_path,'images/brands/mclaren.svg'), description=COALESCE(description,'迈凯伦汽车总部位于英国萨里郡沃金，2010 年起专注高性能超级跑车、跑车与混合动力车型的研发与制造') WHERE id=4 AND code='mclaren';
UPDATE brand SET official_url=COALESCE(official_url,'https://www.porsche.com/international/'), logo_path=COALESCE(logo_path,'images/brands/porsche.svg'), description=COALESCE(description,'德国豪华跑车制造商，总部位于斯图加特，以 911 等运动车型闻名于世') WHERE id=5 AND code='porsche';
UPDATE brand SET official_url=COALESCE(official_url,'https://www.bugatti.com'), logo_path=COALESCE(logo_path,'images/brands/bugatti.svg'), description=COALESCE(description,'布加迪是源自法国莫尔塞姆的超豪华跑车制造商，以极致性能、空气动力学设计与手工艺闻名；现隶属 Bugatti Rimac（CEO Mate Rimac）') WHERE id=6 AND code='bugatti';
COMMIT;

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

SET NAMES utf8mb4;
USE apex_motors;
-- 来源：VEHICLE_RESEARCH.md、DATA_VERIFICATION.md、Phase 1 车型 ID 与演示价格。
-- 只给未导入资料的 Phase 1 记录补齐字段，保留交易状态。
START TRANSACTION;
CREATE TEMPORARY TABLE seed_car LIKE car;
INSERT INTO seed_car (id,sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at) VALUES
(1, 'APEX-001', 1, 9, 'SF90 Stradale', NULL, NULL, 'IN_PRODUCTION', 'SF90 Stradale 将双涡轮增压 V8 与三台电机组合，是法拉利首款量产插电式混合动力车型。', 'images/cars/ferrari/sf90-stradale/cover.jpg', '5200000.00', 'HYBRID', NULL, NULL, 800, '2.5', 340, 'AWD 四轮驱动', NULL, 3, 'ON_SALE', 1, 'https://www.ferrari.com/en-EN/auto/sf90-stradale', '2026-12-24'),
(2, 'APEX-002', 1, 9, '296 GTB', NULL, NULL, 'IN_PRODUCTION', '296 GTB 采用夹角 120° 的双涡轮增压 V6 和电机，车身线条从座舱向后轮拱延伸。', 'images/cars/ferrari/296-gtb/front.jpg', '3100000.00', 'HYBRID', NULL, NULL, 740, '2.9', NULL, 'RWD 后轮驱动', 2, 3, 'ON_SALE', 102, 'https://www.ferrari.com/en-EN/auto/296-gtb', '2026-12-24'),
(3, 'APEX-003', 1, 20, '12Cilindri', NULL, '2024', 'IN_PRODUCTION', '12Cilindri 以 6.5 升自然吸气 V12 为核心，长车头与后移的座舱延续了前置发动机 GT 的比例。', 'images/cars/ferrari/12cilindri/cover.jpg', '4800000.00', 'GASOLINE', NULL, NULL, 678, '2.9', NULL, NULL, 2, 3, 'ON_SALE', 103, 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', '2026-12-24'),
(4, 'APEX-004', 1, 16, 'Purosangue', NULL, '2022–', 'IN_PRODUCTION', 'Purosangue 将前中置 V12 与后置变速箱组合，在四门车身中保留了法拉利的动力布局。', 'images/cars/ferrari/purosangue/cover.jpg', '5000000.00', 'GASOLINE', NULL, NULL, 716, '3.3', NULL, 'AWD 四轮驱动（4RM-S）', 4, 3, 'ON_SALE', 104, 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', '2026-12-24'),
(5, 'APEX-005', 2, 12, 'Revuelto', 'V12 旗舰 HPEV 混合动力超跑', '2026（核验日官网现行数据）', 'IN_PRODUCTION', 'Revuelto 搭载 6.5 升自然吸气 V12 与三台电机，车尾的高位排气和灯组勾勒出鲜明的轮廓。', 'images/cars/lamborghini/revuelto/rear.jpg', '6500000.00', 'HYBRID', NULL, 747, NULL, '2.5', NULL, '四轮驱动（AWD）', 2, 3, 'ON_SALE', 2, 'https://www.lamborghini.com/en-en/models/revuelto', '2026-12-24'),
(6, 'APEX-006', 2, 9, 'Temerario', 'V8 HPEV 混合动力超跑', '2026', 'IN_PRODUCTION', 'Temerario 将 4.0 升双涡轮增压 V8 与三台电机组合，六边形日间行车灯是其外观特征。', 'images/cars/lamborghini/temerario/cover.jpg', '3900000.00', 'HYBRID', NULL, 677, NULL, '2.7', 343, '四轮驱动（AWD）', 2, 3, 'ON_SALE', 106, 'https://www.lamborghini.com/en-en/models/temerario', '2026-12-24'),
(7, 'APEX-007', 2, 16, 'Urus SE', 'Urus 插电混动超级 SUV', '2026', 'IN_PRODUCTION', 'Urus SE 以双涡轮增压 V8 和电机驱动，结合了高性能动力系统与 SUV 的空间。', 'images/cars/lamborghini/urus-se/front.jpg', '3000000.00', 'HYBRID', NULL, 588, NULL, '3.4', 312, NULL, NULL, 3, 'ON_SALE', 107, 'https://www.lamborghini.com/en-en/models/urus/urus-se', '2026-12-24'),
(8, 'APEX-008', 3, 8, 'MC20', 'MC20（超级跑车）', '官网现行在售款', NULL, 'MC20 采用 3.0 升 Nettuno 双涡轮增压 V6，低矮的车身与上扬的车门构成鲜明的侧面轮廓。', 'images/cars/maserati/mc20/side.jpg', '2400000.00', 'GASOLINE', NULL, NULL, 730, NULL, NULL, 'RWD', NULL, 3, 'ON_SALE', 3, 'https://www.maserati.com/global/en/models/mc20', '2026-12-24'),
(9, 'APEX-009', 3, 20, 'GranTurismo Folgore', 'GranTurismo', '官网现行在售款', NULL, 'GranTurismo Folgore 是纯电动 GT，三台电机为长途旅行和快速加速提供动力。', 'images/cars/maserati/granturismo-folgore/side.jpg', '1900000.00', 'ELECTRIC', NULL, NULL, NULL, '2.7', 325, '四轮驱动', NULL, 3, 'ON_SALE', 109, 'https://www.maserati.com/global/en/models/granturismo', '2026-12-24'),
(10, 'APEX-010', 3, 21, 'Grecale', 'Grecale', '官网现行在售款', NULL, '此处展示 Grecale Trofeo 版本，搭载 3.0 升 Nettuno V6。性能数据对应 Trofeo 配置。', 'images/cars/maserati/grecale/side.jpg', '850000.00', 'GASOLINE', NULL, NULL, NULL, '3.5', 320, NULL, NULL, 3, 'ON_SALE', 110, 'https://www.maserati.com/global/en/models/grecale', '2026-12-24'),
(11, 'APEX-011', 4, 8, '750S', 'Super Series', '2023–present', 'IN_PRODUCTION', '750S 采用 4.0 升双涡轮增压 V8，宽大的车身进气口和轻量化座舱体现了它的超跑定位。', 'images/cars/mclaren/750s/cover.jpg', '3200000.00', 'GASOLINE', 750, 550, 800, NULL, NULL, '中置后驱（Rear mid-engine, RWD）', NULL, 3, 'ON_SALE', 4, 'https://en.wikipedia.org/wiki/McLaren_750S', '2026-12-24'),
(12, 'APEX-012', 4, 20, 'GTS', 'GT 系列（Grand Tourer，GT 之继任者）', '2024–present', 'IN_PRODUCTION', 'GTS 将 4.0 升双涡轮增压 V8 与适合长途出行的座舱布局结合，兼顾性能与旅行需求。', 'images/cars/mclaren/gts/cover.jpg', '2200000.00', 'GASOLINE', 635, 467, 630, NULL, NULL, '中置后驱', NULL, 3, 'ON_SALE', 112, 'https://en.wikipedia.org/wiki/McLaren_GTS', '2026-12-24'),
(13, 'APEX-013', 4, 9, 'Artura', 'Sports Series', '2022–present', 'IN_PRODUCTION', 'Artura 以 3.0 升双涡轮增压 V6 搭配轴向磁通电机，采用插电式混合动力系统。', 'images/cars/mclaren/artura/cover.jpg', '2500000.00', 'HYBRID', 680, 500, 720, '2.9', 330, '中置后驱', NULL, 3, 'ON_SALE', 113, 'https://en.wikipedia.org/wiki/McLaren_Artura', '2026-12-24'),
(14, 'APEX-014', 4, 12, 'W1', 'Ultimate Series', '2026–present', 'IN_PRODUCTION', 'W1 将双涡轮增压 V8 与电机结合，车身下方与尾部的空气动力学设计服务于高速行驶。', 'images/cars/mclaren/w1/cover.jpg', '18000000.00', 'HYBRID', 1275, 938, 1340, '2.7', 350, '中置后驱（RWD）', NULL, 3, 'ON_SALE', 114, 'https://en.wikipedia.org/wiki/McLaren_W1', '2026-12-24'),
(15, 'APEX-015', 5, 18, '911 GT3 RS', '911', '992.1（2022 年发布，2023 年进入中国）', NULL, '911 GT3 RS 搭载 4.0 升自然吸气水平对置六缸发动机和七速 PDK，宽大的尾翼突出赛道取向。', 'images/cars/porsche/911-gt3-rs/cover.jpg', '3000000.00', 'GASOLINE', 525, 386, NULL, '3.2', 296, NULL, NULL, 3, 'ON_SALE', 5, 'https://newsroom.porsche.com/zh/2023/product/cn-porsche-911-gt3-rs-now-available-for-order-in-china-32453.html', '2026-12-24'),
(16, 'APEX-016', 5, 8, '911 Turbo S', '911', '2025 年首发款（资料未载具体年款代号）', NULL, '911 Turbo S 采用 3.6 升水平对置六缸发动机与 T-Hybrid 系统，配备两台电动废气涡轮增压器。', 'images/cars/porsche/911-turbo-s/front.jpg', '2500000.00', 'HYBRID', 711, 523, 800, '2.5', 322, '四轮驱动（PTM 保时捷牵引力控制管理系统）', NULL, 3, 'ON_SALE', 116, 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', '2026-12-24'),
(17, 'APEX-017', 5, 15, 'Taycan Turbo GT', 'Taycan', '2024 款', NULL, 'Taycan Turbo GT 是纯电动性能轿车。此处采用标准版数据，Weissach 版本的加速与极速有所不同。', 'images/cars/porsche/taycan-turbo-gt/cover.jpg', '1900000.00', 'ELECTRIC', 1108, 815, 1340, '2.3', 290, '四轮驱动（双电机）', NULL, 3, 'ON_SALE', 117, 'https://newsroom.porsche.com/zh/2024/product/cn-porsche-the-new-taycan-turbo-gt-35490.html', '2026-12-24'),
(18, 'APEX-018', 5, 15, 'Panamera Turbo S E-Hybrid', 'Panamera', '2025 款', NULL, 'Panamera Turbo S E-Hybrid 将 4.0 升双涡轮增压 V8 与变速箱内的电机结合，提供插电式混合动力。', 'images/cars/porsche/panamera-turbo-s-e-hybrid/cover.jpg', '1800000.00', 'HYBRID', NULL, 575, 737, NULL, NULL, NULL, NULL, 3, 'ON_SALE', 118, 'https://newsroom.porsche.com/en_US/products/porsche-panamera-turbo-s-e-hybrid-and-panamera-gts-36871.html', '2026-12-24'),
(19, 'APEX-019', 6, 12, 'Tourbillon', 'Tourbillon（品牌新旗舰系列，接替 Chiron 时代）', NULL, 'IN_PRODUCTION', 'Tourbillon 采用 8.3 升自然吸气 V16 和三台电机。显示的车速为限速值，使用 Speed Key 可达 445 km/h。', 'images/cars/bugatti/tourbillon/cover.jpg', '35000000.00', 'HYBRID', NULL, NULL, NULL, '2.0', NULL, NULL, NULL, 3, 'ON_SALE', 6, 'https://www.bugatti.com/the-bugatti-models/tourbillon/', '2026-12-24'),
(20, 'APEX-020', 6, 11, 'W16 Mistral', 'W16 Mistral（Chiron 衍生敞篷；W16 动力的敞篷收官之作）', NULL, 'DISCONTINUED', 'W16 Mistral 是采用四涡轮增压 W16 的敞篷跑车。最高车速对应 Top Speed 模式。', 'images/cars/bugatti/w16-mistral/cover.jpg', '42000000.00', 'GASOLINE', 1600, 1177, 1600, '2.4', 420, '全时四驱', NULL, 3, 'ON_SALE', 120, 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', '2026-12-24'),
(21, 'APEX-021', 6, 12, 'Chiron Super Sport', 'Chiron（Chiron 家族高性能长尾衍生车型）', NULL, 'DISCONTINUED', 'Chiron Super Sport 采用 8.0 升四涡轮增压 W16，修长的车尾服务于高速行驶。最高车速对应 Top Speed 模式。', 'images/cars/bugatti/chiron-super-sport/detail-1.jpg', '33000000.00', 'GASOLINE', NULL, 1177, 1600, '2.4', 440, '全时四驱', NULL, 3, 'ON_SALE', 121, 'https://newsroom.bugatti.com/en/models/chiron-super-sport', '2026-12-24'),
(22, 'APEX-022', 2, 8, 'Huracán Sterrato', NULL, NULL, NULL, 'Huracán Sterrato 搭载 V10 5.2 L 发动机，采用四轮驱动。', 'images/cars/lamborghini/huracan-sterrato/cover.jpg', 3600000.00, 'GASOLINE', NULL, 449, 560, 3.4, 260, '四轮驱动', NULL, 3, 'ON_SALE', 122, 'https://www.lamborghini.com/en-en/history/huracan-sterrato', '2026-12-26'),
(23, 'APEX-023', 2, 12, 'Aventador SVJ', NULL, NULL, NULL, 'Aventador SVJ 搭载 V12 6498 cm³ 发动机，采用四轮驱动。', 'images/cars/lamborghini/aventador-svj/cover.jpg', 8500000.00, 'GASOLINE', NULL, 566, 720, 2.8, NULL, '四轮驱动', NULL, 3, 'ON_SALE', 123, 'https://www.lamborghini.com/en-en/history/aventador-svj', '2026-12-26'),
(24, 'APEX-024', 2, 18, 'Huracán STO', NULL, NULL, NULL, 'Huracán STO 搭载 V10 发动机，采用后轮驱动。', 'images/cars/lamborghini/huracan-sto/cover.jpg', 4300000.00, 'GASOLINE', NULL, 470, 565, 3.0, 310, '后轮驱动', NULL, 3, 'ON_SALE', 124, 'https://www.lamborghini.com/en-en/history/huracan-sto', '2026-12-26')
;

-- 若 ID 或 SKU 指向其他车型，利用临时表主键冲突中止导入。
CREATE TEMPORARY TABLE seed_guard (id INT PRIMARY KEY);
INSERT INTO seed_guard VALUES (1);
INSERT INTO seed_guard
SELECT 1 FROM seed_car s JOIN car c ON c.id=s.id OR c.sku=s.sku
WHERE c.id<>s.id OR c.sku<>s.sku OR c.name<>s.name OR c.brand_id<>s.brand_id;
-- 品牌和分类必须指向约定编码，避免错误关联。
INSERT INTO seed_guard
SELECT 1 FROM seed_car s
LEFT JOIN brand b ON b.id=s.brand_id
LEFT JOIN category k ON k.id=s.category_id
LEFT JOIN category parent ON parent.id=k.parent_id
WHERE b.id IS NULL OR b.code <> SUBSTRING_INDEX(SUBSTRING_INDEX(s.cover_image,'/',3),'/',-1)
   OR k.id IS NULL OR k.level<>2 OR parent.id IS NULL OR parent.level<>1
   OR k.code <> CASE s.category_id
     WHEN 8 THEN 'SUPERCARS_MODERN' WHEN 9 THEN 'SUPERCARS_HYBRID'
     WHEN 11 THEN 'HYPERCARS_LIMITED' WHEN 12 THEN 'HYPERCARS_FLAGSHIP'
     WHEN 15 THEN 'PERFORMANCE_SEDAN' WHEN 16 THEN 'PERFORMANCE_SUV'
     WHEN 18 THEN 'PERFORMANCE_TRACK' WHEN 20 THEN 'LUXURY_GT'
     WHEN 21 THEN 'LUXURY_SUV' END;
DROP TEMPORARY TABLE seed_guard;

INSERT INTO car (id,sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at)
SELECT id,sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at FROM seed_car
ON DUPLICATE KEY UPDATE id = car.id;

UPDATE car c JOIN seed_car s ON c.id=s.id AND c.sku=s.sku
SET c.series=s.series, c.model_year=s.model_year, c.production_status=s.production_status,
    c.summary=s.summary, c.source_url=s.source_url, c.verified_at=s.verified_at,
    c.max_power_ps=s.max_power_ps, c.max_power_kw=s.max_power_kw, c.max_torque_nm=s.max_torque_nm,
    c.acceleration_0_100=s.acceleration_0_100, c.top_speed_kmh=s.top_speed_kmh,
    c.drive_type=s.drive_type, c.seats=s.seats
WHERE c.verified_at IS NULL;

INSERT INTO car_spec (car_id,group_name,spec_key,spec_label,spec_value,unit,sort_order,remarks) VALUES
(1, '动力系统', 'POWERTRAIN', '发动机与电机配置', '90° V8 双涡轮增压（总排量 3990 cc）+ 3 台电机（电机最大功率 162 kW；eDrive 纯电功率 120 kW）', NULL, 1, NULL),
(1, '性能', 'POWER_ORIGINAL', '原始功率', '1000', 'cv', 2, NULL),
(2, '动力系统', 'POWERTRAIN', '发动机与电机配置', '120° V6 双涡轮增压（总排量 2992 cc）+ 电机', NULL, 3, NULL),
(2, '性能', 'POWER_ORIGINAL', '原始功率', '830', 'cv', 4, NULL),
(2, '性能', 'SPEED_CONDITION', '最高车速', '>330', 'km/h', 5, NULL),
(3, '动力系统', 'POWERTRAIN', '发动机与电机配置', '65° V12 自然吸气（总排量 6496 cm3，干式油底壳）', NULL, 6, NULL),
(3, '性能', 'POWER_ORIGINAL', '原始功率', '830', 'cv', 7, NULL),
(3, '性能', 'SPEED_CONDITION', '最高车速', '>340', 'km/h', 8, NULL),
(4, '动力系统', 'POWERTRAIN', '发动机与电机配置', '65° V12 自然吸气（前中置，总排量 6496 cc）+ 后置变速箱（transaxle 架构）', NULL, 9, NULL),
(4, '性能', 'POWER_ORIGINAL', '原始功率', '725', 'cv', 10, NULL),
(4, '性能', 'SPEED_CONDITION', '最高车速', '>310', 'km/h', 11, NULL),
(5, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V12 自然吸气 6.5L（6498.5 cm³）+ 3 电机', NULL, 12, NULL),
(5, '性能', 'POWER_ORIGINAL', '原始功率', '1015', 'CV', 13, NULL),
(5, '性能', 'SPEED_CONDITION', '最高车速', '>350', 'km/h', 14, NULL),
(6, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V8 双涡轮 Hot-V 4.0L（3995.2 cm³）+ 3 电机', NULL, 15, NULL),
(6, '性能', 'POWER_ORIGINAL', '原始功率', '920', 'CV', 16, NULL),
(7, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V8 90° 双涡轮 3996 cm³ + 永磁同步电机（141 kW @ 3200 rpm）', NULL, 17, NULL),
(7, '性能', 'POWER_ORIGINAL', '原始功率', '800', 'CV', 18, NULL),
(7, '传动', 'GEARBOX', '变速箱', '8 速自动', NULL, 19, NULL),
(7, '电池', 'ELECTRIC_RANGE', '纯电续航', '>60', 'km', 20, NULL),
(8, '动力系统', 'POWERTRAIN', '发动机与电机配置', '3.0L V6 Nettuno 双涡轮增压', NULL, 21, NULL),
(8, '性能', 'POWER_ORIGINAL', '原始功率', '630', 'HP', 22, NULL),
(8, '性能', 'SPEED_CONDITION', '最高车速', '>325', 'km/h', 23, NULL),
(8, '性能', 'ACCELERATION_BOUND', '0–100 km/h', '<2.9', 's', 24, NULL),
(9, '动力系统', 'POWERTRAIN', '发动机与电机配置', '三电机（永磁同步径向电机）', NULL, 25, NULL),
(9, '性能', 'POWER_ORIGINAL', '原始功率', '761', 'cv', 26, '约 560 kW'),
(9, '电池', 'BATTERY_CAPACITY', '电池容量', '92.5', 'kWh', 27, '800V 锂离子'),
(9, '电池', 'RANGE', '续航', '450', 'km', 28, '标准未注明，维基百科'),
(10, '动力系统', 'POWERTRAIN', '发动机与电机配置', '3.0L V6（Nettuno）', NULL, 29, 'Trofeo 版'),
(10, '性能', 'POWER_ORIGINAL', '原始功率', '530', 'cv', 30, NULL),
(11, '动力系统', 'POWERTRAIN', '发动机与电机配置', '3,994 cc (4.0 L) M840T 双涡轮增压 V8', NULL, 31, NULL),
(12, '动力系统', 'POWERTRAIN', '发动机与电机配置', '4.0 L M840TE 双涡轮增压 V8', NULL, 32, NULL),
(12, '性能', 'SPEED_CONDITION', '最高车速', '326.7', 'km/h', 33, NULL),
(13, '动力系统', 'POWERTRAIN', '发动机与电机配置', '2,993 cc（3.0 L）双涡轮增压 120° V6（M630）+ Axial Flux E-Motor（轴向磁通电机）', NULL, 34, NULL),
(13, '传动', 'GEARBOX', '变速箱', '8-speed SSG-Seamless Shift', NULL, 35, NULL),
(13, '电池', 'BATTERY_CAPACITY', '电池', '7.4', 'kWh', 36, '锂离子电池'),
(14, '动力系统', 'POWERTRAIN', '发动机与电机配置', '3,988 cc MHP-8 双涡轮增压 V8 + McLaren F1 E-Motor', NULL, 37, NULL),
(15, '动力系统', 'POWERTRAIN', '发动机与电机配置', '4.0 升高转速水平对置六缸自然吸气发动机 + 7 速保时捷双离合变速箱（PDK）', NULL, 38, NULL),
(15, '车身', 'KERB_WEIGHT', '整备质量', '1450', 'kg', 39, NULL),
(16, '动力系统', 'POWERTRAIN', '发动机与电机配置', '全新研发 3.6 升水平对置六缸双涡轮增压发动机 + T-Hybrid（双 eTurbo 电动废气涡轮增压器）+ 1.9 kWh 高压电池 + 8 速 PDK', NULL, 40, NULL),
(17, '动力系统', 'POWERTRAIN', '发动机与电机配置', '后桥电机与最大电流 900 A 的 SiC 脉冲逆变器', NULL, 41, NULL),
(17, '性能', 'PERFORMANCE_VARIANT', '性能口径', '标准版；Weissach 版 0–100 km/h 2.2 s，最高车速 305 km/h', NULL, 42, '峰值功率'),
(17, '电池', 'RANGE_WLTP', '续航', '555', 'km', 43, NULL),
(18, '动力系统', 'POWERTRAIN', '发动机与电机配置', '4.0 升 V8 双涡轮增压（441 kW/591 hp）+ 集成于 PDK 壳体与冷却回路的电机（140 kW/187 hp）', NULL, 44, NULL),
(18, '性能', 'SPEED_CONDITION', '最高车速', '202', 'mph', 45, NULL),
(18, '电池', 'BATTERY_CAPACITY', '电池容量', '25.9', 'kWh', 46, NULL),
(19, '动力系统', 'POWERTRAIN', '发动机与电机配置', '8.3 L V16 自然吸气发动机（与 Cosworth 合作研发）+ 前 e-Axle 双电机（2×250 kW）+ 后部 1 台电机（250 kW）；电池 24.8 kWh gross', NULL, 47, NULL),
(19, '性能', 'POWER_ORIGINAL', '原始功率', '1,800', 'hp', 48, NULL),
(19, '性能', 'SPEED_CONDITION', '最高车速', '380 km/h（限速，236 mph）；445 km/h（Speed Key 解除，276 mph）', NULL, 49, NULL),
(19, '电池', 'BATTERY_CAPACITY', '电池容量', '24.8', 'kWh', 50, 'gross'),
(20, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'W16，排量 7,993 cm³（8.0 L），每缸 4 气门，4 涡轮增压（两级增压 + 水/空中冷）', NULL, 51, NULL),
(20, '性能', 'SPEED_CONDITION', '极速条件', 'Top Speed 模式 420 km/h (273 mph)；EB/Autobahn/Handling 模式限 380 km/h (236 mph)', NULL, 52, NULL),
(21, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'W16，排量 7,993 cm³（8.0 L），每缸 4 气门，4 涡轮增压（两级增压 + 水/空中冷）', NULL, 53, NULL),
(21, '性能', 'SPEED_CONDITION', '极速条件', 'Top Speed 模式 440 km/h (273 mph)；EB/Autobahn/Handling 模式限 380 km/h (236 mph)', NULL, 54, NULL),
(22, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V10 5.2 L', NULL, 55, NULL),
(22, '性能', 'POWER_ORIGINAL', '原始功率', '610', 'CV', 56, NULL),
(23, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V12 6498 cm³', NULL, 57, NULL),
(23, '性能', 'POWER_ORIGINAL', '原始功率', '770', 'CV', 58, NULL),
(23, '性能', 'SPEED_CONDITION', '极速条件', '>350 km/h', NULL, 59, NULL),
(24, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V10', NULL, 60, NULL),
(24, '性能', 'POWER_ORIGINAL', '原始功率', '640', 'CV', 61, NULL),
(7, '车身', 'BODY_TYPE', '车身类型', 'SUV', NULL, 62, NULL),
(17, '车身', 'BODY_TYPE', '车身类型', '轿车', NULL, 63, NULL)
ON DUPLICATE KEY UPDATE id = car_spec.id;
DROP TEMPORARY TABLE seed_car;
COMMIT;

SET NAMES utf8mb4;
USE apex_motors;
-- IMAGE_SOURCES.md 与 V1.1 图片清单。保留原始许可，未知作者为 NULL。
START TRANSACTION;
CREATE TEMPORARY TABLE seed_image LIKE car_image;
INSERT INTO seed_image (car_id,view_type,image_path,alt_text,sort_order,source_type,source_url,author,license) VALUES
(1, 'COVER', 'images/cars/ferrari/sf90-stradale/cover.jpg', 'SF90 Stradale · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/sf90-stradale', NULL, '官方公开素材，未获商用授权'),
(1, 'FRONT', 'images/cars/ferrari/sf90-stradale/front.jpg', 'SF90 Stradale · 前视', 1, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/sf90-stradale', NULL, '官方公开素材，未获商用授权'),
(1, 'INTERIOR', 'images/cars/ferrari/sf90-stradale/interior.jpg', 'SF90 Stradale · 内饰', 2, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/sf90-stradale', NULL, '官方公开素材，未获商用授权'),
(1, 'DETAIL', 'images/cars/ferrari/sf90-stradale/detail-1.jpg', 'SF90 Stradale · 细节 1', 3, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/sf90-stradale', NULL, '官方公开素材，未获商用授权'),
(2, 'FRONT', 'images/cars/ferrari/296-gtb/front.jpg', '296 GTB · 前视', 0, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/296-gtb', NULL, '官方公开素材，未获商用授权'),
(2, 'COVER', 'images/cars/ferrari/296-gtb/cover.jpg', '296 GTB · 外观', 1, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/296-gtb', NULL, '官方公开素材，未获商用授权'),
(2, 'INTERIOR', 'images/cars/ferrari/296-gtb/interior.jpg', '296 GTB · 内饰', 2, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/296-gtb', NULL, '官方公开素材，未获商用授权'),
(2, 'DETAIL', 'images/cars/ferrari/296-gtb/detail-1.jpg', '296 GTB · 细节 1', 3, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/296-gtb', NULL, '官方公开素材，未获商用授权'),
(3, 'COVER', 'images/cars/ferrari/12cilindri/cover.jpg', '12Cilindri · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', NULL, '官方公开素材，未获商用授权'),
(3, 'FRONT', 'images/cars/ferrari/12cilindri/front.jpg', '12Cilindri · 前视', 1, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', NULL, '官方公开素材，未获商用授权'),
(3, 'INTERIOR', 'images/cars/ferrari/12cilindri/interior.jpg', '12Cilindri · 内饰', 2, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', NULL, '官方公开素材，未获商用授权'),
(3, 'DETAIL', 'images/cars/ferrari/12cilindri/detail-1.jpg', '12Cilindri · 细节 1', 3, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', NULL, '官方公开素材，未获商用授权'),
(4, 'COVER', 'images/cars/ferrari/purosangue/cover.jpg', 'Purosangue · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', NULL, '官方公开素材，未获商用授权'),
(4, 'FRONT', 'images/cars/ferrari/purosangue/front.jpg', 'Purosangue · 前视', 1, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', NULL, '官方公开素材，未获商用授权'),
(4, 'INTERIOR', 'images/cars/ferrari/purosangue/interior.jpg', 'Purosangue · 内饰', 2, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', NULL, '官方公开素材，未获商用授权'),
(4, 'DETAIL', 'images/cars/ferrari/purosangue/detail-1.jpg', 'Purosangue · 细节 1', 3, 'OFFICIAL_WEBSITE', 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', NULL, '官方公开素材，未获商用授权'),
(5, 'REAR', 'images/cars/lamborghini/revuelto/rear.jpg', 'Revuelto · 赛道后视', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(5, 'COVER', 'images/cars/lamborghini/revuelto/cover.jpg', 'Revuelto · 外观', 1, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(5, 'FRONT', 'images/cars/lamborghini/revuelto/front.jpg', 'Revuelto · 前视', 2, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(5, 'SIDE', 'images/cars/lamborghini/revuelto/side.jpg', 'Revuelto · 侧视', 3, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(5, 'INTERIOR', 'images/cars/lamborghini/revuelto/interior.jpg', 'Revuelto · 内饰', 4, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(5, 'DETAIL', 'images/cars/lamborghini/revuelto/detail-1.jpg', 'Revuelto · 细节 1', 5, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/revuelto', NULL, '官方公开素材，未获商用授权'),
(6, 'COVER', 'images/cars/lamborghini/temerario/cover.jpg', 'Temerario · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(6, 'FRONT', 'images/cars/lamborghini/temerario/front.jpg', 'Temerario · 前视', 1, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(6, 'SIDE', 'images/cars/lamborghini/temerario/side.jpg', 'Temerario · 侧视', 2, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(6, 'REAR', 'images/cars/lamborghini/temerario/rear.jpg', 'Temerario · 后视', 3, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(6, 'INTERIOR', 'images/cars/lamborghini/temerario/interior.jpg', 'Temerario · 内饰', 4, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(6, 'DETAIL', 'images/cars/lamborghini/temerario/detail-1.jpg', 'Temerario · 细节 1', 5, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/temerario', NULL, '官方公开素材，未获商用授权'),
(7, 'FRONT', 'images/cars/lamborghini/urus-se/front.jpg', 'Urus SE · 前视', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(7, 'COVER', 'images/cars/lamborghini/urus-se/cover.jpg', 'Urus SE · 外观', 1, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(7, 'SIDE', 'images/cars/lamborghini/urus-se/side.jpg', 'Urus SE · 侧视', 2, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(7, 'REAR', 'images/cars/lamborghini/urus-se/rear.jpg', 'Urus SE · 后视', 3, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(7, 'INTERIOR', 'images/cars/lamborghini/urus-se/interior.jpg', 'Urus SE · 内饰', 4, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(7, 'DETAIL', 'images/cars/lamborghini/urus-se/detail-1.jpg', 'Urus SE · 细节 1', 5, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/models/urus/urus-se', NULL, '官方公开素材，未获商用授权'),
(8, 'SIDE', 'images/cars/maserati/mc20/side.jpg', 'MC20 · 侧视', 0, 'OFFICIAL_WEBSITE', 'https://www.maserati.com/global/en/models/mc20', NULL, '官方公开素材，未获商用授权'),
(9, 'SIDE', 'images/cars/maserati/granturismo-folgore/side.jpg', 'GranTurismo Folgore · 侧视', 0, 'OFFICIAL_WEBSITE', 'https://www.maserati.com/global/en/models/granturismo', NULL, '官方公开素材，未获商用授权'),
(9, 'COVER', 'images/cars/maserati/granturismo-folgore/cover.jpg', 'GranTurismo Folgore · 外观', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Maserati_GranTurismo_Folgore_2025.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(9, 'FRONT', 'images/cars/maserati/granturismo-folgore/front.jpg', 'GranTurismo Folgore · 前视', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Maserati_GranTurismo_Folgore_2025_1.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(10, 'SIDE', 'images/cars/maserati/grecale/side.jpg', 'Grecale · Trofeo 外观 1', 0, 'OFFICIAL_WEBSITE', 'https://www.maserati.com/global/en/models/grecale', NULL, '官方公开素材，未获商用授权'),
(10, 'COVER', 'images/cars/maserati/grecale/cover.jpg', 'Grecale · Trofeo 外观 2', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2023_Maserati_Grecale_Trofeo.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(10, 'FRONT', 'images/cars/maserati/grecale/front.jpg', 'Grecale · Trofeo 外观 3', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Maserati_Grecale_Trofeo_1X7A6386.jpg', 'Alexander Migl', 'CC BY-SA 4.0'),
(11, 'COVER', 'images/cars/mclaren/750s/cover.jpg', '750S · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2023_McLaren_750S_1.jpg', 'Calreyn88', 'CC0'),
(11, 'REAR', 'images/cars/mclaren/750s/rear.jpg', '750S · 后视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_750S_%28Rear%29.jpg', 'Aos.1905', 'CC BY-SA 4.0'),
(11, 'INTERIOR', 'images/cars/mclaren/750s/interior.jpg', '750S · 内饰', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Interior_of_a_McLaren_750S_%28Japanese_specification%29.jpg', 'Aos.1905', 'CC BY-SA 4.0'),
(12, 'COVER', 'images/cars/mclaren/gts/cover.jpg', 'GTS · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_GTS.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(12, 'FRONT', 'images/cars/mclaren/gts/front.jpg', 'GTS · 前视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_GTS_%28front_view%29_at_Japan_Mobility_Show_Kansai_2025.jpg', 'Aos.1905', 'CC BY-SA 4.0'),
(12, 'REAR', 'images/cars/mclaren/gts/rear.jpg', 'GTS · 后视', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_GTS,_Frankfurt_am_Main_%28P1032579%29.jpg', 'Matti Blume', 'CC BY-SA 4.0'),
(12, 'INTERIOR', 'images/cars/mclaren/gts/interior.jpg', 'GTS · 内饰', 3, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Interior_of_McLaren_GTS_at_Japan_Mobility_Show_Kansai_2025.jpg', 'Aos.1905', 'CC BY-SA 4.0'),
(13, 'COVER', 'images/cars/mclaren/artura/cover.jpg', 'Artura · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2021_McLaren_Artura_%281%29.jpg', 'Liam Walker', 'CC BY-SA 4.0'),
(13, 'REAR', 'images/cars/mclaren/artura/rear.jpg', 'Artura · 展车', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_Artura_IAA_2021_1X7A0137.jpg', 'Alexander Migl', 'CC BY-SA 4.0'),
(13, 'INTERIOR', 'images/cars/mclaren/artura/interior.jpg', 'Artura · 内饰', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:McLaren_Artura_IAA_2021_1X7A0135.jpg', 'Alexander Migl', 'CC BY-SA 4.0'),
(14, 'COVER', 'images/cars/mclaren/w1/cover.jpg', 'W1 · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2024_McLaren_W1_SP25.jpg', 'MrWalkr', 'CC BY-SA 4.0'),
(14, 'FRONT', 'images/cars/mclaren/w1/front.jpg', 'W1 · 前视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2025_McLaren_W1_FOS25.jpg', 'MrWalkr', 'CC BY-SA 4.0'),
(15, 'COVER', 'images/cars/porsche/911-gt3-rs/cover.jpg', '911 GT3 RS · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Porsche_992_GT3_RS_DSC_9055.jpg', 'Alexander Migl', 'CC BY-SA 4.0'),
(15, 'FRONT', 'images/cars/porsche/911-gt3-rs/front.jpg', '911 GT3 RS · 前视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Porsche_992_GT3_RS_MYLE_Festival_2025_DSC_9586_%28cropped%29.jpg', 'Alexander Migl', 'CC BY-SA 4.0'),
(15, 'REAR', 'images/cars/porsche/911-gt3-rs/rear.jpg', '911 GT3 RS · 后视', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Porsche_911_GT3_RS_%282022%29_1X7A7164.jpg', 'Alexander-93', 'CC BY-SA 4.0'),
(16, 'FRONT', 'images/cars/porsche/911-turbo-s/front.jpg', '911 Turbo S · 前视', 0, 'OFFICIAL_NEWS', 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', NULL, '官方公开素材，未获商用授权'),
(16, 'COVER', 'images/cars/porsche/911-turbo-s/cover.jpg', '911 Turbo S · 外观', 1, 'OFFICIAL_NEWS', 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', NULL, '官方公开素材，未获商用授权'),
(16, 'SIDE', 'images/cars/porsche/911-turbo-s/side.jpg', '911 Turbo S · 侧视', 2, 'OFFICIAL_NEWS', 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', NULL, '官方公开素材，未获商用授权'),
(16, 'DETAIL', 'images/cars/porsche/911-turbo-s/detail-1.jpg', '911 Turbo S · 细节 1', 3, 'OFFICIAL_NEWS', 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', NULL, '官方公开素材，未获商用授权'),
(17, 'COVER', 'images/cars/porsche/taycan-turbo-gt/cover.jpg', 'Taycan Turbo GT · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT_Weissach.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(17, 'FRONT', 'images/cars/porsche/taycan-turbo-gt/front.jpg', 'Taycan Turbo GT · 前视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT_Weissach_%2822690%29.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(17, 'REAR', 'images/cars/porsche/taycan-turbo-gt/rear.jpg', 'Taycan Turbo GT · 后视', 2, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT.jpg', 'Calreyn88', 'CC BY-SA 4.0'),
(17, 'DETAIL', 'images/cars/porsche/taycan-turbo-gt/detail-1.jpg', 'Taycan Turbo GT · 细节 1', 3, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:2025_Porsche_Taycan_Turbo_GT_-_01.jpg', 'Oleg Yunakov', 'CC BY-SA 4.0'),
(18, 'COVER', 'images/cars/porsche/panamera-turbo-s-e-hybrid/cover.jpg', 'Panamera Turbo S E-Hybrid · 外观', 0, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Porsche_Panamera_Turbo_S_E-Hybrid_%2854375467911%29.jpg', 'Alexandre Prevot (Flickr)', 'CC BY-SA 2.0'),
(18, 'FRONT', 'images/cars/porsche/panamera-turbo-s-e-hybrid/front.jpg', 'Panamera Turbo S E-Hybrid · 前视', 1, 'WIKIMEDIA', 'https://commons.wikimedia.org/wiki/File:Porsche_Panamera_Turbo_S_E-Hybrid_%2854389762887%29.jpg', 'Alexandre Prevot (Flickr)', 'CC BY-SA 2.0'),
(18, 'DETAIL', 'images/cars/porsche/panamera-turbo-s-e-hybrid/detail-1.jpg', 'Panamera Turbo S E-Hybrid · 行驶画面', 2, 'OFFICIAL_NEWS', 'https://newsroom.porsche.com/en_US/products/porsche-panamera-turbo-s-e-hybrid-and-panamera-gts-36871.html', NULL, '官方公开素材，未获商用授权'),
(19, 'COVER', 'images/cars/bugatti/tourbillon/cover.jpg', 'Tourbillon · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.bugatti.com/the-bugatti-models/tourbillon/', NULL, '官方公开素材，未获商用授权'),
(19, 'DETAIL', 'images/cars/bugatti/tourbillon/detail-1.jpg', 'Tourbillon · 影棚图 1', 1, 'OFFICIAL_WEBSITE', 'https://www.bugatti.com/the-bugatti-models/tourbillon/', NULL, '官方公开素材，未获商用授权'),
(19, 'DETAIL', 'images/cars/bugatti/tourbillon/detail-2.jpg', 'Tourbillon · 影棚图 2', 2, 'OFFICIAL_WEBSITE', 'https://www.bugatti.com/the-bugatti-models/tourbillon/', NULL, '官方公开素材，未获商用授权'),
(19, 'DETAIL', 'images/cars/bugatti/tourbillon/detail-3.jpg', 'Tourbillon · 影棚图 3', 3, 'OFFICIAL_WEBSITE', 'https://www.bugatti.com/the-bugatti-models/tourbillon/', NULL, '官方公开素材，未获商用授权'),
(19, 'DETAIL', 'images/cars/bugatti/tourbillon/detail-4.jpg', 'Tourbillon · 底盘', 4, 'OFFICIAL_WEBSITE', 'https://www.bugatti.com/the-bugatti-models/tourbillon/', NULL, '官方公开素材，未获商用授权'),
(20, 'COVER', 'images/cars/bugatti/w16-mistral/cover.jpg', 'W16 Mistral · 外观', 0, 'OFFICIAL_NEWS', 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', NULL, '官方公开素材，未获商用授权'),
(20, 'DETAIL', 'images/cars/bugatti/w16-mistral/detail-1.jpg', 'W16 Mistral · 细节 1', 1, 'OFFICIAL_NEWS', 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', NULL, '官方公开素材，未获商用授权'),
(20, 'DETAIL', 'images/cars/bugatti/w16-mistral/detail-2.jpg', 'W16 Mistral · 细节 2', 2, 'OFFICIAL_NEWS', 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', NULL, '官方公开素材，未获商用授权'),
(21, 'DETAIL', 'images/cars/bugatti/chiron-super-sport/detail-1.jpg', 'Chiron Super Sport · 活动现场', 0, 'OFFICIAL_MEDIA', 'https://newsroom.bugatti.com/en/models/chiron-super-sport', NULL, '官方公开素材，未获商用授权'),
(21, 'COVER', 'images/cars/bugatti/chiron-super-sport/cover.jpg', 'Chiron Super Sport · 车身细节', 1, 'OFFICIAL_MEDIA', 'https://newsroom.bugatti.com/en/models/chiron-super-sport', NULL, '官方公开素材，未获商用授权'),
(22, 'COVER', 'images/cars/lamborghini/huracan-sterrato/cover.jpg', 'Huracán Sterrato · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/huracan-sterrato', NULL, '官方公开素材，未获商用授权'),
(23, 'COVER', 'images/cars/lamborghini/aventador-svj/cover.jpg', 'Aventador SVJ · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/aventador-svj', NULL, '官方公开素材，未获商用授权'),
(24, 'COVER', 'images/cars/lamborghini/huracan-sto/cover.jpg', 'Huracán STO · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/huracan-sto', NULL, '官方公开素材，未获商用授权')
;

INSERT INTO car_image (car_id,view_type,image_path,alt_text,sort_order,source_type,source_url,author,license)
SELECT s.car_id,s.view_type,s.image_path,s.alt_text,s.sort_order,s.source_type,s.source_url,s.author,s.license
FROM seed_image s
WHERE NOT EXISTS (SELECT 1 FROM car_image i WHERE i.car_id=s.car_id AND i.image_path=s.image_path)
ON DUPLICATE KEY UPDATE id = car_image.id;
DROP TEMPORARY TABLE seed_image;
COMMIT;

-- Phase 7 增量升级。先 USE 目标库，旧流水没有记录的字段保留 NULL。

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='brand' AND column_name='country'
), 'DO 0', 'ALTER TABLE brand ADD COLUMN country VARCHAR(50) NULL');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='category' AND column_name='status'
), 'DO 0', 'ALTER TABLE category ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT ''ENABLED''');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='car' AND column_name='recommended'
), 'DO 0', 'ALTER TABLE car ADD COLUMN recommended TINYINT(1) NOT NULL DEFAULT 1');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='stock_log' AND column_name='operator_id'
), 'DO 0', 'ALTER TABLE stock_log ADD COLUMN operator_id BIGINT UNSIGNED NULL');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='stock_log' AND column_name='stock_before'
), 'DO 0', 'ALTER TABLE stock_log ADD COLUMN stock_before INT NULL');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema=DATABASE() AND table_name='stock_log' AND column_name='stock_after'
), 'DO 0', 'ALTER TABLE stock_log ADD COLUMN stock_after INT NULL');
PREPARE phase7_schema FROM @upgrade;
EXECUTE phase7_schema;
DEALLOCATE PREPARE phase7_schema;

-- 车型资料和公开参考价。按 SKU 与车型名称匹配，保留后台自定义价格。
SET NAMES utf8mb4;
USE apex_motors;
START TRANSACTION;
CREATE TEMPORARY TABLE catalog_reference (
    sku VARCHAR(40) PRIMARY KEY, name VARCHAR(100) NOT NULL,
    old_price DECIMAL(14,2), reference_price DECIMAL(14,2), note VARCHAR(100),
    body_type VARCHAR(30), seats SMALLINT, sort_order INT
) DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO catalog_reference VALUES
('APEX-001', 'SF90 Stradale', 5200000.00, 4988000.00, '2020款中国指导价', '硬顶跑车', 2, 64),
('APEX-002', '296 GTB', 3100000.00, 2988000.00, '中国上市价', '硬顶跑车', 2, 65),
('APEX-003', '12Cilindri', 4800000.00, 5988000.00, '2024年中国硬顶上市价', '硬顶跑车', 2, 66),
('APEX-004', 'Purosangue', 5000000.00, 4988000.00, '2023款中国指导价', '四门跑车', 4, 67),
('APEX-005', 'Revuelto', 6500000.00, 6294994.00, '2023款中国指导价', '硬顶跑车', 2, 68),
('APEX-006', 'Temerario', 3900000.00, 3180000.00, '2026款中国指导价', '硬顶跑车', 2, 69),
('APEX-007', 'Urus SE', 3000000.00, 2971000.00, '2026款中国指导价', 'SUV', 5, 70),
('APEX-008', 'MC20', 2400000.00, 2538800.00, '2024款中国指导价', '硬顶跑车', 2, 71),
('APEX-009', 'GranTurismo Folgore', 1900000.00, 1988000.00, '2023款中国指导价', '硬顶跑车', 4, 72),
('APEX-010', 'Grecale', 850000.00, 1018800.00, '2023款中国Trofeo指导价', 'SUV', 5, 73),
('APEX-011', '750S', 3200000.00, 3488000.00, '中国硬顶指导价', '硬顶跑车', 2, 74),
('APEX-012', 'GTS', 2200000.00, 1691246.40, '2024年英国选装前报价 179,260 GBP · 2025-12-31折算', '硬顶跑车', 2, 75),
('APEX-013', 'Artura', 2500000.00, 2380000.00, '中国上市价', '硬顶跑车', 2, 76),
('APEX-014', 'W1', 18000000.00, 18869200.00, '英国含税约起价 2,000,000 GBP · 2025-12-31折算', '硬顶跑车', 2, 77),
('APEX-015', '911 GT3 RS', 3000000.00, 3009992.00, '2023款中国指导价', '硬顶跑车', 2, 78),
('APEX-016', '911 Turbo S', 2500000.00, 2728000.00, '2025年中国硬顶起价', '硬顶跑车', 2, 79),
('APEX-017', 'Taycan Turbo GT', 1900000.00, 1998000.00, '2024款中国指导价', '轿车', 4, 80),
('APEX-018', 'Panamera Turbo S E-Hybrid', 1800000.00, 1592023.20, '2025款美国建议零售价 226,500 USD · 2025-12-31折算', '掀背车', 4, 81),
('APEX-019', 'Tourbillon', 35000000.00, 31294900.00, '欧洲未税起价 3,800,000 EUR · 2025-12-31折算', '硬顶跑车', 2, 82),
('APEX-020', 'W16 Mistral', 42000000.00, 41177500.00, '欧洲未税价 5,000,000 EUR · 2025-12-31折算', '敞篷跑车', 2, 83),
('APEX-021', 'Chiron Super Sport', 33000000.00, 26353600.00, '欧洲未税起价 3,200,000 EUR · 2025-12-31折算', '硬顶跑车', 2, 84),
('APEX-022', 'Huracán Sterrato', 3600000.00, 1920106.50, '2023款美国建议零售价 273,177 USD · 2025-12-31折算', '硬顶跑车', 2, 85),
('APEX-023', 'Aventador SVJ', 8500000.00, 7559285.00, '中国硬顶上市价', '硬顶跑车', 2, 86),
('APEX-024', 'Huracán STO', 4300000.00, 3900000.00, '中国建议零售价', '硬顶跑车', 2, 87);
UPDATE car c JOIN catalog_reference r ON c.sku=r.sku AND c.name=r.name
SET c.price=r.reference_price, c.price_note=r.note, c.version=c.version+1
WHERE c.price_note='演示参考价，非官方报价' AND c.price IN (r.old_price,r.reference_price);
UPDATE car c JOIN catalog_reference r ON c.sku=r.sku AND c.name=r.name
SET c.seats=r.seats, c.version=c.version+1
WHERE c.seats IS NULL;
INSERT INTO car_spec (car_id,group_name,spec_key,spec_label,spec_value,sort_order)
SELECT c.id,'车身','BODY_TYPE','车身类型',r.body_type,r.sort_order
FROM car c JOIN catalog_reference r ON c.sku=r.sku AND c.name=r.name
ON DUPLICATE KEY UPDATE id=car_spec.id;
DROP TEMPORARY TABLE catalog_reference;
COMMIT;


SET NAMES utf8mb4;
USE apex_motors;

-- 14. 车型对比，按加入顺序恢复同一用户的选择
CREATE TABLE IF NOT EXISTS comparison_item (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  car_id BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_compare_user_car (user_id, car_id),
  KEY idx_compare_user_order (user_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 仅替换原有的数量范围约束。已有清单和订单明细保留原值。
SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.check_constraints
    WHERE constraint_schema=DATABASE() AND constraint_name='chk_garage_quantity'
      AND LOWER(check_clause) LIKE '%between%3%'
), 'ALTER TABLE garage_item DROP CHECK chk_garage_quantity, ADD CONSTRAINT chk_garage_quantity_positive CHECK (quantity > 0)', 'DO 0');
PREPARE quantity_upgrade FROM @upgrade;
EXECUTE quantity_upgrade;
DEALLOCATE PREPARE quantity_upgrade;

-- 仅替换原有的数量范围约束。已有清单和订单明细保留原值。
SET @upgrade = IF(EXISTS (
    SELECT 1 FROM information_schema.check_constraints
    WHERE constraint_schema=DATABASE() AND constraint_name='chk_order_item_quantity'
      AND LOWER(check_clause) LIKE '%between%3%'
), 'ALTER TABLE sales_order_item DROP CHECK chk_order_item_quantity, ADD CONSTRAINT chk_order_item_quantity_positive CHECK (quantity > 0)', 'DO 0');
PREPARE quantity_upgrade FROM @upgrade;
EXECUTE quantity_upgrade;
DEALLOCATE PREPARE quantity_upgrade;

-- Import checks. Expected: 14, 6, 30, 24, 85, 80.
SELECT DATABASE() AS database_name,
       (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()) AS tables_count,
       (SELECT COUNT(*) FROM brand) AS brands,
       (SELECT COUNT(*) FROM category) AS categories,
       (SELECT COUNT(*) FROM car) AS cars,
       (SELECT COUNT(*) FROM car_spec) AS specs,
       (SELECT COUNT(*) FROM car_image) AS images;

-- Each count should be zero.
SELECT
  (SELECT COUNT(*) FROM category k LEFT JOIN category p ON p.id=k.parent_id
   WHERE k.level=2 AND (p.id IS NULL OR p.level<>1)) AS invalid_parents,
  (SELECT COUNT(*) FROM car c LEFT JOIN brand b ON b.id=c.brand_id
   LEFT JOIN category k ON k.id=c.category_id
   LEFT JOIN car_image i ON i.car_id=c.id AND i.image_path=c.cover_image
   WHERE b.id IS NULL OR k.id IS NULL OR k.level<>2 OR i.id IS NULL) AS invalid_cars,
  (SELECT COUNT(*) FROM car_spec s LEFT JOIN car c ON c.id=s.car_id WHERE c.id IS NULL) AS orphan_specs,
  (SELECT COUNT(*) FROM car_image i LEFT JOIN car c ON c.id=i.car_id WHERE c.id IS NULL) AS orphan_images;
