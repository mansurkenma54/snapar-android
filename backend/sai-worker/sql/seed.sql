-- Snapar D1 seed data
-- Transcribed from app/src/main/java/kz/snapar/app/data/SampleData.kt
-- Images are served from R2 via the worker: /media/places/<name>.jpg
-- created_at is a fixed literal for all seeded rows.

-- (D1 does not support explicit transactions; statements run atomically per batch)

-- ============================================================
-- places (12)
-- ============================================================
INSERT INTO places (
  id, name_kk, name_ru, name_en, region_kk, region_ru, region_en,
  description_kk, description_ru, description_en, image_url, rating, trust_score,
  distance_km, travel_minutes, average_cost,
  best_season_kk, best_season_ru, best_season_en,
  difficulty_kk, difficulty_ru, difficulty_en,
  recommendation_kk, recommendation_ru, recommendation_en, latitude, longitude,
  w_temperature, w_condition_kk, w_condition_ru, w_condition_en,
  w_humidity, w_wind_kmh, w_pressure, w_sunrise, w_sunset
) VALUES
(1,
 'Көлсай көлдері','Кольсайские озёра','Kolsai Lakes',
 'Алматы облысы','Алматинская область','Almaty Region',
 'Тянь-Шань тауларындағы үш мөлдір көл. Қарағайлы орман, салқын ауа және тыныш жаяу бағыттар бір сапарда тоғысады.','Три прозрачных озера в горах Тянь-Шаня. Сосновый лес, прохладный воздух и спокойные пешие маршруты.','Three crystal lakes in the Tian Shan mountains, surrounded by pine forest and peaceful hiking trails.',
 'https://snapar-sai.snapar.workers.dev/media/places/kolsay.jpg',4.9,98,
 280,240,15000,
 'Мамыр – қыркүйек','Май – сентябрь','May – September',
 'Орташа','Средняя','Moderate',
 'Сіз тау мен көл бағыттарын жиі ұнатасыз.','Вы часто выбираете горы и озёра.','You often like mountain and lake destinations.',42.991,78.325,
 18,'Ашық','Ясно','Clear',
 48,9,1016,'05:18','20:37'),
(2,
 'Медеу','Медеу','Medeu',
 'Алматы','Алматы','Almaty',
 'Әлемге әйгілі биік таудағы мұз айдыны және Шымбұлаққа бастайтын қақпа. Қалаға жақын бір күндік белсенді демалыс.','Всемирно известный высокогорный каток и ворота к Шымбулаку. Активный отдых рядом с городом.','A world-famous high-altitude ice rink and the gateway to Shymbulak, perfect for an active day trip.',
 'https://snapar-sai.snapar.workers.dev/media/places/medeu.jpg',4.8,96,
 25,45,8000,
 'Жыл бойы','Круглый год','All year',
 'Жеңіл','Лёгкая','Easy',
 'Алматыдан тез жететін weekend бағыты.','Быстрый маршрут выходного дня из Алматы.','A quick weekend escape from Almaty.',43.157,77.059,
 12,'Бұлтты','Облачно','Cloudy',
 61,12,1009,'05:20','20:34'),
(3,
 'Үлкен Алматы көлі','Большое Алматинское озеро','Big Almaty Lake',
 'Іле Алатауы','Иле-Алатау','Ile-Alatau',
 'Алматы маңындағы көгілдір альпі көлі. Таңғы уақытта су түсі мен тау көрінісі ерекше әсер береді.','Бирюзовое альпийское озеро рядом с Алматы. Особенно красиво ранним утром.','A turquoise alpine lake near Almaty, most spectacular in the early morning.',
 'https://snapar-sai.snapar.workers.dev/media/places/big_almaty_lake.jpg',4.9,97,
 35,70,10000,
 'Маусым – қазан','Июнь – октябрь','June – October',
 'Орташа','Средняя','Moderate',
 'Сіз фото орындарын сақтадыңыз.','Вы сохраняли места для фотосъёмки.','You saved photography spots.',43.050,76.986,
 15,'Күн ашық','Солнечно','Sunny',
 43,8,1013,'05:17','20:38'),
