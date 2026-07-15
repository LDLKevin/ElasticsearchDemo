package demo.dms.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;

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

    public record SearchHitDto(
            String id, String filename, String mime,
            String categoryId, String categoryName, List<String> tags,
            String uploader, Instant uploadedAt,
            Double score, String snippet) {}

    public record SearchResultDto(long total, int page, int size, List<SearchHitDto> hits) {}

    public record CategoryDto(String id, String name, String parentId) {}

    public record CategoryRequest(@NotBlank String name, String parentId) {}
}
