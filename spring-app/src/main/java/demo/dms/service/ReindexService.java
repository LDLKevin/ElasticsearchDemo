package demo.dms.service;

import demo.dms.domain.Document;
import demo.dms.repository.DocumentRepository;
import demo.dms.search.EsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 重建 ES 索引：刪掉整個索引後，掃 Oracle 所有 ACTIVE 文件、從儲存層讀回檔案重抽重索引。
 * 用於 mapping 改版或 ES 資料遺失的救援。
 */
@Service
public class ReindexService {

    private static final Logger log = LoggerFactory.getLogger(ReindexService.class);

    private final DocumentRepository documents;
    private final DocumentService documentService;
    private final TextExtractionService extraction;
    private final EsService es;

    public ReindexService(DocumentRepository documents, DocumentService documentService,
                          TextExtractionService extraction, EsService es) {
        this.documents = documents;
        this.documentService = documentService;
        this.extraction = extraction;
        this.es = es;
    }

    @Transactional
    public Map<String, Object> reindexAll() throws IOException {
        es.recreateIndex();
        List<Document> active = documents.findByStatus(Document.Status.ACTIVE);
        int ok = 0;
        int failed = 0;
        for (Document doc : active) {
            try {
                byte[] content = documentService.readCurrentContent(doc);
                String text = extraction.extract(content, doc.getFilename());
                es.indexDoc(DocumentService.toEsDoc(doc, text));
                doc.setIndexStatus(Document.IndexStatus.OK);
                ok++;
            } catch (Exception e) {
                log.warn("Reindex failed for {}: {}", doc.getId(), e.getMessage());
                doc.setIndexStatus(Document.IndexStatus.PENDING);
                failed++;
            }
        }
        documents.saveAll(active);
        return Map.of("total", active.size(), "indexed", ok, "failed", failed);
    }
}