(4,
 'Шарын шатқалы','Чарынский каньон','Charyn Canyon',
 'Алматы облысы','Алматинская область','Almaty Region',
 'Миллиондаған жыл қалыптасқан қызыл жартастар мекені. Күн батар шақтағы бағыт фотографтар үшін таптырмас орын.','Красные скалы, сформированные миллионами лет. Идеальное место для фотографов на закате.','Red rock formations shaped over millions of years, spectacular at sunset.',
 'https://snapar-sai.snapar.workers.dev/media/places/charyn.jpg',4.8,95,
 195,180,12000,
 'Сәуір – қазан','Апрель – октябрь','April – October',
 'Орташа','Средняя','Moderate',
 'Adventure және фото бағыттарына сай.','Подходит для приключений и фотосъёмки.','Matches your adventure and photography interests.',43.350,79.080,
 24,'Құрғақ','Сухо','Dry',
 28,18,1004,'05:11','20:29'),
(5,
 'Ақмешіт үңгірі','Пещера Акмешит','Akmeshit Cave',
 'Түркістан облысы','Туркестанская область','Turkistan Region',
 'Күмбезі ашық, ішінде шағын тоғайы бар алып табиғи үңгір. Аңыз бен ерекше акустика тоғысқан жасырын орын.','Огромная природная пещера с открытым куполом и рощей внутри. Скрытое место с легендами и особой акустикой.','A vast natural cave with an open dome and a small grove inside, rich in legends and unique acoustics.',
 'https://snapar-sai.snapar.workers.dev/media/places/akmeshit.jpg',4.7,93,
 690,600,24000,
 'Наурыз – қараша','Март – ноябрь','March – November',
 'Жеңіл','Лёгкая','Easy',
 'Hidden Kazakhstan топтамасынан.','Из подборки Hidden Kazakhstan.','From the Hidden Kazakhstan collection.',42.358,69.660,
 27,'Жылы','Тепло','Warm',
 31,11,1007,'05:32','20:41'),
(7,
 'Бурабай ұлттық паркі','Нацпарк Бурабай','Burabay National Park',
 'Ақмола облысы','Акмолинская область','Akmola Region',
 'Қарағай орманы мен мөлдір көлдер арасындағы «Қазақстанның Швейцариясы». Оқжетпес тауы, Жұмбақтас тасы — таптырмас табиғат көрінісі.','«Швейцария Казахстана» среди сосновых лесов и прозрачных озёр. Скалы Окжетпес и Жумбактас — неповторимые природные памятники.','Kazakhstan''s ''Switzerland'' nestled among pine forests and crystal lakes. Okzhetpes cliff and Zhumbaktas rock are iconic natural landmarks.',
 'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg',4.8,94,
 240,210,22000,
 'Маусым – қыркүйек','Июнь – сентябрь','June – September',
 'Жеңіл','Лёгкая','Easy',
 'Отбасымен демалысқа ең танымал орын.','Самое популярное место для отдыха с семьёй.','The most popular destination for a family getaway.',53.053,70.277,
 16,'Бұлтты','Облачно','Partly cloudy',
 56,10,1011,'05:02','21:05'),
(8,
 'Байтерек мұнарасы','Монумент Байтерек','Baiterek Tower',
 'Астана','Астана','Astana',
 'Астананың символы — 105 метрлік алтын шар. Жоғарыдан бүкіл Астана паркі мен Есіл өзені айқын көрінеді. Кешкі жарықта ерекше сұлу.','Символ Астаны — золотой шар на высоте 105 метров. Открывается панорама Астаны и реки Есиль. Особенно красив вечером.','The symbol of Astana — a golden sphere at 105 m. Stunning panorama of the city and Yesil River, especially at night.',
 'https://snapar-sai.snapar.workers.dev/media/places/baiterek.jpg',4.7,96,
 1190,720,5000,
 'Жыл бойы','Круглый год','All year',
 'Жеңіл','Лёгкая','Easy',
 'Астана сапарының міндетті нүктесі.','Обязательная точка любого визита в Астану.','A must-see on any Astana visit.',51.128,71.430,
 20,'Ашық','Ясно','Clear',
 42,14,1010,'05:00','21:10'),
