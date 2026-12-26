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
