CREATE TABLE IF NOT EXISTS faculty
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    name
    VARCHAR
(
    120
) NOT NULL,
    acronym VARCHAR
(
    15
) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_faculty_name UNIQUE
(
    name
),
    CONSTRAINT uq_faculty_acronym UNIQUE
(
    acronym
)
    );

CREATE TABLE IF NOT EXISTS student_group
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    faculty_id
    BIGINT
    NOT
    NULL,
    section_number
    INT
    NOT
    NULL,
    term_number
    INT
    NOT
    NULL,
    label
    VARCHAR
(
    10
) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_student_group_faculty FOREIGN KEY
(
    faculty_id
) REFERENCES faculty
(
    id
) ON DELETE CASCADE,
    CONSTRAINT uq_student_group_coordinates UNIQUE
(
    faculty_id,
    section_number,
    term_number
),
    CONSTRAINT uq_student_group_label UNIQUE
(
    faculty_id,
    label
),
    CONSTRAINT ck_student_group_section CHECK
(
    section_number
    BETWEEN
    1
    AND
    5
),
    CONSTRAINT ck_student_group_term CHECK
(
    term_number
    BETWEEN
    1
    AND
    9
)
    );

CREATE TABLE IF NOT EXISTS academic_period
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    year_value
    INT
    NOT
    NULL,
    code
    VARCHAR
(
    20
) NOT NULL,
    name VARCHAR
(
    80
) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_academic_period UNIQUE
(
    year_value,
    code
),
    CONSTRAINT ck_academic_period_dates CHECK
(
    end_date
    >=
    start_date
)
    );

CREATE TABLE IF NOT EXISTS app_user
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    full_name
    VARCHAR
(
    75
) NOT NULL,
    email VARCHAR
(
    100
) NOT NULL,
    password_hash VARCHAR
(
    255
) NOT NULL,
    role VARCHAR
(
    20
) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL,
    CONSTRAINT uq_app_user_email UNIQUE
(
    email
),
    CONSTRAINT ck_app_user_role CHECK
(
    role
    IN
(
    'student',
    'teacher',
    'admin'
))
    );

CREATE TABLE IF NOT EXISTS student_profile
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    student_number
    VARCHAR
(
    30
) NOT NULL,
    faculty_id BIGINT NOT NULL,
    active_group_id BIGINT NOT NULL,
    CONSTRAINT uq_student_profile_user UNIQUE
(
    user_id
),
    CONSTRAINT uq_student_profile_number UNIQUE
(
    student_number
),
    CONSTRAINT fk_student_profile_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE,
    CONSTRAINT fk_student_profile_faculty FOREIGN KEY
(
    faculty_id
) REFERENCES faculty
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT fk_student_profile_group FOREIGN KEY
(
    active_group_id
) REFERENCES student_group
(
    id
)
  ON DELETE RESTRICT
    );

CREATE TABLE IF NOT EXISTS teacher_profile
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    academic_area
    VARCHAR
(
    80
) NOT NULL,
    biography VARCHAR
(
    500
) NULL,
    contact VARCHAR
(
    80
) NULL,
    profile_picture VARCHAR
(
    255
) NULL,
    CONSTRAINT uq_teacher_profile_user UNIQUE
(
    user_id
),
    CONSTRAINT fk_teacher_profile_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS admin_profile
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    CONSTRAINT
    uq_admin_profile_user
    UNIQUE
(
    user_id
),
    CONSTRAINT fk_admin_profile_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS subject
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    name
    VARCHAR
(
    120
) NOT NULL,
    code VARCHAR
(
    50
) NULL,
    credits INT NOT NULL DEFAULT 0,
    description VARCHAR
(
    500
) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_subject_code UNIQUE
(
    code
),
    CONSTRAINT ck_subject_credits CHECK
(
    credits
    >=
    0
)
    );

CREATE TABLE IF NOT EXISTS course_offering
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    faculty_id
    BIGINT
    NOT
    NULL,
    student_group_id
    BIGINT
    NOT
    NULL,
    academic_period_id
    BIGINT
    NOT
    NULL,
    subject_id
    BIGINT
    NOT
    NULL,
    teacher_user_id
    BIGINT
    NOT
    NULL,
    active
    BOOLEAN
    NOT
    NULL
    DEFAULT
    TRUE,
    CONSTRAINT
    uq_course_offering
    UNIQUE
(
    faculty_id,
    student_group_id,
    academic_period_id,
    subject_id
),
    CONSTRAINT fk_course_offering_faculty FOREIGN KEY
(
    faculty_id
) REFERENCES faculty
(
    id
) ON DELETE RESTRICT,
    CONSTRAINT fk_course_offering_group FOREIGN KEY
(
    student_group_id
) REFERENCES student_group
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT fk_course_offering_period FOREIGN KEY
(
    academic_period_id
) REFERENCES academic_period
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT fk_course_offering_subject FOREIGN KEY
(
    subject_id
) REFERENCES subject
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT fk_course_offering_teacher FOREIGN KEY
(
    teacher_user_id
) REFERENCES app_user
(
    id
)
  ON DELETE RESTRICT
    );

CREATE TABLE IF NOT EXISTS official_schedule
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    student_group_id
    BIGINT
    NOT
    NULL,
    academic_period_id
    BIGINT
    NOT
    NULL,
    status
    VARCHAR
(
    20
) NOT NULL,
    source_filename VARCHAR
(
    255
) NOT NULL,
    source_checksum VARCHAR
(
    64
) NOT NULL,
    source_page INT NULL,
    source_page_count INT NULL,
    uploaded_by BIGINT NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    CONSTRAINT fk_official_schedule_group FOREIGN KEY
