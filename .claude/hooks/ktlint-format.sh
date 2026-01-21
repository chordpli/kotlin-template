#!/bin/bash
# ktlint-format.sh - PostToolUse 훅: Kotlin 파일 자동 포맷팅 및 아키텍처 검증

FILE_PATH="$1"

# Kotlin 파일이 아니면 종료
if [[ ! "$FILE_PATH" == *.kt ]]; then
    exit 0
fi

# 파일이 존재하지 않으면 종료 (삭제된 경우)
if [[ ! -f "$FILE_PATH" ]]; then
    exit 0
fi

ERRORS=""

# ========================================
# 1. ktlint 자동 포맷팅
# ========================================
if command -v ktlint &> /dev/null; then
    ktlint -F "$FILE_PATH" 2>/dev/null || true
fi

# ========================================
# 2. 아키텍처 규칙 검증
# ========================================

# ARCH-001: Domain 레이어에서 Spring 어노테이션 금지
if [[ "$FILE_PATH" == */domain/* ]]; then
    if grep -qE "@(Service|Component|Repository|Controller|RestController|Bean|Configuration|Autowired|Value)" "$FILE_PATH" 2>/dev/null; then
        ERRORS="${ERRORS}\n🚨 ARCH-001: Domain 레이어에 Spring 어노테이션 사용 금지"
        ERRORS="${ERRORS}\n   파일: $FILE_PATH"
        ERRORS="${ERRORS}\n   → Spring 어노테이션은 Application/Adapter 레이어에서만 사용해요"
    fi
fi

# ARCH-002: Domain 레이어에서 JPA 어노테이션 금지
if [[ "$FILE_PATH" == */domain/* ]]; then
    if grep -qE "@(Entity|Table|Column|Id|GeneratedValue|ManyToOne|OneToMany|ManyToMany|JoinColumn)" "$FILE_PATH" 2>/dev/null; then
        ERRORS="${ERRORS}\n🚨 ARCH-002: Domain 레이어에 JPA 어노테이션 사용 금지"
        ERRORS="${ERRORS}\n   파일: $FILE_PATH"
        ERRORS="${ERRORS}\n   → JPA Entity는 Adapter 레이어에 별도로 생성해요 (예: UserJpaEntity)"
    fi
fi

# ========================================
# 3. 보안 규칙 검증
# ========================================

# SEC-001: 하드코딩된 시크릿 검사
if grep -qEi "(password|secret|api[_-]?key|token)\s*=\s*[\"'][^\"']+[\"']" "$FILE_PATH" 2>/dev/null; then
    # 테스트 파일은 제외
    if [[ ! "$FILE_PATH" == *Test.kt ]] && [[ ! "$FILE_PATH" == */test/* ]]; then
        ERRORS="${ERRORS}\n🚨 SEC-001: 하드코딩된 시크릿 의심"
        ERRORS="${ERRORS}\n   파일: $FILE_PATH"
        ERRORS="${ERRORS}\n   → 환경변수 또는 설정 파일을 사용해요"
    fi
fi

# ========================================
# 4. 결과 출력
# ========================================

if [[ -n "$ERRORS" ]]; then
    echo -e "\n⚠️  아키텍처/보안 규칙 위반 감지:"
    echo -e "$ERRORS"
    echo -e "\n📖 자세한 규칙은 .claude/rules/ 디렉토리를 참고해요"
    exit 1
fi

exit 0
