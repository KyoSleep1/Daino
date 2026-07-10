CREATE TABLE IF NOT EXISTS app_user (
    id_user INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(75) NOT NULL,
    role VARCHAR(35) NOT NULL,
    email VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    creation_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS administrator (
    id_admin INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(75) NOT NULL,
    email VARCHAR(100) NOT NULL,
    id_user INT NOT NULL,
    CONSTRAINT fk_administrator_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS student (
    enrollment INT PRIMARY KEY,
    full_name VARCHAR(75) NOT NULL,
    email VARCHAR(100) NOT NULL,
    group_name VARCHAR(35) NOT NULL,
    career VARCHAR(100) NOT NULL,
    semester VARCHAR(15),
    id_user INT NOT NULL,
    CONSTRAINT fk_student_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS teacher (
    id_teacher INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(75) NOT NULL,
    email VARCHAR(100) NOT NULL,
    academic_area VARCHAR(50) NOT NULL,
    biography VARCHAR(255) NOT NULL,
    contact VARCHAR(50) NOT NULL,
    profile_picture VARCHAR(255) NOT NULL,
    id_user INT NOT NULL,
    CONSTRAINT fk_teacher_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS subject (
    id_subject INT AUTO_INCREMENT PRIMARY KEY,
    subject_name VARCHAR(50) NOT NULL,
    subject_code VARCHAR(50),
    description VARCHAR(255) NOT NULL,
    career VARCHAR(100) NOT NULL,
    semester VARCHAR(20) NOT NULL,
    credits INT NOT NULL
);

CREATE TABLE IF NOT EXISTS student_subject (
    enrollment INT NOT NULL,
    id_subject INT NOT NULL,
    PRIMARY KEY (enrollment, id_subject),
    CONSTRAINT fk_student_subject_student FOREIGN KEY (enrollment) REFERENCES student(enrollment) ON DELETE CASCADE,
    CONSTRAINT fk_student_subject_subject FOREIGN KEY (id_subject) REFERENCES subject(id_subject) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS taught_subjects (
    id_taught INT AUTO_INCREMENT PRIMARY KEY,
    group_name VARCHAR(35) NOT NULL,
    period DATE NOT NULL,
    id_teacher INT NOT NULL,
    id_subject INT NOT NULL,
    CONSTRAINT fk_taught_teacher FOREIGN KEY (id_teacher) REFERENCES teacher(id_teacher) ON DELETE CASCADE,
    CONSTRAINT fk_taught_subject FOREIGN KEY (id_subject) REFERENCES subject(id_subject) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS calendar (
    id_event INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(25) NOT NULL,
    description VARCHAR(65) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    event_type VARCHAR(25) NOT NULL,
    location VARCHAR(45) NOT NULL
);

CREATE TABLE IF NOT EXISTS notification (
    id_noti INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(25) NOT NULL,
    message VARCHAR(125) NOT NULL,
    is_read VARCHAR(10),
    sent_at DATE NOT NULL,
    noti_type VARCHAR(35) NOT NULL,
    id_user INT NOT NULL,
    id_admin INT NOT NULL,
    id_event INT NOT NULL,
    CONSTRAINT fk_notification_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE,
    CONSTRAINT fk_notification_admin FOREIGN KEY (id_admin) REFERENCES administrator(id_admin) ON DELETE CASCADE,
    CONSTRAINT fk_notification_event FOREIGN KEY (id_event) REFERENCES calendar(id_event) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS faculty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS pending_registration (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(75) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    group_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_note (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_user INT NOT NULL,
    title VARCHAR(150) NOT NULL,
    note_date DATE NOT NULL,
    note_time TIME NOT NULL,
    info VARCHAR(1000) NOT NULL DEFAULT '',
    CONSTRAINT fk_user_note_user FOREIGN KEY (id_user) REFERENCES app_user(id_user) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS group_calendar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL UNIQUE,
    source_filename VARCHAR(255) NOT NULL,
    source_checksum VARCHAR(64) NOT NULL,
    period VARCHAR(100) NOT NULL,
    program VARCHAR(150) NOT NULL,
    official_group VARCHAR(100) NOT NULL,
    tutor VARCHAR(150) NOT NULL,
    source_page INT NOT NULL,
    source_page_count INT NOT NULL,
    uploaded_at TIMESTAMP NOT NULL,
    uploaded_by INT NOT NULL,
    slots_json TEXT NOT NULL,
    warnings_json TEXT NOT NULL,
    CONSTRAINT fk_group_calendar_group FOREIGN KEY (group_id) REFERENCES taught_subjects(id_taught) ON DELETE CASCADE,
    CONSTRAINT fk_group_calendar_user FOREIGN KEY (uploaded_by) REFERENCES app_user(id_user) ON DELETE CASCADE
);