(9,
 'Алтын-Емел ұлттық паркі','Нацпарк Алтын-Эмель','Altyn-Emel National Park',
 'Алматы облысы','Алматинская область','Almaty Region',
 'Айқайлайтын қызыл кумдар, сирек жануарлар мекені. Ең танымалы — желде дыбыс шығаратын Ән қумдары. Арқар мен қырғауылды тірі көресіз.','Поющие пески, редкие животные. Главная достопримечательность — «Поющий бархан», издающий гул при ветре. Можно встретить архаров и фазанов.','Singing sand dunes and rare wildlife. The famous Singing Dune roars in the wind. Spot argali sheep and ring-necked pheasants live.',
 'https://snapar-sai.snapar.workers.dev/media/places/charyn.jpg',4.8,91,
 175,170,18000,
 'Наурыз – мамыр, қыркүйек – қараша','Март – май, сент. – ноябрь','March – May, Sept – Nov',
 'Орташа','Средняя','Moderate',
 'Adventure және жасырын орындарды іздейтіндерге арналған.','Для искателей приключений и скрытых мест.','Perfect for adventure seekers and hidden gem hunters.',43.820,79.095,
 28,'Ыстық','Жарко','Hot',
 22,20,1002,'05:05','20:20'),
(10,
 'Шымбұлақ тау курорты','Горный курорт Шымбулак','Shymbulak Mountain Resort',
 'Алматы','Алматы','Almaty',
 '2 200 метр биіктіктегі Орталық Азияның ең ірі тау курорты. Қыста шаңғы, жазда треккинг пен гондол. Медеуден тек 4 минуттық кресло жолы.','Крупнейший горный курорт Центральной Азии на 2 200 м. Зимой — лыжи, летом — трекинг и гондола. От Медеу 4 минуты на кресельном подъёмнике.','Central Asia''s largest mountain resort at 2,200 m. Skiing in winter, trekking and gondola in summer. Just 4 minutes by gondola from Medeu.',
 'https://snapar-sai.snapar.workers.dev/media/places/medeu.jpg',4.7,93,
 28,55,25000,
 'Желт. – нау. (шаңғы), мам. – қыр. (трекинг)','Дек. – март (лыжи), июнь – сент. (трекинг)','Dec – Mar (ski), Jun – Sep (trekking)',
 'Орташа','Средняя','Moderate',
 'Белсенді демалыс пен тау табиғатын ұнататындарға.','Для любителей активного отдыха и горной природы.','Ideal for those who love active mountain recreation.',43.135,77.079,
 8,'Қарлы','Снежно','Snowy',
 70,15,1007,'05:25','20:30'),
(11,
 'Қожа Ахмет Ясауи кесенесі','Мавзолей Х.А. Ясауи','Mausoleum of Khoja Ahmed Yasawi',
 'Түркістан','Туркестан','Turkistan',
 'ЮНЕСКО Дүниежүзілік мұра тізімінде тіркелген ортағасырлық ғажайып. Тимур 1389 жылы сала бастаған 37 метрлік көк күмбез Орталық Азияның ең ірі кесенесі.','Шедевр из Списка Всемирного наследия ЮНЕСКО. Построен Тимуром в 1389 году — 37-метровый купол, крупнейший мавзолей Центральной Азии.','A UNESCO World Heritage masterpiece. Built by Timur in 1389, the 37-metre turquoise dome is the largest mausoleum in Central Asia.',
 'https://snapar-sai.snapar.workers.dev/media/places/akmeshit.jpg',4.9,98,
 700,660,20000,
 'Наурыз – маусым, қыр. – қазан','Март – июнь, сент. – окт.','March – June, Sept – Oct',
 'Жеңіл','Лёгкая','Easy',
 'Қазақстан мәдениеті мен тарихын тереңірек тануды ұнататындарға.','Для тех, кто хочет глубже познакомиться с историей и культурой Казахстана.','A unique destination to dive deep into Kazakhstan''s history and culture.',43.300,68.268,
 29,'Ыстық','Жарко','Hot',
 28,12,1005,'05:35','20:48'),
