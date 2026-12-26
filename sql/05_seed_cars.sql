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
