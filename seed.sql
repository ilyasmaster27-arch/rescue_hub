WITH sample(id, kind, species, size, color, district, days_ago, description) AS (
    VALUES
    (1,  'LOST',  'CAT', 'MEDIUM', 'GRAY',  'CENTRAL', 20, 'Серая кошка с белой отметиной на груди. Пропала у библиотеки.'),
    (2,  'LOST',  'DOG', 'LARGE',  'BROWN', 'NORTH',   18, 'Крупная коричневая собака с голубым ошейником.'),
    (3,  'LOST',  'CAT', 'SMALL',  'WHITE', 'SOUTH',   15, 'Белая кошка с коротким хвостом выбежала во двор.'),
    (4,  'LOST',  'DOG', 'MEDIUM', 'BLACK', 'EAST',    13, 'Чёрная собака со светлыми лапами. Пропала у сквера.'),
    (5,  'LOST',  'CAT', 'LARGE',  'MIXED', 'WEST',    11, 'Пёстрый кот с чёрным пятном у левого уха.'),
    (6,  'LOST',  'DOG', 'SMALL',  'GRAY',  'CENTRAL',  9, 'Небольшая серая собака в оранжевой шлейке.'),
    (7,  'LOST',  'CAT', 'MEDIUM', 'BLACK', 'NORTH',    8, 'Чёрная кошка с белыми усами, осторожная с людьми.'),
    (8,  'LOST',  'DOG', 'LARGE',  'WHITE', 'SOUTH',    7, 'Белая крупная собака с узким зелёным ошейником.'),
    (9,  'LOST',  'CAT', 'SMALL',  'BROWN', 'EAST',     6, 'Коричневый котёнок, на подбородке светлое пятно.'),
    (10, 'LOST',  'DOG', 'MEDIUM', 'MIXED', 'WEST',     5, 'Пятнистая собака среднего размера пропала у стадиона.'),
    (11, 'LOST',  'CAT', 'LARGE',  'WHITE', 'CENTRAL',  4, 'Длинношёрстный белый кот пропал возле магазина.'),
    (12, 'LOST',  'DOG', 'SMALL',  'BLACK', 'NORTH',    3, 'Маленькая чёрная собака в красном ошейнике.'),
    (13, 'LOST',  'CAT', 'MEDIUM', 'MIXED', 'SOUTH',    2, 'Трёхцветная кошка с розовым ошейником.'),
    (14, 'LOST',  'DOG', 'LARGE',  'GRAY',  'EAST',     2, 'Крупная серая собака убежала после прогулки.'),
    (15, 'LOST',  'CAT', 'SMALL',  'BLACK', 'WEST',     1, 'Маленькая чёрная кошка, на носу светлое пятно.'),
    (16, 'FOUND', 'CAT', 'SMALL',  'GRAY',  'CENTRAL', 17, 'Серая кошка с белой грудью замечена у библиотеки.'),
    (17, 'FOUND', 'CAT', 'SMALL',  'GRAY',  'NORTH',   16, 'Небольшая серая кошка найдена возле остановки.'),
    (18, 'FOUND', 'DOG', 'LARGE',  'BROWN', 'NORTH',   16, 'Коричневая собака в голубом ошейнике ходит у школы.'),
    (19, 'FOUND', 'CAT', 'SMALL',  'WHITE', 'SOUTH',   14, 'Во дворе найдена белая кошка с коротким хвостом.'),
    (20, 'FOUND', 'DOG', 'MEDIUM', 'BLACK', 'EAST',    10, 'В сквере замечена чёрная собака со светлыми лапами.'),
    (21, 'FOUND', 'CAT', 'LARGE',  'MIXED', 'WEST',     8, 'Крупный пёстрый кот с чёрной отметиной у уха.'),
    (22, 'FOUND', 'DOG', 'SMALL',  'GRAY',  'CENTRAL',  6, 'Маленькая серая собака в шлейке ждёт у подъезда.'),
    (23, 'FOUND', 'DOG', 'SMALL',  'WHITE', 'EAST',    24, 'Маленькая белая собака замечена у парковки.'),
    (24, 'FOUND', 'CAT', 'LARGE',  'BROWN', 'WEST',    22, 'Крупный коричневый кот забрался в подсобку.'),
    (25, 'FOUND', 'DOG', 'MEDIUM', 'MIXED', 'SOUTH',   21, 'Пятнистая собака найдена возле ремонтной площадки.'),
    (26, 'FOUND', 'CAT', 'LARGE',  'BROWN', 'EAST',    14, 'Коричневый кот возле хозяйственного павильона.'),
    (27, 'FOUND', 'DOG', 'LARGE',  'WHITE', 'WEST',    14, 'Белая собака с тёмным ошейником замечена у гаражей.'),
    (28, 'FOUND', 'CAT', 'SMALL',  'WHITE', 'NORTH',   14, 'Белая кошка без ошейника найдена на тропинке.'),
    (29, 'FOUND', 'DOG', 'MEDIUM', 'MIXED', 'WEST',     3, 'Собака с пятнистым окрасом ждёт у стадиона.'),
    (30, 'FOUND', 'CAT', 'MEDIUM', 'MIXED', 'SOUTH',    1, 'Трёхцветная кошка в розовом ошейнике найдена во дворе.')
)
INSERT INTO reports (id, kind, species, size, color, district, event_date, description, contact)
SELECT id, kind, species, size, color, district, date('now', 'localtime', '-' || days_ago || ' days'),
       description, printf('volunteer%02d@example.invalid', id)
FROM sample;