(12,
 'Маңғыстау жартастары','Каньоны Мангистау','Mangystau Canyons',
 'Маңғыстау облысы','Мангистауская область','Mangystau Region',
 'Желмен жонылған ақ бор жартастар, жерасты шіркеулер мен Каспий жағалауы. Ай бетін еске түсіретін Қазақстанның ең сирек бағыттарының бірі.','Белые меловые скалы, выточенные ветром, подземные мечети и Каспийское море. Один из самых редких и фантастических маршрутов Казахстана.','White chalk cliffs carved by wind, underground mosques and the Caspian Sea. One of Kazakhstan''s most remote and otherworldly destinations.',
 'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg',4.8,90,
 2700,2400,50000,
 'Сәуір – мамыр, қыр. – қараша','Апрель – май, сент. – ноябрь','April – May, September – November',
 'Қиын','Сложная','Hard',
 'Батыл саяхатшыларға арналған ерекше бағыт.','Уникальный маршрут для смелых путешественников.','An extraordinary route for the truly adventurous.',44.100,51.800,
 32,'Ыстық, желді','Жарко, ветрено','Hot and windy',
 24,25,1000,'05:40','20:10'),
(6,
 'Бектау Ата','Бектау-Ата','Bektau-Ata',
 'Қарағанды облысы','Карагандинская область','Karaganda Region',
 'Балқаш маңындағы гранит таулар, үңгірлер және шөлейт пейзаж. Жұлдыз тамашалау мен кемпингке қолайлы.','Гранитные горы, пещеры и пустынные пейзажи у Балхаша. Отлично подходит для кемпинга и наблюдения за звёздами.','Granite mountains, caves and desert scenery near Balkhash, ideal for camping and stargazing.',
 'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg',4.7,92,
 610,540,28000,
 'Сәуір – қыркүйек','Апрель – сентябрь','April – September',
 'Қиын','Сложная','Hard',
 'Сирек баратын табиғи орындарды ұнатасыз.','Вы любите редкие природные места.','You enjoy rare natural destinations.',47.470,74.770,
 22,'Желді','Ветрено','Windy',
 26,21,1005,'05:08','20:54');

-- ============================================================
-- place_tags (31)
-- ============================================================
INSERT INTO place_tags (place_id, position, kk, ru, en) VALUES
(1,0,'Табиғат','Природа','Nature'),
(1,1,'Көл','Озеро','Lake'),
(1,2,'Тау','Горы','Mountains'),
(2,0,'Спорт','Спорт','Sports'),
(2,1,'Тау','Горы','Mountains'),
(3,0,'Фото','Фото','Photography'),
(3,1,'Көл','Озеро','Lake'),
(4,0,'Шатқал','Каньон','Canyon'),
(4,1,'Фото','Фото','Photography'),
(5,0,'Жасырын','Скрытое','Hidden'),
(5,1,'Этно','Этно','Culture'),
(7,0,'Табиғат','Природа','Nature'),
(7,1,'Орман','Лес','Forest'),
(7,2,'Отбасылық','Семейный','Family'),
(8,0,'Астана','Астана','Astana'),
(8,1,'Архитектура','Архитектура','Architecture'),
(8,2,'Фото','Фото','Photography'),
(9,0,'Шөл','Пустыня','Desert'),
(9,1,'Жасырын','Скрытое','Hidden'),
(9,2,'Жануарлар','Животные','Wildlife'),
(10,0,'Шаңғы','Лыжи','Skiing'),
(10,1,'Тау','Горы','Mountains'),
(10,2,'Белсенді','Активный','Adventure'),
(11,0,'ЮНЕСКО','ЮНЕСКО','UNESCO'),
(11,1,'Тарих','История','History'),
(11,2,'Этно','Этно','Culture'),
(12,0,'Жасырын','Скрытое','Hidden'),
(12,1,'Кемпинг','Кемпинг','Camping'),
(12,2,'Каспий','Каспий','Caspian'),
(6,0,'Кемпинг','Кемпинг','Camping'),
(6,1,'Тау','Горы','Mountains');

