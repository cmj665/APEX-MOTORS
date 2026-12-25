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
