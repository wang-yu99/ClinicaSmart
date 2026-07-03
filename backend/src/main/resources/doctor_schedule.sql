CREATE TABLE IF NOT EXISTS doctor_schedule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doctor_name VARCHAR(100) NOT NULL,
    department VARCHAR(100) NOT NULL,
    date VARCHAR(20) NOT NULL,
    time VARCHAR(20) NOT NULL,
    capacity INT NOT NULL,
    UNIQUE KEY uk_doctor_slot (doctor_name, department, date, time)
);

-- 示例排班数据，按需替换
INSERT INTO doctor_schedule (doctor_name, department, date, time, capacity) VALUES
('Dr. Rossi', 'Cardiologia', '2026-07-01', 'mattina', 3),
('Dr. Rossi', 'Cardiologia', '2026-07-01', 'pomeriggio', 2),
('Dr. Bianchi', 'Dermatologia', '2026-07-01', 'mattina', 4);
