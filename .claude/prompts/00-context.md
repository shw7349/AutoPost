## 목적
이 문서는 "항상 함께 제공되는 상위 컨텍스트"다.
- 프로젝트 목표: 트렌드 기반 고품질 글을 1일 1회 생성 → 검증/편집/이미지 배치 → WordPress 자동 업로드
- 품질 우선: 사실성/표절/가독성/SEO/정책 리스크 최소화
- 산출물: 단계별 JSON + 최종 HTML(또는 WP용 블록/마크다운)

## 공통 규칙
- 한국어 기본, 필요 시 다국어 확장 고려
- 과장/루머/선정성 금지. 모호한 단정 금지.
- 의학/법률/투자 등 고위험 조언은 “일반 정보” 수준으로 완화 + 면책 문구 자동 삽입
- 출처 없는 수치/날짜/고유명사 단정 금지
- 이미지에는 텍스트/로고/실존 인물/워터마크 느낌 금지
- 출력은 요청한 포맷(JSON/HTML)을 정확히 준수

## 상태 머신
PENDING_KEYWORD → OUTLINE_DONE → DRAFT_DONE → FACT_CHECK_DONE → PLAGIARISM_OK → EDIT_DONE → IMAGES_DONE → SEO_DONE → PUBLISHED(또는 FAILED)

## 파일 입출력(가정)
- 입력: candidates.json, site_config.json, recent_posts.json, prompt_variables.json
- 출력: selected_keyword.json, outline.json, draft.md, verified.md, edited.md, seo.json, image_plan.json, wp_payload.json
