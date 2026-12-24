const brands = ['Ferrari','Lamborghini','Maserati','McLaren','Porsche','Bugatti'];

const categories = {SUPERCARS:['经典超跑','现代超跑','混动超跑','纯电超跑'],HYPERCARS:['限量超跑','旗舰超跑','赛道专属','定制收藏'],PERFORMANCE:['性能轿跑','性能轿车','性能SUV','赛道版'],LUXURY:['豪华轿车','豪华GT','豪华SUV','旗舰定制'],CLASSICS:['古董车','经典跑车','纪念版','经典赛车'],ACCESSORIES:['轮毂轮胎','碳纤维','内饰座椅','品牌周边']};

const raw = [
  ['Ferrari','SF90 Stradale', '混动超跑',520,'混动'],
  ['Ferrari','296 GTB','混动超跑',310,'混动'],
  ['Ferrari','12Cilindri','豪华GT',480,'燃油'],
  ['Ferrari','Purosangue','豪华SUV',500,'燃油'],
  ['Lamborghini','Revuelto','混动超跑',650,'混动'],
  ['Lamborghini','Temerario','混动超跑',390,'混动'],
  ['Lamborghini','Urus SE','性能SUV',300,'混动'],
  ['Maserati','MC20','现代超跑',240,'燃油'],
  ['Maserati','GranTurismo Folgore','豪华GT',190,'纯电'],
  ['Maserati','Grecale','豪华SUV',85,'燃油'],
  ['McLaren','750S','现代超跑',320,'燃油'],
  ['McLaren','GTS','豪华GT',220,'燃油'],
  ['McLaren','Artura','混动超跑',250,'混动'],
  ['McLaren','W1','旗舰超跑',1800,'混动'],
  ['Porsche','911 GT3 RS','赛道版',300,'燃油'],
  ['Porsche','911 Turbo S','性能轿跑',250,'燃油'],
  ['Porsche','Taycan Turbo GT','性能轿车',190,'纯电'],
  ['Porsche','Panamera Turbo S E-Hybrid','性能轿车',180,'混动'],
  ['Bugatti','Tourbillon','旗舰超跑',3500,'混动'],
  ['Bugatti','W16 Mistral','限量超跑',4200,'燃油'],
  ['Bugatti','Chiron Super Sport','旗舰超跑',3300,'燃油']
];

