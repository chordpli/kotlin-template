package com.template.common.pagination

import com.template.common.id.toTsidString

/**
 * Cursor-based pagination 요청.
 *
 * Cursor-based pagination이 제공하는 기능:
 * - 안정적인 결과: 데이터 변경 시에도 항목 누락/중복 없음
 * - 더 나은 성능: OFFSET 대신 인덱싱된 ID 비교 사용
 * - 확장성: 페이지 위치와 관계없이 일관된 성능
 *
 * @property cursor 시작할 커서(TSID). 첫 페이지인 경우 null.
 * @property limit 반환할 최대 항목 수.
 * @property direction 탐색 방향.
 */
data class CursorRequest(
    val cursor: Long? = null,
    val limit: Int = DEFAULT_LIMIT,
    val direction: Direction = Direction.FORWARD,
) {
    init {
        require(limit in MIN_LIMIT..MAX_LIMIT) {
            "Limit은 $MIN_LIMIT 에서 $MAX_LIMIT 사이여야 합니다"
        }
        cursor?.let {
            require(it > 0) { "Cursor는 양수여야 합니다" }
        }
    }

    enum class Direction {
        FORWARD,
        BACKWARD,
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MIN_LIMIT = 1
        const val MAX_LIMIT = 100

        /**
         * 커서 문자열로부터 CursorRequest를 생성합니다.
         */
        fun fromCursorString(
            cursor: String?,
            limit: Int = DEFAULT_LIMIT,
            direction: Direction = Direction.FORWARD,
        ): CursorRequest =
            CursorRequest(
                cursor = cursor?.toLongOrNull(),
                limit = limit,
                direction = direction,
            )
    }
}

/**
 * Cursor-based pagination 응답.
 *
 * @property items 이 페이지의 항목들.
 * @property pageInfo 페이지네이션 메타데이터.
 */
data class CursorPage<T>(
    val items: List<T>,
    val pageInfo: PageInfo,
) {
    /**
     * Cursor-based 규약을 따르는 페이지네이션 메타데이터.
     *
     * @property hasNextPage 이 페이지 이후에 더 많은 항목이 존재하는지 여부.
     * @property hasPreviousPage 이 페이지 이전에 더 많은 항목이 존재하는지 여부.
     * @property startCursor 첫 번째 항목의 커서 (뒤로 탐색용).
     * @property endCursor 마지막 항목의 커서 (앞으로 탐색용).
     * @property totalCount 총 항목 수 (선택적, 성능상 null일 수 있음).
     */
    data class PageInfo(
        val hasNextPage: Boolean,
        val hasPreviousPage: Boolean,
        val startCursor: String?,
        val endCursor: String?,
        val totalCount: Long? = null,
    )

    companion object {
        /**
         * 빈 CursorPage를 생성합니다.
         */
        fun <T> empty(): CursorPage<T> =
            CursorPage(
                items = emptyList(),
                pageInfo =
                    PageInfo(
                        hasNextPage = false,
                        hasPreviousPage = false,
                        startCursor = null,
                        endCursor = null,
                        totalCount = 0L,
                    ),
            )

        /**
         * ID 추출기를 사용하여 항목 목록으로부터 CursorPage를 생성합니다.
         *
         * @param items 항목들 (hasNext 감지를 위해 하나의 추가 항목을 포함해야 함).
         * @param request 원본 커서 요청.
         * @param idExtractor 항목에서 TSID를 추출하는 함수.
         * @param totalCount 선택적 총 개수.
         */
        fun <T> of(
            items: List<T>,
            request: CursorRequest,
            idExtractor: (T) -> Long,
            totalCount: Long? = null,
        ): CursorPage<T> {
            val hasMore = items.size > request.limit
            val pageItems = if (hasMore) items.dropLast(1) else items

            return CursorPage(
                items = pageItems,
                pageInfo =
                    PageInfo(
                        hasNextPage = hasMore,
                        hasPreviousPage = request.cursor != null,
                        startCursor = pageItems.firstOrNull()?.let { idExtractor(it).toTsidString() },
                        endCursor = pageItems.lastOrNull()?.let { idExtractor(it).toTsidString() },
                        totalCount = totalCount,
                    ),
            )
        }
    }
}

/**
 * API 직렬화를 위한 Cursor-based 페이지 응답 DTO.
 *
 * 일반적인 커서 페이지네이션 응답 형식을 따릅니다.
 */
data class CursorPageResponse<T>(
    val data: List<T>,
    val pagination: PaginationInfo,
) {
    data class PaginationInfo(
        val hasNext: Boolean,
        val hasPrevious: Boolean,
        val nextCursor: String?,
        val previousCursor: String?,
        val limit: Int,
        val total: Long?,
    )

    companion object {
        /**
         * CursorPage로부터 CursorPageResponse를 생성합니다.
         */
        fun <T, R> from(
            page: CursorPage<T>,
            request: CursorRequest,
            mapper: (T) -> R,
        ): CursorPageResponse<R> =
            CursorPageResponse(
                data = page.items.map(mapper),
                pagination =
                    PaginationInfo(
                        hasNext = page.pageInfo.hasNextPage,
                        hasPrevious = page.pageInfo.hasPreviousPage,
                        nextCursor = page.pageInfo.endCursor,
                        previousCursor = page.pageInfo.startCursor,
                        limit = request.limit,
                        total = page.pageInfo.totalCount,
                    ),
            )
    }
}