-- ============================================================
-- place_images (25) — community images
-- ============================================================
INSERT INTO place_images (place_id, position, url) VALUES
(1,0,'https://snapar-sai.snapar.workers.dev/media/places/community_1.jpg'),
(1,1,'https://snapar-sai.snapar.workers.dev/media/places/community_2.jpg'),
(1,2,'https://snapar-sai.snapar.workers.dev/media/places/kolsay.jpg'),
(2,0,'https://snapar-sai.snapar.workers.dev/media/places/medeu.jpg'),
(2,1,'https://snapar-sai.snapar.workers.dev/media/places/community_3.jpg'),
(3,0,'https://snapar-sai.snapar.workers.dev/media/places/big_almaty_lake.jpg'),
(3,1,'https://snapar-sai.snapar.workers.dev/media/places/community_4.jpg'),
(4,0,'https://snapar-sai.snapar.workers.dev/media/places/charyn.jpg'),
(4,1,'https://snapar-sai.snapar.workers.dev/media/places/route_charyn.jpg'),
(5,0,'https://snapar-sai.snapar.workers.dev/media/places/akmeshit.jpg'),
(5,1,'https://snapar-sai.snapar.workers.dev/media/places/community_1.jpg'),
(7,0,'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg'),
(7,1,'https://snapar-sai.snapar.workers.dev/media/places/community_2.jpg'),
(8,0,'https://snapar-sai.snapar.workers.dev/media/places/baiterek.jpg'),
(8,1,'https://snapar-sai.snapar.workers.dev/media/places/community_4.jpg'),
(9,0,'https://snapar-sai.snapar.workers.dev/media/places/charyn.jpg'),
(9,1,'https://snapar-sai.snapar.workers.dev/media/places/community_1.jpg'),
(10,0,'https://snapar-sai.snapar.workers.dev/media/places/medeu.jpg'),
(10,1,'https://snapar-sai.snapar.workers.dev/media/places/community_3.jpg'),
(11,0,'https://snapar-sai.snapar.workers.dev/media/places/akmeshit.jpg'),
(11,1,'https://snapar-sai.snapar.workers.dev/media/places/community_2.jpg'),
(12,0,'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg'),
(12,1,'https://snapar-sai.snapar.workers.dev/media/places/community_1.jpg'),
(6,0,'https://snapar-sai.snapar.workers.dev/media/places/bektau.jpg'),
(6,1,'https://snapar-sai.snapar.workers.dev/media/places/community_2.jpg');

-- ============================================================
-- routes (2) — curated, owner_id NULL
-- ============================================================
INSERT INTO routes (
  id, owner_id, title_kk, title_ru, title_en, image_url, days, rating, trust,
  price, distance_km, interests, transport_kk, transport_ru, transport_en,
  lodging_kk, lodging_ru, lodging_en, pace_kk, pace_ru, pace_en, departure_date, created_at
) VALUES
(101, NULL,
 'Көлсай + Қайыңды','Кольсай + Каинды','Kolsai + Kaindy',
 'https://snapar-sai.snapar.workers.dev/media/places/route_kolsay.jpg',2,4.9,98,
 31500,580,'nature,photo,family','','','',
 '','','','','','','',1750000000000),
