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
