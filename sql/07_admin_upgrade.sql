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