(102, NULL,
 'Шарын экспедициясы','Экспедиция в Чарын','Charyn Expedition',
 'https://snapar-sai.snapar.workers.dev/media/places/route_charyn.jpg',1,4.8,95,
 18000,390,'nature,photo,adventure','','','',
 '','','','','','','',1750000000000);

-- Reserve ids 1..1000 for curated content; user-generated routes start at 1001.
-- The DELETE clears the row SQLite auto-created from the explicit ids above,
-- so exactly one sqlite_sequence row per table remains.
-- (Requires the routes table to be declared INTEGER PRIMARY KEY AUTOINCREMENT.)
DELETE FROM sqlite_sequence WHERE name = 'routes';
INSERT INTO sqlite_sequence(name, seq) VALUES('routes', 1000);

-- ============================================================
-- route_days (3)
-- ============================================================
INSERT INTO route_days (id, route_id, day, title_kk, title_ru, title_en) VALUES
(1,101,1,'Көлсайға жол','Дорога к Кольсаю','Road to Kolsai'),
(2,101,2,'Қайыңды көлі','Озеро Каинды','Kaindy Lake'),
(3,102,1,'Шатқал күні','День каньона','Canyon day');

DELETE FROM sqlite_sequence WHERE name = 'route_days';
INSERT INTO sqlite_sequence(name, seq) VALUES('route_days', 1000);

-- ============================================================
-- route_stops (9)
-- ============================================================
INSERT INTO route_stops (
  id, day_id, position, time, title_kk, title_ru, title_en,
  note_kk, note_ru, note_en, cost
) VALUES
(1,1,0,'07:00','Алматыдан шығу','Выезд из Алматы','Leave Almaty',
 'Минивэн немесе жеке көлік','Минивэн или авто','Minivan or private car',5000),
(2,1,1,'12:30','Көлсай-1','Кольсай-1','Kolsai-1',
 'Жаяу серуен және түскі ас','Прогулка и обед','Hike and lunch',4500),
(3,1,2,'19:00','Қонақ үй','Гостевой дом','Guest house',
 'Саты ауылында түнеу','Ночь в селе Саты','Night in Saty village',12000),
(4,2,0,'08:30','Қайыңдыға трансфер','Трансфер к Каинды','Transfer to Kaindy',
 'Жол талғамайтын көлік','Внедорожник','Off-road vehicle',5000),
(5,2,1,'10:00','Су астындағы орман','Подводный лес','Sunken forest',
 'Фото және қысқа треккинг','Фото и треккинг','Photography and short hike',0),
(6,2,2,'16:00','Алматыға қайту','Возвращение в Алматы','Return to Almaty',
 'Кешкі ауа райы: +16°C','Вечером: +16°C','Evening weather: 16°C',5000),
(7,3,0,'07:30','Алматыдан шығу','Выезд из Алматы','Leave Almaty',
 'Топтық автобус','Групповой автобус','Group bus',7000),
(8,3,1,'11:00','Қамалдар аңғары','Долина замков','Valley of Castles',
 '4 км жаяу маршрут','Пеший маршрут 4 км','4 km hike',2000),
(9,3,2,'18:30','Күн батуы','Закат','Sunset',
 'Фото нүктесі','Фототочка','Photo spot',0);

DELETE FROM sqlite_sequence WHERE name = 'route_stops';
INSERT INTO sqlite_sequence(name, seq) VALUES('route_stops', 1000);

-- ============================================================
-- posts (3) — seed community posts, author_id NULL
-- ============================================================
INSERT INTO posts (
  id, author_id, place_id, image_url, location_kk, location_ru, location_en,
  caption_kk, caption_ru, caption_en, is_360, verified_gps, media_type, seed_likes, created_at
) VALUES
('p1', NULL, 4,
 'https://snapar-sai.snapar.workers.dev/media/places/charyn.jpg',
 'Алматы · 2 сағ бұрын','Алматы · 2 ч назад','Almaty · 2h ago',
 'Шарын шатқалының керемет көрінісі! 360° турды қарап, өзіңіз баға беріңіз.','Потрясающий вид Чарынского каньона! Оцените панораму 360°.','An incredible view of Charyn Canyon. Explore the 360° panorama.',
 1,1,'image',1200,1750000000000),