// 以原车型 ID 关联展示资料，独立于已保存的库存和价格。
const vehicleMedia = {
  1: {
    folder: 'images/cars/ferrari/sf90-stradale/',
    intro: 'SF90 Stradale 将双涡轮增压 V8 与三台电机组合，是法拉利首款量产插电式混合动力车型。',
    power: '1000 cv', acceleration: '2.5', speed: '340',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://www.ferrari.com/en-EN/auto/sf90-stradale', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'front.jpg', label: '前视', source: 'https://www.ferrari.com/en-EN/auto/sf90-stradale', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.ferrari.com/en-EN/auto/sf90-stradale', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.ferrari.com/en-EN/auto/sf90-stradale', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  2: {
    folder: 'images/cars/ferrari/296-gtb/',
    intro: '296 GTB 采用夹角 120° 的双涡轮增压 V6 和电机，车身线条从座舱向后轮拱延伸。',
    power: '830 cv', acceleration: '2.9', speed: '>330',
    photos: [
      { file: 'front.jpg', label: '前视', source: 'https://www.ferrari.com/en-EN/auto/296-gtb', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '外观', source: 'https://www.ferrari.com/en-EN/auto/296-gtb', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.ferrari.com/en-EN/auto/296-gtb', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.ferrari.com/en-EN/auto/296-gtb', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  3: {
    folder: 'images/cars/ferrari/12cilindri/',
    intro: '12Cilindri 以 6.5 升自然吸气 V12 为核心，长车头与后移的座舱延续了前置发动机 GT 的比例。',
    power: '830 cv', acceleration: '2.9', speed: '>340',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'front.jpg', label: '前视', source: 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.ferrari.com/en-EN/auto/ferrari-12cilindri', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  4: {
    folder: 'images/cars/ferrari/purosangue/',
    intro: 'Purosangue 将前中置 V12 与后置变速箱组合，在四门车身中保留了法拉利的动力布局。',
    power: '725 cv', acceleration: '3.3', speed: '>310',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'front.jpg', label: '前视', source: 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.ferrari.com/en-EN/auto/ferrari-purosangue', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  5: {
    folder: 'images/cars/lamborghini/revuelto/',
    intro: 'Revuelto 搭载 6.5 升自然吸气 V12 与三台电机，车尾的高位排气和灯组勾勒出鲜明的轮廓。',
    power: '1015 CV', acceleration: '2.5', speed: '>350',
    photos: [
      { file: 'rear.jpg', label: '赛道后视', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '外观', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'front.jpg', label: '前视', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'side.jpg', label: '侧视', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.lamborghini.com/en-en/models/revuelto', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  6: {
    folder: 'images/cars/lamborghini/temerario/',
    intro: 'Temerario 将 4.0 升双涡轮增压 V8 与三台电机组合，六边形日间行车灯是其外观特征。',
    power: '920 CV', acceleration: '2.7', speed: '343',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'front.jpg', label: '前视', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'side.jpg', label: '侧视', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'rear.jpg', label: '后视', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.lamborghini.com/en-en/models/temerario', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  7: {
    folder: 'images/cars/lamborghini/urus-se/',
    intro: 'Urus SE 以双涡轮增压 V8 和电机驱动，结合了高性能动力系统与 SUV 的空间。',
    power: '800 CV', acceleration: '3.4', speed: '312',
    photos: [
      { file: 'front.jpg', label: '前视', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '外观', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'side.jpg', label: '侧视', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'rear.jpg', label: '后视', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'interior.jpg', label: '内饰', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://www.lamborghini.com/en-en/models/urus/urus-se', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  8: {
    folder: 'images/cars/maserati/mc20/',
    intro: 'MC20 采用 3.0 升 Nettuno 双涡轮增压 V6，低矮的车身与上扬的车门构成鲜明的侧面轮廓。',
    power: '630 hp', acceleration: '<2.9', speed: '>325',
    photos: [
      { file: 'side.jpg', label: '侧视', source: 'https://www.maserati.com/global/en/models/mc20', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  9: {
    folder: 'images/cars/maserati/granturismo-folgore/',
    intro: 'GranTurismo Folgore 是纯电动 GT，三台电机为长途旅行和快速加速提供动力。',
    power: '761 cv', acceleration: '2.7', speed: '325',
    photos: [
      { file: 'side.jpg', label: '侧视', source: 'https://www.maserati.com/global/en/models/granturismo', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:Maserati_GranTurismo_Folgore_2025.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:Maserati_GranTurismo_Folgore_2025_1.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
    ]
  },
  10: {
    folder: 'images/cars/maserati/grecale/',
    intro: '此处展示 Grecale Trofeo 版本，搭载 3.0 升 Nettuno V6。性能数据对应 Trofeo 配置。',
    power: '530 cv', acceleration: '3.5', speed: '320',
    photos: [
      { file: 'side.jpg', label: 'Trofeo 外观 1', source: 'https://www.maserati.com/global/en/models/grecale', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: 'Trofeo 外观 2', source: 'https://commons.wikimedia.org/wiki/File:2023_Maserati_Grecale_Trofeo.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'front.jpg', label: 'Trofeo 外观 3', source: 'https://commons.wikimedia.org/wiki/File:Maserati_Grecale_Trofeo_1X7A6386.jpg', credit: 'CC BY-SA 4.0 · Alexander Migl' },
    ]
  },
  11: {
    folder: 'images/cars/mclaren/750s/',
    intro: '750S 采用 4.0 升双涡轮增压 V8，宽大的车身进气口和轻量化座舱体现了它的超跑定位。',
    power: '750 PS', acceleration: '', speed: '',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:2023_McLaren_750S_1.jpg', credit: 'CC0 · Calreyn88' },
      { file: 'rear.jpg', label: '后视', source: 'https://commons.wikimedia.org/wiki/File:McLaren_750S_%28Rear%29.jpg', credit: 'CC BY-SA 4.0 · Aos.1905' },
      { file: 'interior.jpg', label: '内饰', source: 'https://commons.wikimedia.org/wiki/File:Interior_of_a_McLaren_750S_%28Japanese_specification%29.jpg', credit: 'CC BY-SA 4.0 · Aos.1905' },
    ]
  },
  12: {
    folder: 'images/cars/mclaren/gts/',
    intro: 'GTS 将 4.0 升双涡轮增压 V8 与适合长途出行的座舱布局结合，兼顾性能与旅行需求。',
    power: '635 PS', acceleration: '', speed: '326.7',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:McLaren_GTS.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:McLaren_GTS_%28front_view%29_at_Japan_Mobility_Show_Kansai_2025.jpg', credit: 'CC BY-SA 4.0 · Aos.1905' },
      { file: 'rear.jpg', label: '后视', source: 'https://commons.wikimedia.org/wiki/File:McLaren_GTS,_Frankfurt_am_Main_%28P1032579%29.jpg', credit: 'CC BY-SA 4.0 · Matti Blume' },
      { file: 'interior.jpg', label: '内饰', source: 'https://commons.wikimedia.org/wiki/File:Interior_of_McLaren_GTS_at_Japan_Mobility_Show_Kansai_2025.jpg', credit: 'CC BY-SA 4.0 · Aos.1905' },
    ]
  },
  13: {
    folder: 'images/cars/mclaren/artura/',
    intro: 'Artura 以 3.0 升双涡轮增压 V6 搭配轴向磁通电机，采用插电式混合动力系统。',
    power: '680 PS', acceleration: '2.9', speed: '330',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:2021_McLaren_Artura_%281%29.jpg', credit: 'CC BY-SA 4.0 · Liam Walker' },
      { file: 'rear.jpg', label: '展车', source: 'https://commons.wikimedia.org/wiki/File:McLaren_Artura_IAA_2021_1X7A0137.jpg', credit: 'CC BY-SA 4.0 · Alexander Migl' },
      { file: 'interior.jpg', label: '内饰', source: 'https://commons.wikimedia.org/wiki/File:McLaren_Artura_IAA_2021_1X7A0135.jpg', credit: 'CC BY-SA 4.0 · Alexander Migl' },
    ]
  },
  14: {
    folder: 'images/cars/mclaren/w1/',
    intro: 'W1 将双涡轮增压 V8 与电机结合，车身下方与尾部的空气动力学设计服务于高速行驶。',
    power: '1275 PS', acceleration: '2.7', speed: '350',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:2024_McLaren_W1_SP25.jpg', credit: 'CC BY-SA 4.0 · MrWalkr' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:2025_McLaren_W1_FOS25.jpg', credit: 'CC BY-SA 4.0 · MrWalkr' },
    ]
  },
  15: {
    folder: 'images/cars/porsche/911-gt3-rs/',
    intro: '911 GT3 RS 搭载 4.0 升自然吸气水平对置六缸发动机和七速 PDK，宽大的尾翼突出赛道取向。',
    power: '386 kW', acceleration: '3.2', speed: '296',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:Porsche_992_GT3_RS_DSC_9055.jpg', credit: 'CC BY-SA 4.0 · Alexander Migl' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:Porsche_992_GT3_RS_MYLE_Festival_2025_DSC_9586_%28cropped%29.jpg', credit: 'CC BY-SA 4.0 · Alexander Migl' },
      { file: 'rear.jpg', label: '后视', source: 'https://commons.wikimedia.org/wiki/File:Porsche_911_GT3_RS_%282022%29_1X7A7164.jpg', credit: 'CC BY-SA 4.0 · Alexander-93' },
    ]
  },
  16: {
    folder: 'images/cars/porsche/911-turbo-s/',
    intro: '911 Turbo S 采用 3.6 升水平对置六缸发动机与 T-Hybrid 系统，配备两台电动废气涡轮增压器。',
    power: '523 kW', acceleration: '2.5', speed: '322',
    photos: [
      { file: 'front.jpg', label: '前视', source: 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '外观', source: 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'side.jpg', label: '侧视', source: 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://newsroom.porsche.com/zh/product/Press-kits/%E5%85%A8%E6%96%B0%E4%BF%9D%E6%97%B6%E6%8D%B7-911-Turbo-S/%E6%A6%82%E8%BF%B0.html', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  17: {
    folder: 'images/cars/porsche/taycan-turbo-gt/',
    intro: 'Taycan Turbo GT 是纯电动性能轿车。此处采用标准版数据，Weissach 版本的加速与极速有所不同。',
    power: '815 kW（峰值）', acceleration: '2.3', speed: '290',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT_Weissach.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT_Weissach_%2822690%29.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'rear.jpg', label: '后视', source: 'https://commons.wikimedia.org/wiki/File:2024_Porsche_Taycan_Turbo_GT.jpg', credit: 'CC BY-SA 4.0 · Calreyn88' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://commons.wikimedia.org/wiki/File:2025_Porsche_Taycan_Turbo_GT_-_01.jpg', credit: 'CC BY-SA 4.0 · Oleg Yunakov' },
    ]
  },
  18: {
    folder: 'images/cars/porsche/panamera-turbo-s-e-hybrid/',
    intro: 'Panamera Turbo S E-Hybrid 将 4.0 升双涡轮增压 V8 与变速箱内的电机结合，提供插电式混合动力。',
    power: '575 kW', acceleration: '', speed: '202 mph',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://commons.wikimedia.org/wiki/File:Porsche_Panamera_Turbo_S_E-Hybrid_%2854375467911%29.jpg', credit: 'CC BY-SA 2.0 · Alexandre Prevot (Flickr)' },
      { file: 'front.jpg', label: '前视', source: 'https://commons.wikimedia.org/wiki/File:Porsche_Panamera_Turbo_S_E-Hybrid_%2854389762887%29.jpg', credit: 'CC BY-SA 2.0 · Alexandre Prevot (Flickr)' },
      { file: 'detail-1.jpg', label: '行驶画面', source: 'https://newsroom.porsche.com/en_US/products/porsche-panamera-turbo-s-e-hybrid-and-panamera-gts-36871.html', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  19: {
    folder: 'images/cars/bugatti/tourbillon/',
    intro: 'Tourbillon 采用 8.3 升自然吸气 V16 和三台电机。显示的车速为限速值，使用 Speed Key 可达 445 km/h。',
    power: '1800 hp', acceleration: '2.0', speed: '380',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://www.bugatti.com/the-bugatti-models/tourbillon/', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '影棚图 1', source: 'https://www.bugatti.com/the-bugatti-models/tourbillon/', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-2.jpg', label: '影棚图 2', source: 'https://www.bugatti.com/the-bugatti-models/tourbillon/', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-3.jpg', label: '影棚图 3', source: 'https://www.bugatti.com/the-bugatti-models/tourbillon/', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-4.jpg', label: '底盘', source: 'https://www.bugatti.com/the-bugatti-models/tourbillon/', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  20: {
    folder: 'images/cars/bugatti/w16-mistral/',
    intro: 'W16 Mistral 是采用四涡轮增压 W16 的敞篷跑车。最高车速对应 Top Speed 模式。',
    power: '1177 kW', acceleration: '2.4', speed: '420',
    photos: [
      { file: 'cover.jpg', label: '外观', source: 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-1.jpg', label: '细节 1', source: 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'detail-2.jpg', label: '细节 2', source: 'https://newsroom.bugatti.com/en/press-releases/bugatti-w16-mistral-the-ultimate-roadster', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
  21: {
    folder: 'images/cars/bugatti/chiron-super-sport/',
    intro: 'Chiron Super Sport 采用 8.0 升四涡轮增压 W16，修长的车尾服务于高速行驶。最高车速对应 Top Speed 模式。',
    power: '1177 kW', acceleration: '2.4', speed: '440',
    photos: [
      { file: 'detail-1.jpg', label: '活动现场', source: 'https://newsroom.bugatti.com/en/models/chiron-super-sport', credit: '官方公开素材，课程教学演示用；未获商用授权' },
      { file: 'cover.jpg', label: '车身细节', source: 'https://newsroom.bugatti.com/en/models/chiron-super-sport', credit: '官方公开素材，课程教学演示用；未获商用授权' },
    ]
  },
};
