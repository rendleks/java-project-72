INSERT INTO urls
(name, created_at)
VALUES
('https://ru.hexlet.io', '2026-11-21 22:31:00'),
('http://wrong.test', '2026-11-21 22:30:00');

INSERT INTO url_checks
(url_id, status_code, title, h1, description, created_at)
VALUES
(
    1,
    200,
    'Хекслет — онлайн-школа программирования и IT-курсы',
    'Онлайн-школа программирования Хекслет',
    'Онлайн-школа программирования. 4500+ выпускников, 80% находят работу. Профессии и курсы с нуля: Python, Frontend, Java, DevOps, QA. Стажировка и помощь в трудоустройстве.',
    '2026-11-21 22:31:00'
);