('p2', NULL, 8,
 'https://snapar-sai.snapar.workers.dev/media/places/baiterek.jpg',
 'Астана · 5 сағ бұрын','Астана · 5 ч назад','Astana · 5h ago',
 'Астананың жүрегі — Бәйтерек. Кешкі серуен үшін міндетті орын.','Сердце Астаны — Байтерек. Обязательное место для вечерней прогулки.','The heart of Astana — Baiterek. A must-see evening walk.',
 0,1,'image',342,1750000000000),
('p3', NULL, 1,
 'https://snapar-sai.snapar.workers.dev/media/places/kolsay.jpg',
 'Көлсай · кеше','Кольсай · вчера','Kolsai · yesterday',
 'Таңғы тыныштық пен таудың судағы шағылысы.','Утренняя тишина и отражение гор в воде.','Morning silence and mountain reflections.',
 0,1,'image',856,1750000000000);

-- ============================================================
-- reviews (16) — author_id NULL, name kept in author_label
-- ============================================================
INSERT INTO reviews (
  id, place_id, author_id, author_label, rating, text_kk, text_ru, text_en,
  gps_verified, helpful, created_at
) VALUES
('r1-1',1,NULL,'Айдос Н.',5.0,
 'Таңертең ертерек барыңыз — тыныш, тамаша! Жолдың өзі де керемет.','Приезжайте рано утром — тихо и великолепно! Сама дорога тоже красивая.','Go early morning — peaceful and stunning! Even the drive is beautiful.',
 1,24,1750000000000),
('r1-2',1,NULL,'Saltanat.kz',4.0,
 'Ауа-райы тез өзгереді, жылы киім алыңыз. Жол жаяу болса да тұрарлықтай.','Погода переменчива, берите тёплую одежду. Пешая тропа того стоит.','Weather changes fast, bring warm layers. The hiking trail is worth every step.',
 1,17,1750000000000),
('r1-3',1,NULL,'TravelKZ',5.0,
 'Өмірдегі ең таза ауа! Маршрутты 2 сағатқа жоспарлаңыз.','Самый чистый воздух в жизни! Планируйте маршрут на 2 часа.','Freshest air I''ve ever breathed! Budget 2 hours for the trail.',
 0,9,1750000000000),
('r2-1',2,NULL,'Еркін М.',5.0,
 'Таңертеңгі Медеу тамаша! Адам аз, ауа сергек. Шымбұлаққа міндетті барыңыз.','Медеу с утра волшебно! Мало людей, воздух свежий. Обязательно поднимитесь на Шымбулак.','Morning Medeu is magical! Few crowds, fresh air. Definitely go up to Shymbulak.',
 1,31,1750000000000),
('r2-2',2,NULL,'Dana.travel',4.0,
 'Шымбұлаққа дейінгі гондол 3 500 ₸. Жазда трекинг жақсы, қыста шаңғы.','Гондола до Шымбулака 3 500 ₸. Летом хорошо для трекинга, зимой — лыжи.','Gondola to Shymbulak costs 3 500 ₸. Great summer trekking, amazing skiing in winter.',
 1,19,1750000000000),
('r3-1',3,NULL,'AlmatyPhoto',5.0,
 'Таңда барыңыз — суы айна тәрізді. Ең жақсы фото нүктесі шығыс жағалауда.','Идите на рассвете — вода как зеркало. Лучшая точка для фото — восточный берег.','Come at sunrise — mirror-still water. Best photo spot is the east shore.',
 1,42,1750000000000),
