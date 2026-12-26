-- 已有 Phase 7 数据库使用本文件。以 SKU 定位车型，避免占用管理员已使用的 ID。
SET NAMES utf8mb4;
USE apex_motors;
START TRANSACTION;
CREATE TEMPORARY TABLE phase8_cars LIKE car;
INSERT INTO phase8_cars (id,sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at) VALUES
(22, 'APEX-022', 2, 8, 'Huracán Sterrato', NULL, NULL, NULL, 'Huracán Sterrato 搭载 V10 5.2 L 发动机，采用四轮驱动。', 'images/cars/lamborghini/huracan-sterrato/cover.jpg', 3600000.00, 'GASOLINE', NULL, 449, 560, 3.4, 260, '四轮驱动', NULL, 3, 'ON_SALE', 122, 'https://www.lamborghini.com/en-en/history/huracan-sterrato', '2026-12-26'),
(23, 'APEX-023', 2, 12, 'Aventador SVJ', NULL, NULL, NULL, 'Aventador SVJ 搭载 V12 6498 cm³ 发动机，采用四轮驱动。', 'images/cars/lamborghini/aventador-svj/cover.jpg', 8500000.00, 'GASOLINE', NULL, 566, 720, 2.8, NULL, '四轮驱动', NULL, 3, 'ON_SALE', 123, 'https://www.lamborghini.com/en-en/history/aventador-svj', '2026-12-26'),
(24, 'APEX-024', 2, 18, 'Huracán STO', NULL, NULL, NULL, 'Huracán STO 搭载 V10 发动机，采用后轮驱动。', 'images/cars/lamborghini/huracan-sto/cover.jpg', 4300000.00, 'GASOLINE', NULL, 470, 565, 3.0, 310, '后轮驱动', NULL, 3, 'ON_SALE', 124, 'https://www.lamborghini.com/en-en/history/huracan-sto', '2026-12-26');
CREATE TEMPORARY TABLE phase8_guard (id INT PRIMARY KEY);
INSERT INTO phase8_guard VALUES (1);
-- 临时表主键冲突会终止批处理，避免将厂商资料绑定到其他商品。
INSERT INTO phase8_guard SELECT 1 FROM phase8_cars s
LEFT JOIN brand b ON b.id=s.brand_id
LEFT JOIN category k ON k.id=s.category_id
LEFT JOIN car c ON c.sku=s.sku
WHERE b.code IS NULL OR b.code<>'lamborghini' OR k.level IS NULL OR k.level<>2
   OR k.code<>CASE s.category_id WHEN 8 THEN 'SUPERCARS_MODERN'
        WHEN 12 THEN 'HYPERCARS_FLAGSHIP' WHEN 18 THEN 'PERFORMANCE_TRACK' END
   OR (c.id IS NOT NULL AND (c.brand_id<>s.brand_id OR c.name<>s.name));
INSERT INTO phase8_guard SELECT 1 FROM (SELECT COUNT(*) AS n FROM car
    WHERE (id=7 AND sku='APEX-007') OR (id=17 AND sku='APEX-017')) ids WHERE ids.n<>2;
INSERT INTO car (sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at)
SELECT sku,brand_id,category_id,name,series,model_year,production_status,summary,cover_image,price,power_type,max_power_ps,max_power_kw,max_torque_nm,acceleration_0_100,top_speed_kmh,drive_type,seats,stock,status,sort_order,source_url,verified_at FROM phase8_cars ORDER BY id
ON DUPLICATE KEY UPDATE id=car.id;
CREATE TEMPORARY TABLE phase8_specs LIKE car_spec;
INSERT INTO phase8_specs (car_id,group_name,spec_key,spec_label,spec_value,unit,sort_order,remarks) VALUES
(22, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V10 5.2 L', NULL, 55, NULL),
(22, '性能', 'POWER_ORIGINAL', '原始功率', '610', 'CV', 56, NULL),
(23, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V12 6498 cm³', NULL, 57, NULL),
(23, '性能', 'POWER_ORIGINAL', '原始功率', '770', 'CV', 58, NULL),
(23, '性能', 'SPEED_CONDITION', '极速条件', '>350 km/h', NULL, 59, NULL),
(24, '动力系统', 'POWERTRAIN', '发动机与电机配置', 'V10', NULL, 60, NULL),
(24, '性能', 'POWER_ORIGINAL', '原始功率', '640', 'CV', 61, NULL),
(7, '车身', 'BODY_TYPE', '车身类型', 'SUV', NULL, 62, NULL),
(17, '车身', 'BODY_TYPE', '车身类型', '轿车', NULL, 63, NULL);
INSERT INTO car_spec (car_id,group_name,spec_key,spec_label,spec_value,unit,sort_order,remarks)
SELECT c.id,s.group_name,s.spec_key,s.spec_label,s.spec_value,s.unit,s.sort_order,s.remarks
FROM phase8_specs s JOIN car c ON c.sku=CONCAT('APEX-',LPAD(s.car_id,3,'0'))
ON DUPLICATE KEY UPDATE id=car_spec.id;
CREATE TEMPORARY TABLE phase8_images LIKE car_image;
INSERT INTO phase8_images (car_id,view_type,image_path,alt_text,sort_order,source_type,source_url,author,license) VALUES
(22, 'COVER', 'images/cars/lamborghini/huracan-sterrato/cover.jpg', 'Huracán Sterrato · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/huracan-sterrato', NULL, '官方公开素材，未获商用授权'),
(23, 'COVER', 'images/cars/lamborghini/aventador-svj/cover.jpg', 'Aventador SVJ · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/aventador-svj', NULL, '官方公开素材，未获商用授权'),
(24, 'COVER', 'images/cars/lamborghini/huracan-sto/cover.jpg', 'Huracán STO · 外观', 0, 'OFFICIAL_WEBSITE', 'https://www.lamborghini.com/en-en/history/huracan-sto', NULL, '官方公开素材，未获商用授权');
INSERT INTO car_image (car_id,view_type,image_path,alt_text,sort_order,source_type,source_url,author,license)
SELECT c.id,s.view_type,s.image_path,s.alt_text,s.sort_order,s.source_type,s.source_url,s.author,s.license
FROM phase8_images s JOIN car c ON c.sku=CONCAT('APEX-',LPAD(s.car_id,3,'0'))
WHERE c.cover_image=s.image_path
ON DUPLICATE KEY UPDATE id=car_image.id;
DROP TEMPORARY TABLE phase8_guard,phase8_specs,phase8_cars,phase8_images;
COMMIT;
