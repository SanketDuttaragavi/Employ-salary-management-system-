-- Owned here rather than generated, so indexes are explicit and reviewable.
CREATE TABLE IF NOT EXISTS employees (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    employee_code VARCHAR(40)  NOT NULL UNIQUE,
    full_name     VARCHAR(200) NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE,
    job_title     VARCHAR(100) NOT NULL,
    department    VARCHAR(100) NOT NULL,
    country       CHAR(2)      NOT NULL,
    currency      CHAR(3)      NOT NULL,
    salary        INTEGER      NOT NULL CHECK (salary > 0), -- annual, whole units of local currency
    hire_date     TEXT         NOT NULL,                    -- ISO-8601 date
    created_at    TEXT         NOT NULL,
    updated_at    TEXT         NOT NULL
);
CREATE INDEX IF NOT EXISTS ix_employees_country ON employees (country);
CREATE INDEX IF NOT EXISTS ix_employees_department ON employees (department);
CREATE INDEX IF NOT EXISTS ix_employees_job_title ON employees (job_title);
CREATE INDEX IF NOT EXISTS ix_employees_country_job_title ON employees (country, job_title);

CREATE TABLE IF NOT EXISTS salary_history (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    employee_id    INTEGER      NOT NULL REFERENCES employees (id) ON DELETE CASCADE,
    salary         INTEGER      NOT NULL,
    currency       CHAR(3)      NOT NULL,
    effective_date TEXT         NOT NULL,
    reason         VARCHAR(200) NOT NULL,
    created_at     TEXT         NOT NULL
);
CREATE INDEX IF NOT EXISTS ix_salary_history_employee_id ON salary_history (employee_id);
