-- ============================================================================
-- V1: Initial Core Schema for Smart Education Platform (SEP)
-- Matches SRS Section 3 (27 Core Entities)
-- ============================================================================

CREATE TABLE IF NOT EXISTS permissions (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id INTEGER NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    student_code VARCHAR(255),
    gender VARCHAR(255),
    date_of_birth VARCHAR(255),
    place_of_birth VARCHAR(255),
    major VARCHAR(255),
    batch VARCHAR(255),
    status VARCHAR(255) DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6),
    face_vector JSONB
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id INTEGER NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS departments (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    created_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS students (
    id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    student_code VARCHAR(255) NOT NULL UNIQUE,
    enrollment_year INTEGER,
    academic_status VARCHAR(255) DEFAULT 'STUDYING'
);

CREATE TABLE IF NOT EXISTS lecturers (
    id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    lecturer_code VARCHAR(20) NOT NULL UNIQUE,
    department_id UUID REFERENCES departments(id),
    degree VARCHAR(50)
);

CREATE TABLE IF NOT EXISTS semesters (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    start_date DATE,
    end_date DATE,
    is_registration_open BOOLEAN DEFAULT FALSE,
    is_active BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS subjects (
    id UUID PRIMARY KEY,
    subject_code VARCHAR(255) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    credits INTEGER NOT NULL,
    is_calculated_in_gpa BOOLEAN DEFAULT TRUE,
    is_elective BOOLEAN DEFAULT FALSE,
    category VARCHAR(255) NOT NULL DEFAULT 'Chuyên ngành',
    elective_group_name VARCHAR(255),
    required_elective_credits INTEGER,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS subject_previous (
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    previous_subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, previous_subject_id)
);

CREATE TABLE IF NOT EXISTS subject_prerequisites (
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    prerequisite_subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, prerequisite_subject_id)
);

CREATE TABLE IF NOT EXISTS subject_corequisites (
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    corequisite_subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, corequisite_subject_id)
);

CREATE TABLE IF NOT EXISTS classrooms (
    id UUID PRIMARY KEY,
    class_code VARCHAR(255) NOT NULL UNIQUE,
    subject_id UUID NOT NULL REFERENCES subjects(id),
    lecturer_id UUID REFERENCES users(id),
    semester VARCHAR(20) DEFAULT 'HK1',
    academic_year VARCHAR(20) DEFAULT '2024-2025',
    status VARCHAR(255) DEFAULT 'OPEN',
    day_of_week INTEGER,
    session INTEGER,
    tiet VARCHAR(255),
    time VARCHAR(255),
    room VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS enrollments (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students(id),
    class_id UUID NOT NULL REFERENCES classrooms(id),
    status VARCHAR(255) DEFAULT 'ENROLLED',
    enrolled_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS grade_components (
    id UUID PRIMARY KEY,
    name VARCHAR(255),
    weight DOUBLE PRECISION
);

CREATE TABLE IF NOT EXISTS grade_scores (
    id UUID PRIMARY KEY,
    enrollment_id UUID REFERENCES enrollments(id),
    component_id UUID REFERENCES grade_components(id),
    score DOUBLE PRECISION NOT NULL
);

CREATE TABLE IF NOT EXISTS student_subject_grades (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students(id),
    subject_id UUID NOT NULL REFERENCES subjects(id),
    credits_at_time INTEGER,
    score10 DOUBLE PRECISION,
    score4 DOUBLE PRECISION,
    grade_letter VARCHAR(5),
    semester VARCHAR(20),
    CONSTRAINT uq_student_subject_semester UNIQUE (student_id, subject_id, semester)
);

CREATE TABLE IF NOT EXISTS academic_summaries (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL UNIQUE REFERENCES students(id),
    cumulative_gpa4 DOUBLE PRECISION DEFAULT 0.0,
    total_credits_passed INTEGER DEFAULT 0,
    updated_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS assignments (
    id UUID PRIMARY KEY,
    class_id UUID NOT NULL REFERENCES classrooms(id),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    file_url VARCHAR(255),
    deadline TIMESTAMP(6),
    is_late_submission_allowed BOOLEAN DEFAULT TRUE,
    late_penalty_percentage DOUBLE PRECISION DEFAULT 0.0
);

CREATE TABLE IF NOT EXISTS assignment_submissions (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id),
    student_id UUID NOT NULL REFERENCES students(id),
    file_url VARCHAR(255),
    submitted_at TIMESTAMP(6),
    status VARCHAR(255),
    score DOUBLE PRECISION,
    feedback TEXT,
    version INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS announcements (
    id UUID PRIMARY KEY,
    class_id UUID REFERENCES classrooms(id),
    sender_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS attendance_sessions (
    id UUID PRIMARY KEY,
    class_id UUID NOT NULL REFERENCES classrooms(id),
    session_date DATE NOT NULL,
    is_face_required BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS attendance_records (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES attendance_sessions(id),
    student_id UUID NOT NULL REFERENCES students(id),
    face_verified BOOLEAN DEFAULT FALSE,
    status VARCHAR(20) DEFAULT 'PRESENT'
);

CREATE TABLE IF NOT EXISTS thesis_topics (
    id UUID PRIMARY KEY,
    title VARCHAR(300) NOT NULL,
    supervisor_id UUID REFERENCES lecturers(id)
);

CREATE TABLE IF NOT EXISTS thesis_registrations (
    id UUID PRIMARY KEY,
    topic_id UUID NOT NULL REFERENCES thesis_topics(id),
    student_id UUID NOT NULL REFERENCES students(id),
    status VARCHAR(20) DEFAULT 'PENDING'
);

CREATE TABLE IF NOT EXISTS thesis_submissions (
    id UUID PRIMARY KEY,
    topic_id UUID NOT NULL REFERENCES thesis_topics(id),
    student_id UUID NOT NULL REFERENCES students(id),
    file_url TEXT,
    score DOUBLE PRECISION
);

CREATE TABLE IF NOT EXISTS surveys (
    id UUID PRIMARY KEY,
    class_id UUID NOT NULL REFERENCES classrooms(id),
    title VARCHAR(200) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS survey_questions (
    id UUID PRIMARY KEY,
    survey_id UUID NOT NULL REFERENCES surveys(id),
    question_text TEXT NOT NULL,
    question_type VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS survey_responses (
    id UUID PRIMARY KEY,
    survey_id UUID NOT NULL REFERENCES surveys(id),
    student_id UUID NOT NULL REFERENCES students(id),
    submitted_at TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS survey_answers (
    id UUID PRIMARY KEY,
    response_id UUID NOT NULL REFERENCES survey_responses(id),
    question_id UUID NOT NULL REFERENCES survey_questions(id),
    answer_text TEXT
);

CREATE TABLE IF NOT EXISTS ai_recommendation_logs (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students(id),
    recommendation_type VARCHAR(255) NOT NULL,
    suggested_content TEXT,
    is_accepted_by_student BOOLEAN,
    generated_at TIMESTAMP(6)
);
