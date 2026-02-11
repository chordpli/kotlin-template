-- =====================================================
-- V3: 개발/테스트용 Seed 계정 데이터
-- =====================================================
-- 이 마이그레이션은 개발 및 테스트 환경에서만 사용합니다.
-- 프로덕션 배포 시에는 이 파일을 제외하거나 삭제해주세요.
--
-- 비밀번호 해시: Argon2id (saltLength=16, hashLength=32, parallelism=1, memory=64MB, iterations=3)
-- TSID: 고정값 사용 (시간 정렬 호환)

-- 1. 관리자 계정 (admin@template.com / Admin1234!)
INSERT INTO users (id, email, first_name, last_name, status, password_hash, role, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, created_by, updated_by, version)
VALUES (
    100000000000000001,
    'admin@template.com',
    'Admin',
    'User',
    'ACTIVE',
    '$argon2id$v=19$m=65536,t=3,p=1$7u2FTZzBpT/tLpPfXokdTQ$ksGfxJuWsHSqqlNIveXprxdMpKc1nDJV7BWFR4pmi1k',
    'ADMIN',
    0,
    NULL,
    NULL,
    NOW(),
    NOW(),
    0,
    0,
    0
);

-- 2. 일반 사용자 1 (user1@template.com / User1234!)
INSERT INTO users (id, email, first_name, last_name, status, password_hash, role, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, created_by, updated_by, version)
VALUES (
    100000000000000002,
    'user1@template.com',
    'User',
    'One',
    'ACTIVE',
    '$argon2id$v=19$m=65536,t=3,p=1$j3lrvZFvXGAkMm8dAomDuw$8CIDevje7Cz7iVkCNRXBqeweZcNPD+YizTBtaj36Ktw',
    'USER',
    0,
    NULL,
    NULL,
    NOW(),
    NOW(),
    0,
    0,
    0
);

-- 3. 일반 사용자 2 (user2@template.com / User1234!)
INSERT INTO users (id, email, first_name, last_name, status, password_hash, role, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, created_by, updated_by, version)
VALUES (
    100000000000000003,
    'user2@template.com',
    'User',
    'Two',
    'ACTIVE',
    '$argon2id$v=19$m=65536,t=3,p=1$1CGhDHwxW4NF/YSD3FbBOg$LVwaspGAis6SfoKEgPHGOxWNr4q5ZSRJmPlG9FeYqaA',
    'USER',
    0,
    NULL,
    NULL,
    NOW(),
    NOW(),
    0,
    0,
    0
);

-- 4. 잠금 테스트 계정 (locked@template.com / Locked1234!)
INSERT INTO users (id, email, first_name, last_name, status, password_hash, role, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, created_by, updated_by, version)
VALUES (
    100000000000000004,
    'locked@template.com',
    'Locked',
    'User',
    'LOCKED',
    '$argon2id$v=19$m=65536,t=3,p=1$omo21EEcUQsG9YMJQGUdhg$ofD1pZEwdwYR3ii53uv7FAmwPWwHgQQF++MjJ/6phXE',
    'USER',
    5,
    NOW() + INTERVAL '1 hour',
    NULL,
    NOW(),
    NOW(),
    0,
    0,
    0
);

-- 5. 인증 대기 계정 (pending@template.com / Pending1234!)
INSERT INTO users (id, email, first_name, last_name, status, password_hash, role, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, created_by, updated_by, version)
VALUES (
    100000000000000005,
    'pending@template.com',
    'Pending',
    'User',
    'PENDING_VERIFICATION',
    '$argon2id$v=19$m=65536,t=3,p=1$5K2+kMtCEgFNBP8Oyl9JBw$/luyoG0FB7vl5Q8Z/SZbKYqGPxKA1JSVRzXnh1ZWXpA',
    'USER',
    0,
    NULL,
    NULL,
    NOW(),
    NOW(),
    0,
    0,
    0
);
