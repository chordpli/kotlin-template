#!/bin/bash
# check-debug-code.sh - Stop 훅: 세션 종료 시 디버깅 코드 검사

PROJECT_ROOT="${CLAUDE_PROJECT_ROOT:-.}"
WARNINGS=""

# ========================================
# 1. Kotlin 디버깅 코드 검사
# ========================================

# println 검사
PRINTLN_COUNT=$(grep -r "println(" "$PROJECT_ROOT" \
    --include="*.kt" \
    --exclude-dir=build \
    --exclude-dir=.gradle \
    --exclude-dir=test \
    2>/dev/null | wc -l | tr -d ' ')

if [[ "$PRINTLN_COUNT" -gt 0 ]]; then
    WARNINGS="${WARNINGS}\n⚠️  println() 발견: ${PRINTLN_COUNT}개"
    WARNINGS="${WARNINGS}\n   → 프로덕션 코드에서 제거하거나 logger로 변경해요"
fi

# System.out 검사
SYSOUT_COUNT=$(grep -r "System\.out\." "$PROJECT_ROOT" \
    --include="*.kt" \
    --exclude-dir=build \
    --exclude-dir=.gradle \
    --exclude-dir=test \
    2>/dev/null | wc -l | tr -d ' ')

if [[ "$SYSOUT_COUNT" -gt 0 ]]; then
    WARNINGS="${WARNINGS}\n⚠️  System.out 발견: ${SYSOUT_COUNT}개"
    WARNINGS="${WARNINGS}\n   → logger를 사용해요"
fi

# ========================================
# 2. TODO/FIXME 검사
# ========================================

TODO_COUNT=$(grep -rE "(TODO|FIXME)" "$PROJECT_ROOT" \
    --include="*.kt" \
    --exclude-dir=build \
    --exclude-dir=.gradle \
    2>/dev/null | wc -l | tr -d ' ')

if [[ "$TODO_COUNT" -gt 0 ]]; then
    WARNINGS="${WARNINGS}\n📝 TODO/FIXME 발견: ${TODO_COUNT}개"
    WARNINGS="${WARNINGS}\n   → 커밋 전 완료 여부 확인해요"
fi

# ========================================
# 3. 결과 출력
# ========================================

if [[ -n "$WARNINGS" ]]; then
    echo -e "\n🔍 세션 종료 전 체크:"
    echo -e "$WARNINGS"
    echo -e "\n위 항목들을 확인해 주세요!"
fi

exit 0
