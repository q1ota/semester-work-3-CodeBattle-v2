-- Users & Roles
CREATE TABLE roles (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE
);

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    rating        INT          NOT NULL DEFAULT 1000,
    wins          INT          NOT NULL DEFAULT 0,
    losses        INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- Tasks
CREATE TABLE tasks (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(128) NOT NULL,
    description   TEXT         NOT NULL,
    difficulty    VARCHAR(20)  NOT NULL DEFAULT 'EASY',
    time_limit    INT          NOT NULL DEFAULT 3,
    memory_limit  INT          NOT NULL DEFAULT 256,
    created_by    BIGINT       REFERENCES users(id),
    created_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE test_cases (
    id              BIGSERIAL PRIMARY KEY,
    task_id         BIGINT  NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    input           TEXT    NOT NULL,
    expected_output TEXT    NOT NULL,
    hidden          BOOLEAN NOT NULL DEFAULT false
);

-- Lobby
CREATE TABLE lobbies (
    id                  BIGSERIAL PRIMARY KEY,
    invite_code         VARCHAR(16)  NOT NULL UNIQUE,
    status              VARCHAR(20)  NOT NULL DEFAULT 'WAITING',
    selected_difficulty VARCHAR(20),
    selected_time       INT,
    created_at          TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE lobby_participants (
    id       BIGSERIAL PRIMARY KEY,
    lobby_id BIGINT  NOT NULL REFERENCES lobbies(id) ON DELETE CASCADE,
    user_id  BIGINT  NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    ready    BOOLEAN NOT NULL DEFAULT false,
    UNIQUE (lobby_id, user_id)
);

-- Match
CREATE TABLE matches (
    id         BIGSERIAL PRIMARY KEY,
    lobby_id   BIGINT     REFERENCES lobbies(id),
    task_id    BIGINT     REFERENCES tasks(id),
    started_at TIMESTAMP,
    ended_at   TIMESTAMP,
    status     VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    winner_id  BIGINT      REFERENCES users(id)
);

CREATE TABLE match_participants (
    id          BIGSERIAL PRIMARY KEY,
    match_id    BIGINT  NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id     BIGINT  NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    score       INT     NOT NULL DEFAULT 0,
    solved      BOOLEAN NOT NULL DEFAULT false,
    surrendered BOOLEAN NOT NULL DEFAULT false,
    UNIQUE (match_id, user_id)
);

-- Submissions
CREATE TABLE submissions (
    id           BIGSERIAL PRIMARY KEY,
    match_id     BIGINT      NOT NULL REFERENCES matches(id) ON DELETE CASCADE,
    user_id      BIGINT      NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    code         TEXT        NOT NULL,
    language     VARCHAR(20) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    submitted_at TIMESTAMP   NOT NULL DEFAULT now()
);

CREATE TABLE execution_results (
    id           BIGSERIAL PRIMARY KEY,
    submission_id BIGINT NOT NULL UNIQUE REFERENCES submissions(id) ON DELETE CASCADE,
    passed_tests  INT    NOT NULL DEFAULT 0,
    total_tests   INT    NOT NULL DEFAULT 0,
    stdout        TEXT,
    stderr        TEXT,
    runtime_ms    INT
);

-- Seed roles
INSERT INTO roles (name) VALUES ('USER'), ('ADMIN');