(
    student_group_id
) REFERENCES student_group
(
    id
) ON DELETE RESTRICT,
    CONSTRAINT fk_official_schedule_period FOREIGN KEY
(
    academic_period_id
) REFERENCES academic_period
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT fk_official_schedule_uploader FOREIGN KEY
(
    uploaded_by
) REFERENCES app_user
(
    id
)
  ON DELETE RESTRICT,
    CONSTRAINT ck_official_schedule_status CHECK
(
    status
    IN
(
    'draft',
    'published',
    'archived'
))
    );

CREATE TABLE IF NOT EXISTS schedule_slot
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    official_schedule_id
    BIGINT
    NOT
    NULL,
    day_of_week
    VARCHAR
(
    15
) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    subject_text VARCHAR
(
    150
) NOT NULL,
    subject_code_text VARCHAR
(
    80
) NULL,
    teacher_text VARCHAR
(
    150
) NULL,
    room VARCHAR
(
    50
) NULL,
    course_offering_id BIGINT NULL,
    match_confidence DECIMAL
(
    5,
    2
) NULL,
    needs_review BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_schedule_slot_schedule FOREIGN KEY
(
    official_schedule_id
) REFERENCES official_schedule
(
    id
) ON DELETE CASCADE,
    CONSTRAINT fk_schedule_slot_offering FOREIGN KEY
(
    course_offering_id
) REFERENCES course_offering
(
    id
)
  ON DELETE SET NULL
    );

CREATE TABLE IF NOT EXISTS schedule_parse_warning
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    official_schedule_id
    BIGINT
    NOT
    NULL,
    warning_type
    VARCHAR
(
    50
) NOT NULL,
    message VARCHAR
(
    500
) NOT NULL,
    raw_value VARCHAR
(
    255
) NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_by BIGINT NULL,
    resolved_at TIMESTAMP NULL,
    CONSTRAINT fk_schedule_warning_schedule FOREIGN KEY
(
    official_schedule_id
) REFERENCES official_schedule
(
    id
) ON DELETE CASCADE,
    CONSTRAINT fk_schedule_warning_user FOREIGN KEY
(
    resolved_by
) REFERENCES app_user
(
    id
)
  ON DELETE SET NULL
    );

CREATE TABLE IF NOT EXISTS pending_registration
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    full_name
    VARCHAR
(
    75
) NOT NULL,
    email VARCHAR
(
    100
) NOT NULL,
    password_hash VARCHAR
(
    255
) NOT NULL,
    student_number VARCHAR
(
    30
) NOT NULL,
    faculty_id BIGINT NOT NULL,
    student_group_id BIGINT NOT NULL,
    verification_code VARCHAR
(
    10
) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT uq_pending_registration_email UNIQUE
(
    email
),
    CONSTRAINT uq_pending_registration_number UNIQUE
(
    student_number
),
    CONSTRAINT fk_pending_registration_faculty FOREIGN KEY
(
    faculty_id
) REFERENCES faculty
(
    id
) ON DELETE CASCADE,
    CONSTRAINT fk_pending_registration_group FOREIGN KEY
(
    student_group_id
) REFERENCES student_group
(
    id
)
  ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS password_recovery_request
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    verification_code
    VARCHAR
(
    10
) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    CONSTRAINT fk_password_recovery_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE
    );

CREATE INDEX IF NOT EXISTS ix_password_recovery_user_created
    ON password_recovery_request(user_id, created_at);

CREATE TABLE IF NOT EXISTS user_note
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    BIGINT
    NOT
    NULL,
    title
    VARCHAR
(
    150
) NOT NULL,
    note_date DATE NOT NULL,
    note_time TIME NOT NULL,
    info VARCHAR
(
    1000
) NOT NULL DEFAULT '',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL,
    CONSTRAINT fk_user_note_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
) ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS notification
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    created_by
    BIGINT
    NOT
    NULL,
    title
    VARCHAR
(
    100
) NOT NULL,
    message VARCHAR
(
    1000
) NOT NULL,
    type VARCHAR
(
    35
) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_creator FOREIGN KEY
(
    created_by
) REFERENCES app_user
(
    id
) ON DELETE RESTRICT
    );

CREATE TABLE IF NOT EXISTS notification_recipient
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    notification_id
    BIGINT
    NOT
    NULL,
    user_id
    BIGINT
    NOT
    NULL,
    read_at
    TIMESTAMP
    NULL,
    CONSTRAINT
    uq_notification_recipient
    UNIQUE
(
    notification_id,
    user_id
),
    CONSTRAINT fk_notification_recipient_notification FOREIGN KEY
(
    notification_id
) REFERENCES notification
(
    id
) ON DELETE CASCADE,
    CONSTRAINT fk_notification_recipient_user FOREIGN KEY
(
    user_id
) REFERENCES app_user
(
    id
)
  ON DELETE CASCADE
    );

CREATE TABLE IF NOT EXISTS notification_target
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    notification_id
    BIGINT
    NOT
    NULL,
    target_type
    VARCHAR
(
    30
) NOT NULL,
    target_value VARCHAR
(
    100
) NULL,
    CONSTRAINT fk_notification_target_notification FOREIGN KEY
(
    notification_id
) REFERENCES notification
(
    id
) ON DELETE CASCADE,
    CONSTRAINT ck_notification_target_type CHECK
(
    target_type
    IN
(
    'all',
    'role',
    'faculty',
    'group',
    'user'
))
    );

CREATE TABLE IF NOT EXISTS app_setting
(
    setting_key
    VARCHAR
(
    80
) PRIMARY KEY,
    setting_value VARCHAR
(
    255
) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );
