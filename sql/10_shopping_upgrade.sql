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
