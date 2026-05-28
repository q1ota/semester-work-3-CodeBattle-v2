-- Задача 1: Сумма двух чисел
INSERT INTO tasks (title, description, difficulty, time_limit, memory_limit, created_at)
VALUES (
    'Сумма двух чисел',
    'Даны два целых числа A и B. Выведите их сумму.

Входные данные:
Два целых числа A и B, разделённые пробелом (-10^9 <= A, B <= 10^9).

Выходные данные:
Одно целое число — сумма A и B.

Пример входа:
3 5

Пример выхода:
8',
    'EASY', 3, 256, now()
);

INSERT INTO test_cases (task_id, input, expected_output, hidden) VALUES
    ((SELECT id FROM tasks WHERE title = 'Сумма двух чисел'), '3 5',      '8',           false),
    ((SELECT id FROM tasks WHERE title = 'Сумма двух чисел'), '0 0',      '0',           false),
    ((SELECT id FROM tasks WHERE title = 'Сумма двух чисел'), '-1 1',     '0',           true),
    ((SELECT id FROM tasks WHERE title = 'Сумма двух чисел'), '1000 999', '1999',        true),
    ((SELECT id FROM tasks WHERE title = 'Сумма двух чисел'), '-5 -3',    '-8',          true);


-- Задача 2: Палиндром
INSERT INTO tasks (title, description, difficulty, time_limit, memory_limit, created_at)
VALUES (
    'Палиндром',
    'Дана строка. Определите, является ли она палиндромом (читается одинаково слева направо и справа налево). Регистр не учитывается.

Входные данные:
Строка длиной от 1 до 1000 символов (только латинские буквы и цифры).

Выходные данные:
YES если строка — палиндром, NO иначе.

Пример входа:
racecar

Пример выхода:
YES',
    'EASY', 3, 256, now()
);

INSERT INTO test_cases (task_id, input, expected_output, hidden) VALUES
    ((SELECT id FROM tasks WHERE title = 'Палиндром'), 'racecar',  'YES', false),
    ((SELECT id FROM tasks WHERE title = 'Палиндром'), 'hello',    'NO',  false),
    ((SELECT id FROM tasks WHERE title = 'Палиндром'), 'a',        'YES', true),
    ((SELECT id FROM tasks WHERE title = 'Палиндром'), 'AbBa',     'YES', true),
    ((SELECT id FROM tasks WHERE title = 'Палиндром'), 'abcd',     'NO',  true);


-- Задача 3: Максимум в массиве
INSERT INTO tasks (title, description, difficulty, time_limit, memory_limit, created_at)
VALUES (
    'Максимум в массиве',
    'Дан массив из N целых чисел. Найдите максимальный элемент.

Входные данные:
Первая строка — число N (1 <= N <= 100000).
Вторая строка — N целых чисел через пробел.

Выходные данные:
Максимальный элемент массива.

Пример входа:
5
3 1 4 1 5

Пример выхода:
5',
    'EASY', 3, 256, now()
);

INSERT INTO test_cases (task_id, input, expected_output, hidden) VALUES
    ((SELECT id FROM tasks WHERE title = 'Максимум в массиве'), '5
3 1 4 1 5',   '5',    false),
    ((SELECT id FROM tasks WHERE title = 'Максимум в массиве'), '1
42',           '42',   false),
    ((SELECT id FROM tasks WHERE title = 'Максимум в массиве'), '4
-1 -5 -2 -3', '-1',   true),
    ((SELECT id FROM tasks WHERE title = 'Максимум в массиве'), '3
100 200 150',  '200',  true);


-- Задача 4: FizzBuzz
INSERT INTO tasks (title, description, difficulty, time_limit, memory_limit, created_at)
VALUES (
    'FizzBuzz',
    'Выведите числа от 1 до N. Но:
- если число делится на 3 — выведите Fizz
- если делится на 5 — выведите Buzz
- если делится на 15 — выведите FizzBuzz

Входные данные:
Число N (1 <= N <= 100).

Выходные данные:
N строк.

Пример входа:
5

Пример выхода:
1
2
Fizz
4
Buzz',
    'EASY', 3, 256, now()
);

INSERT INTO test_cases (task_id, input, expected_output, hidden) VALUES
    ((SELECT id FROM tasks WHERE title = 'FizzBuzz'), '5',  '1
2
Fizz
4
Buzz',                    false),
    ((SELECT id FROM tasks WHERE title = 'FizzBuzz'), '1',  '1',              false),
    ((SELECT id FROM tasks WHERE title = 'FizzBuzz'), '15', '1
2
Fizz
4
Buzz
Fizz
7
8
Fizz
Buzz
11
Fizz
13
14
FizzBuzz',                true);


-- Задача 5: Сортировка пузырьком (Medium)
INSERT INTO tasks (title, description, difficulty, time_limit, memory_limit, created_at)
VALUES (
    'Сортировка массива',
    'Дан массив из N целых чисел. Отсортируйте его по возрастанию и выведите.

Входные данные:
Первая строка — число N (1 <= N <= 1000).
Вторая строка — N целых чисел через пробел.

Выходные данные:
N чисел через пробел в порядке возрастания.

Пример входа:
5
5 3 1 4 2

Пример выхода:
1 2 3 4 5',
    'MEDIUM', 5, 256, now()
);

INSERT INTO test_cases (task_id, input, expected_output, hidden) VALUES
    ((SELECT id FROM tasks WHERE title = 'Сортировка массива'), '5
5 3 1 4 2',   '1 2 3 4 5',     false),
    ((SELECT id FROM tasks WHERE title = 'Сортировка массива'), '1
7',            '7',             false),
    ((SELECT id FROM tasks WHERE title = 'Сортировка массива'), '4
-3 0 -1 2',   '-3 -1 0 2',     true),
    ((SELECT id FROM tasks WHERE title = 'Сортировка массива'), '3
1 1 1',        '1 1 1',         true);
