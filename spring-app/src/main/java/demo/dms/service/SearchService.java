package demo.dms.service;

import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import demo.dms.domain.Document;
import demo.dms.dto.Dtos.SearchHitDto;
import demo.dms.dto.Dtos.SearchResultDto;
import demo.dms.repository.DocumentRepository;
import demo.dms.search.EsDoc;
import demo.dms.search.EsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SearchService {

    private final EsService es;
    private final DocumentRepository documents;
    private final DocumentService documentService;

    public SearchService(EsService es, DocumentRepository documents, DocumentService documentService) {
        this.es = es;
        this.documents = documents;
        this.documentService = documentService;
    }

    @Transactional(readOnly = true)
    public SearchResultDto search(String q, int page, int size,
                                  String categoryId, List<String> tags) throws IOException {
        SearchResponse<EsDoc> res = es.search(q, page, size, categoryId, tags);

        List<String> ids = res.hits().hits().stream().map(Hit::id).toList();
        // 命中結果對回 Oracle（source of truth），已刪除或不存在的略過
        Map<String, Document> docMap = documents.findAllById(ids).stream()
                .filter(d -> d.getStatus() == Document.Status.ACTIVE)
                .collect(Collectors.toMap(Document::getId, Function.identity()));
        Map<String, String> catNames = documentService.categoryNameMap();

        List<SearchHitDto> hits = new ArrayList<>();
        for (Hit<EsDoc> h : res.hits().hits()) {
            Document d = docMap.get(h.id());
            if (d == null) {
                continue;
            }
            String snippet = "";
            if (h.highlight() != null && h.highlight().get("text") != null) {
                snippet = String.join(" … ", h.highlight().get("text"));
            }
            hits.add(new SearchHitDto(
                    d.getId(), d.getFilename(), d.getMime(),
                    d.getCategoryId(),
                    d.getCategoryId() == null ? null : catNames.get(d.getCategoryId()),
                    d.getTags().stream().map(demo.dms.domain.Tag::getName).sorted().toList(),
                    d.getUploader(), d.getUpdatedAt(),
                    h.score(), snippet));
        }

        long total = res.hits().total() == null ? hits.size() : res.hits().total().value();
        return new SearchResultDto(total, page, size, hits);
    }
}
