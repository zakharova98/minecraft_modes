-- ============================================================
-- СОЗДАНИЕ БАЗЫ ДАННЫХ
-- ============================================================
CREATE DATABASE IF NOT EXISTS test_db;
USE test_db;

-- ============================================================
-- 1. СХЕМА И ТЕСТОВЫЕ ДАННЫЕ
-- ============================================================
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS customers;

CREATE TABLE customers (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(200) NOT NULL,
    email     VARCHAR(200) UNIQUE
);

CREATE TABLE categories (
    id   INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE products (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    price       DECIMAL(12,2) NOT NULL CHECK (price >= 0),
    category_id INT,
    FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE orders (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    order_date  DATE NOT NULL, 
    FOREIGN KEY (customer_id) REFERENCES customers(id)
);

CREATE TABLE order_items (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    order_id   INT NOT NULL,
    product_id INT NOT NULL,
    quantity   INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(12,2) NOT NULL CHECK (unit_price >= 0),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id)
);

-- Данные
INSERT INTO customers (full_name, email) VALUES
('Иванов Иван Иванович',      'ivanov@example.com'),
('Петров Пётр Петрович',      'petrov@example.com'),
('Сидорова Анна Сергеевна',   'sidorova@example.com'),
('Кузнецов Алексей Олегович', 'kuznetsov@example.com'),
('Смирнова Ольга Викторовна', 'smirnova@example.com'),
('Новиков Дмитрий Андреевич', 'novikov@example.com');

INSERT INTO categories (name) VALUES
('Электроника'), ('Бытовая техника'), ('Книги'), ('Одежда');

INSERT INTO products (name, price, category_id) VALUES
('Смартфон Galaxy X', 45000.00, 1), ('Ноутбук ProBook 15', 78000.00, 1),
('Наушники AirSound', 8900.00, 1), ('Планшет TabMini', 22000.00, 1),
('Пылесос CleanMax', 15000.00, 2), ('Микроволновка HeatWave', 9500.00, 2),
('Холодильник FrostLine', 65000.00, 2), ('Роман «Тени города»', 850.00, 3),
('Учебник SQL', 1200.00, 3), ('Сборник рассказов', 600.00, 3),
('Куртка зимняя', 7500.00, 4), ('Джинсы классические', 3200.00, 4),
('Футболка базовая', 1500.00, 4), ('Кроссовки RunFast', 6800.00, 4),
('Умные часы WatchPro', 18000.00, 1), ('Тостер ToastMaster', 4500.00, 2);

INSERT INTO orders (customer_id, order_date) VALUES
(1, CURDATE()), (2, CURDATE()), (3, CURDATE()),
(1, DATE_SUB(CURDATE(), INTERVAL 2 MONTH)), (4, DATE_SUB(CURDATE(), INTERVAL 6 MONTH)),
(5, DATE_SUB(CURDATE(), INTERVAL 1 YEAR)), (2, DATE_SUB(CURDATE(), INTERVAL 1 YEAR));

INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES
(1, 1, 1, 45000.00), (1, 8, 2, 850.00),
(2, 2, 1, 78000.00), (2, 11, 1, 7500.00),
(3, 5, 1, 15000.00), (3, 9, 1, 1200.00),
(4, 3, 2, 8900.00), (4, 6, 1, 9500.00),
(5, 12, 2, 3200.00), (5, 13, 3, 1500.00),
(6, 4, 1, 22000.00), (7, 10, 1, 600.00);

-- ============================================================
-- 2. ЗАПРОСЫ ИЗ ТЕСТОВОГО ЗАДАНИЯ
-- ============================================================

-- Запрос 1. Клиенты с заказами в текущем месяце, сортировка по убыванию суммы
SELECT c.id, c.full_name, SUM(oi.quantity * oi.unit_price) AS total_sum
FROM customers c
JOIN orders o ON o.customer_id = c.id
JOIN order_items oi ON oi.order_id = o.id
WHERE MONTH(o.order_date) = MONTH(CURDATE()) AND YEAR(o.order_date) = YEAR(CURDATE())
GROUP BY c.id, c.full_name
ORDER BY total_sum DESC;

-- Запрос 2. Продукты с ценой выше средней по категории, по возрастанию цены
SELECT p.id, p.name, p.price, cat.name AS category_name
FROM products p
JOIN categories cat ON cat.id = p.category_id
WHERE p.price > (SELECT AVG(p2.price) FROM products p2 WHERE p2.category_id = p.category_id)
ORDER BY p.price ASC;

-- Запрос 3. Заказы с продуктами категории "Электроника", по дате
SELECT DISTINCT o.id, o.order_date
FROM orders o
JOIN order_items oi ON oi.order_id = o.id
JOIN products p ON p.id = oi.product_id
JOIN categories c ON c.id = p.category_id
WHERE c.name = 'Электроника'
ORDER BY o.order_date ASC;

-- Запрос 4. Клиенты без заказов в прошлом году, по алфавиту
SELECT c.id, c.full_name
FROM customers c
WHERE NOT EXISTS (
    SELECT 1 FROM orders o
    WHERE o.customer_id = c.id
      AND YEAR(o.order_date) = YEAR(CURDATE()) - 1
)
ORDER BY c.full_name ASC;

-- Запрос 5. Продукты, которые не были заказаны ни разу, по названию
SELECT p.id, p.name
FROM products p
WHERE NOT EXISTS (SELECT 1 FROM order_items oi WHERE oi.product_id = p.id)
ORDER BY p.name ASC;