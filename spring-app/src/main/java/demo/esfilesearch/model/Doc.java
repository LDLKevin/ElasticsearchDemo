
package demo.esfilesearch.model;

import java.time.Instant;
import java.util.List;

public record Doc(
        String id,
        String filename,
        String mime,
        String path,
        String text,
        List<String> tags,
        Instant uploadedAt
) {}
