-- Phase 1 homepage baseline. Run once in an EMPTY initialized database.
START TRANSACTION;
INSERT INTO brand (id,code,name,name_en,sort_order,status) VALUES
(1,'ferrari','法拉利','Ferrari',1,'ENABLED'),
(2,'lamborghini','兰博基尼','Lamborghini',2,'ENABLED'),
(3,'maserati','玛莎拉蒂','Maserati',3,'ENABLED'),
(4,'mclaren','迈凯伦','McLaren',4,'ENABLED'),
(5,'porsche','保时捷','Porsche',5,'ENABLED'),
(6,'bugatti','布加迪','Bugatti',6,'ENABLED');
INSERT INTO car (id,sku,brand_id,category_id,name,price,power_type,cover_image,stock,status,sort_order,production_status) VALUES
(1,'APEX-001',1,9,'SF90 Stradale',5200000.00,'HYBRID','images/cars/ferrari/sf90-stradale/cover.jpg',3,'ON_SALE',1,'IN_PRODUCTION'),
(2,'APEX-002',1,9,'296 GTB',3100000.00,'HYBRID','images/cars/ferrari/296-gtb/front.jpg',3,'ON_SALE',102,'IN_PRODUCTION'),
(3,'APEX-003',1,20,'12Cilindri',4800000.00,'GASOLINE','images/cars/ferrari/12cilindri/cover.jpg',3,'ON_SALE',103,'IN_PRODUCTION'),
(4,'APEX-004',1,16,'Purosangue',5000000.00,'GASOLINE','images/cars/ferrari/purosangue/cover.jpg',3,'ON_SALE',104,'IN_PRODUCTION'),
(5,'APEX-005',2,12,'Revuelto',6500000.00,'HYBRID','images/cars/lamborghini/revuelto/rear.jpg',3,'ON_SALE',2,'IN_PRODUCTION'),
(6,'APEX-006',2,9,'Temerario',3900000.00,'HYBRID','images/cars/lamborghini/temerario/cover.jpg',3,'ON_SALE',106,'IN_PRODUCTION'),
(7,'APEX-007',2,16,'Urus SE',3000000.00,'HYBRID','images/cars/lamborghini/urus-se/front.jpg',3,'ON_SALE',107,'IN_PRODUCTION'),
(8,'APEX-008',3,8,'MC20',2400000.00,'GASOLINE','images/cars/maserati/mc20/side.jpg',3,'ON_SALE',3,'IN_PRODUCTION'),
(9,'APEX-009',3,20,'GranTurismo Folgore',1900000.00,'ELECTRIC','images/cars/maserati/granturismo-folgore/side.jpg',3,'ON_SALE',109,'IN_PRODUCTION'),
(10,'APEX-010',3,21,'Grecale',850000.00,'GASOLINE','images/cars/maserati/grecale/side.jpg',3,'ON_SALE',110,'IN_PRODUCTION'),
(11,'APEX-011',4,8,'750S',3200000.00,'GASOLINE','images/cars/mclaren/750s/cover.jpg',3,'ON_SALE',4,'IN_PRODUCTION'),
(12,'APEX-012',4,20,'GTS',2200000.00,'GASOLINE','images/cars/mclaren/gts/cover.jpg',3,'ON_SALE',112,'IN_PRODUCTION'),
(13,'APEX-013',4,9,'Artura',2500000.00,'HYBRID','images/cars/mclaren/artura/cover.jpg',3,'ON_SALE',113,'IN_PRODUCTION'),
(14,'APEX-014',4,12,'W1',18000000.00,'HYBRID','images/cars/mclaren/w1/cover.jpg',3,'ON_SALE',114,'IN_PRODUCTION'),
(15,'APEX-015',5,18,'911 GT3 RS',3000000.00,'GASOLINE','images/cars/porsche/911-gt3-rs/cover.jpg',3,'ON_SALE',5,'IN_PRODUCTION'),
(16,'APEX-016',5,8,'911 Turbo S',2500000.00,'HYBRID','images/cars/porsche/911-turbo-s/front.jpg',3,'ON_SALE',116,'IN_PRODUCTION'),
(17,'APEX-017',5,15,'Taycan Turbo GT',1900000.00,'ELECTRIC','images/cars/porsche/taycan-turbo-gt/cover.jpg',3,'ON_SALE',117,'IN_PRODUCTION'),
(18,'APEX-018',5,15,'Panamera Turbo S E-Hybrid',1800000.00,'HYBRID','images/cars/porsche/panamera-turbo-s-e-hybrid/cover.jpg',3,'ON_SALE',118,'IN_PRODUCTION'),
(19,'APEX-019',6,12,'Tourbillon',35000000.00,'HYBRID','images/cars/bugatti/tourbillon/cover.jpg',3,'ON_SALE',6,'IN_PRODUCTION'),
(20,'APEX-020',6,11,'W16 Mistral',42000000.00,'GASOLINE','images/cars/bugatti/w16-mistral/cover.jpg',3,'ON_SALE',120,'IN_PRODUCTION'),
(21,'APEX-021',6,12,'Chiron Super Sport',33000000.00,'GASOLINE','images/cars/bugatti/chiron-super-sport/detail-1.jpg',3,'ON_SALE',121,'DISCONTINUED');
COMMIT;
