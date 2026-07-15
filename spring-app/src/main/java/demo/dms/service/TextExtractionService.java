package demo.dms.service;

import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Service
public class TextExtractionService {

    private static final Logger log = LoggerFactory.getLogger(TextExtractionService.class);

    private final Tika tika = new Tika();

    /** 抽不出文字不擋上傳流程，回傳空字串（例如加密 PDF、純圖片）。 */
    public String extract(byte[] content, String filename) {
        try (ByteArrayInputStream in = new ByteArrayInputStream(content)) {
            return tika.parseToString(in);
        } catch (Exception e) {
            log.warn("Text extraction failed for {}: {}", filename, e.getMessage());
            return "";
        }
    }

    public String detectMime(byte[] content, String filename) {
        return tika.detect(content, filename);
    }
}
