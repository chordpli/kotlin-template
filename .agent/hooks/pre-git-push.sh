#!/bin/bash
# pre-git-push.sh - PreToolUse 훅: git push 전 체크리스트

echo "🔍 Git Push 전 체크리스트:"
echo ""
echo "  □ 빌드가 성공했나요? (make build)"
echo "  □ 테스트가 통과했나요? (make test)"
echo "  □ ktlint 포맷이 적용됐나요? (make format)"
echo "  □ 디버깅 코드(println)가 제거됐나요?"
echo "  □ TODO/FIXME가 정리됐나요?"
echo ""
echo "위 항목을 확인한 후 push를 진행해 주세요."

exit 0
