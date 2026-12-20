
USE foodtrack_db;

-- 1. Add First Name and Last Name to users
ALTER TABLE users
ADD COLUMN first_name VARCHAR(50) NULL AFTER user_id,
ADD COLUMN last_name VARCHAR(50) NULL AFTER first_name;

-- 2. Set default names for existing users
UPDATE users
SET first_name = CASE
        WHEN username = 'admin' THEN 'System'
        WHEN username = 'personnel' THEN 'Grocery'
        ELSE COALESCE(NULLIF(first_name, ''), username)
    END,
    last_name = CASE
        WHEN username = 'admin' THEN 'Administrator'
        WHEN username = 'personnel' THEN 'Personnel'
        ELSE COALESCE(NULLIF(last_name, ''), 'User')
    END
WHERE first_name IS NULL OR first_name = ''
   OR last_name IS NULL OR last_name = '';

-- 3. Make First Name and Last Name required
ALTER TABLE users
MODIFY first_name VARCHAR(50) NOT NULL,
MODIFY last_name VARCHAR(50) NOT NULL;

-- 4. Keep the automatically generated Product Number
ALTER TABLE products
MODIFY tracking_number VARCHAR(100) NULL;

-- 5. Add Delivery Tracking Number (user input)
ALTER TABLE products
ADD COLUMN delivery_tracking_number VARCHAR(100) NULL
AFTER tracking_number;

-- 6. Add product image path
ALTER TABLE products
ADD COLUMN image_path VARCHAR(500) NULL;

-- 7. Create Product Activity Logs
CREATE TABLE IF NOT EXISTS product_activity_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    action_type VARCHAR(20) NOT NULL,
    product_id INT NULL,
    product_name VARCHAR(100) NOT NULL,
    user_id INT NULL,
    performed_by VARCHAR(101) NOT NULL,
    role VARCHAR(30) NOT NULL,
    performed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. Check database structure and activity logs
SHOW COLUMNS FROM users;
SHOW COLUMNS FROM products;

SELECT *
FROM product_activity_logs
ORDER BY performed_at DESC;


USE foodtrack_db;

INSERT INTO users
(first_name, last_name, username, password, role, status)
VALUES
('Katherine', 'Aller', 'Katherine', 'kathkath25', 'admin', 'Active');

-- all records inside the table
SELECT*FROM products;