('r3-2',3,NULL,'NomadKZ',4.0,
 'КПП-дан кіруге рұқсат керек. Жол таудан өтеді, 4x4 ұсынылады.','Нужен пропуск на КПП. Дорога горная, рекомендуется 4x4.','You need a permit at the checkpoint. Mountain road — 4x4 recommended.',
 0,28,1750000000000),
('r4-1',4,NULL,'Photo.kz',5.0,
 'Күн батуы кезінде барыңыз — оттай қызыл! Сағат 18:00-де келіңіз.','Приходите на закате — огненно-красный! Приезжайте к 18:00.','Come at sunset — fiery red rock! Arrive around 18:00 for the best light.',
 1,48,1750000000000),
('r4-2',4,NULL,'AdventureKZ',4.0,
 'Жазда 28°C болады. Су мен қалпақ алыңыз. Қамалдар аңғары ең жақсысы.','Летом 28°C. Возьмите воду и головной убор. Долина замков — лучший участок.','Summer hits 28°C. Bring water and a hat. Valley of Castles is the best section.',
 1,22,1750000000000),
('r4-3',4,NULL,'Almaty2024',5.0,
 'Сарысу өзенінен 4 км жаяу. Жасыл және қызыл тастардың үйлесімі тамаша.','4 км пешком от реки Сарысу. Сочетание зелёных и красных скал — великолепно.','4 km walk from the Sarysu river. The mix of green and red rocks is spectacular.',
 0,15,1750000000000),
('r7-1',7,NULL,'FamilyTrip.kz',5.0,
 'Балалармен барған ең жақсы орын! Тазалық жоғары, инфрақұрылым бар.','Лучшее место с детьми! Чистота на высоте, инфраструктура есть.','Best place with kids! Very clean, good infrastructure.',
 1,36,1750000000000),
('r7-2',7,NULL,'BuraBay2024',4.0,
 'Жазда өте қызу болады. Ерте барыңыз. Оқжетпес жартасы ғажайып!','Летом очень жарко. Приходите пораньше. Скала Окжетпес потрясающая!','Very hot in summer. Come early. Okzhetpes cliff is breathtaking!',
 1,21,1750000000000),
('r8-1',8,NULL,'AstanaLife',5.0,
 'Кешкі жарыққа дейін күте тұрыңыз — Байтерек тіпті сұлу болады! Жоғарыдан Ханшатыр көрінеді.','Дождитесь вечерней подсветки — Байтерек становится ещё красивее! Сверху виден Хан-Шатыр.','Wait for the evening lights — Baiterek becomes even more magical! Khan Shatyr visible from top.',
 1,33,1750000000000),
('r8-2',8,NULL,'Traveler_KZ',4.0,
 'Кезек 20 минут. Жоғары билет 1 500 ₸. Күндіз де, кешке де барсаңыз болады.','Очередь 20 минут. Билет наверх 1 500 ₸. Можно посетить и днём, и вечером.','Queue about 20 min. Top ticket is 1 500 ₸. Worth visiting both day and evening.',
 0,18,1750000000000),
('r11-1',11,NULL,'HistoryKZ',5.0,
 'Тарихи ескерткіш рухани сезім береді. Мұражай ішінде де бар. Маусым-қыркүйек айлары ең жақсы.','Исторический памятник дарит духовное ощущение. Внутри есть музей. Лучшие месяцы — июнь–сентябрь.','A deeply spiritual monument. There''s a museum inside. June–September are the best months.',
 1,29,1750000000000),
('r11-2',11,NULL,'TurkistanTrip',5.0,
 'ЮНЕСКО мұрасы лайықты! Ішінде фото түсіруге тыйым салынған. Сыртқы архитектура ғажайып.','Наследие ЮНЕСКО по праву! Съёмка внутри запрещена. Внешняя архитектура потрясающая.','UNESCO heritage well deserved! Photography inside is restricted. External architecture is breathtaking.',
 1,41,1750000000000);


