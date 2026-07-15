package demo.dms.search;

import java.time.Instant;
import java.util.List;

/**
 * ES `dms-docs` 索引的文件結構。_id 即 docId；text 只存目前版本的抽取內文。
 */
public record EsDoc(
        String docId,
        String filename,
        String text,
        String categoryId,
        List<String> tags,
        String uploader,
        Instant uploadedAt
) {}
