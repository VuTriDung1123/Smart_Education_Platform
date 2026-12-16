-- ============================================================================
-- V2: Production Columns, Constraints, Indexes, and SystemConfig
-- Safe to run on both fresh databases and existing sep_database instances.
-- ============================================================================

-- 1. Users extensions (phone, avatar, token version for logout/revocation)
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS token_version INTEGER NOT NULL DEFAULT 0;

-- 2. Classrooms extensions (grade locking, capacity, optional semester FK)
ALTER TABLE classrooms ADD COLUMN IF NOT EXISTS is_locked BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE classrooms ADD COLUMN IF NOT EXISTS max_capacity INTEGER NOT NULL DEFAULT 40;
ALTER TABLE classrooms ADD COLUMN IF NOT EXISTS semester_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_classrooms_semester'
    ) THEN
        ALTER TABLE classrooms
            ADD CONSTRAINT fk_classrooms_semester
            FOREIGN KEY (semester_id) REFERENCES semesters(id) ON DELETE SET NULL;
    END IF;
END $$;

-- 3. Attendance sessions extensions (server-side QR expiration & nonce)
ALTER TABLE attendance_sessions ADD COLUMN IF NOT EXISTS expires_at TIMESTAMP(6);
ALTER TABLE attendance_sessions ADD COLUMN IF NOT EXISTS qr_token VARCHAR(64);
ALTER TABLE attendance_sessions ADD COLUMN IF NOT EXISTS created_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP;

-- 4. Thesis extensions (feedback, timestamps, registration notes)
ALTER TABLE thesis_submissions ADD COLUMN IF NOT EXISTS feedback TEXT;
ALTER TABLE thesis_submissions ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE thesis_submissions ADD COLUMN IF NOT EXISTS graded_at TIMESTAMP(6);

ALTER TABLE thesis_registrations ADD COLUMN IF NOT EXISTS registered_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE thesis_registrations ADD COLUMN IF NOT EXISTS note TEXT;

-- 5. Survey question options for MULTIPLE_CHOICE
ALTER TABLE survey_questions ADD COLUMN IF NOT EXISTS options_json TEXT;

-- 6. Subjects description widen to TEXT for richer syllabus details
ALTER TABLE subjects ALTER COLUMN description TYPE TEXT;

-- 7. System Configurations table (replaces fake client-side switches)
CREATE TABLE IF NOT EXISTS system_configs (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL,
    description TEXT,
    updated_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP
);

-- 8. Deduplicate legacy rows before adding UNIQUE constraints
DELETE FROM attendance_records a
USING attendance_records b
WHERE a.ctid < b.ctid
  AND a.session_id = b.session_id
  AND a.student_id = b.student_id;

DELETE FROM grade_scores a
USING grade_scores b
WHERE a.ctid < b.ctid
  AND a.enrollment_id = b.enrollment_id
  AND a.component_id = b.component_id;

DELETE FROM survey_responses a
USING survey_responses b
WHERE a.ctid < b.ctid
  AND a.survey_id = b.survey_id
  AND a.student_id = b.student_id;

DELETE FROM thesis_registrations a
USING thesis_registrations b
WHERE a.ctid < b.ctid
  AND a.topic_id = b.topic_id
  AND a.student_id = b.student_id;

DELETE FROM enrollments a
USING enrollments b
WHERE a.ctid < b.ctid
  AND a.student_id = b.student_id
  AND a.class_id = b.class_id;

DELETE FROM academic_summaries a
USING academic_summaries b
WHERE a.ctid < b.ctid
  AND a.student_id = b.student_id;

-- 9. Add UNIQUE constraints safely
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_enrollments_student_class') THEN
        ALTER TABLE enrollments ADD CONSTRAINT uq_enrollments_student_class UNIQUE (student_id, class_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_grade_scores_enrollment_comp') THEN
        ALTER TABLE grade_scores ADD CONSTRAINT uq_grade_scores_enrollment_comp UNIQUE (enrollment_id, component_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_attendance_records_session_student') THEN
        ALTER TABLE attendance_records ADD CONSTRAINT uq_attendance_records_session_student UNIQUE (session_id, student_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_survey_responses_survey_student') THEN
        ALTER TABLE survey_responses ADD CONSTRAINT uq_survey_responses_survey_student UNIQUE (survey_id, student_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_thesis_reg_topic_student') THEN
        ALTER TABLE thesis_registrations ADD CONSTRAINT uq_thesis_reg_topic_student UNIQUE (topic_id, student_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_academic_summaries_student') THEN
        ALTER TABLE academic_summaries ADD CONSTRAINT uq_academic_summaries_student UNIQUE (student_id);
    END IF;
END $$;

-- 10. Performance Indexes
CREATE INDEX IF NOT EXISTS idx_enrollments_class_status ON enrollments(class_id, status);
CREATE INDEX IF NOT EXISTS idx_enrollments_student_status ON enrollments(student_id, status);
CREATE INDEX IF NOT EXISTS idx_grade_scores_enrollment ON grade_scores(enrollment_id);
CREATE INDEX IF NOT EXISTS idx_ssg_student ON student_subject_grades(student_id);
CREATE INDEX IF NOT EXISTS idx_attendance_sessions_class ON attendance_sessions(class_id);
CREATE INDEX IF NOT EXISTS idx_attendance_records_session ON attendance_records(session_id);
CREATE INDEX IF NOT EXISTS idx_assignments_class ON assignments(class_id);
CREATE INDEX IF NOT EXISTS idx_assignment_subs_assignment ON assignment_submissions(assignment_id);
CREATE INDEX IF NOT EXISTS idx_announcements_class_created ON announcements(class_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ai_logs_student_generated ON ai_recommendation_logs(student_id, generated_at DESC);
