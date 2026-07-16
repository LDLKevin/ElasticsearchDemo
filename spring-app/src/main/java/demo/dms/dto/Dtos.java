package demo.dms.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** API 傳輸物件集中定義。 */
public final class Dtos {
    private Dtos() {}

    public record LoginRequest(@NotBlank String userId, String password) {}

    public record LoginResponse(String token, String userId) {}

    public record DocumentDto(
            String id, String filename, String mime, Long sizeBytes,
            String categoryId, String categoryName, List<String> tags,
            String uploader, Integer currentVersion, String indexStatus,
            Instant createdAt, Instant updatedAt) {}

    public record VersionDto(Integer versionNo, String filename, Long sizeBytes,
                             String uploadedBy, Instant uploadedAt) {}

    public record DocumentDetailDto(DocumentDto document, List<VersionDto> versions) {}

    public record PageDto<T>(long total, int page, int size, List<T> items) {}

    /** 文件統計:全部/本週上傳/待重建索引 + 各分類文件數(key=categoryId,未分類為空字串)。 */
    public record StatsDto(long total, long weekUploads, long pendingIndex,
                           Map<String, Long> categoryCounts) {}

    public record SearchHitDto(
            String id, String filename, String mime,
            String categoryId, String categoryName, List<String> tags,
            String uploader, Instant uploadedAt,
            Double score, String snippet) {}

    public record SearchResultDto(long total, int page, int size, List<SearchHitDto> hits) {}

    public record CategoryDto(String id, String name, String parentId) {}

    public record CategoryRequest(@NotBlank String name, String parentId) {}
}
