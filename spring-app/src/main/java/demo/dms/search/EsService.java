package demo.dms.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.HighlighterEncoder;
import co.elastic.clients.util.NamedValue;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

/**
 * ES 低階操作：索引管理、單筆索引/刪除、搜尋。索引是衍生資料，可由 ReindexService 重建。
 */
@Service
public class EsService {

    private static final String MAPPING_JSON = """
            {
              "settings": {
                "index": { "number_of_shards": 1, "number_of_replicas": 0 }
              },
              "mappings": {
                "properties": {
                  "docId":      { "type": "keyword" },
                  "filename":   { "type": "text", "fields": { "kw": { "type": "keyword" } } },
                  "text":       { "type": "text" },
                  "categoryId": { "type": "keyword" },
                  "tags":       { "type": "keyword" },
                  "uploader":   { "type": "keyword" },
                  "uploadedAt": { "type": "date" }
                }
              }
            }
            """;

    private final ElasticsearchClient es;
    private final String index;

    public EsService(ElasticsearchClient es, @Value("${elasticsearch.index}") String index) {
        this.es = es;
        this.index = index;
    }

    @PostConstruct
    public void ensureIndex() throws IOException {
        boolean exists = es.indices().exists(b -> b.index(index)).value();
        if (!exists) {
            createIndex();
        }
    }

    public void recreateIndex() throws IOException {
        boolean exists = es.indices().exists(b -> b.index(index)).value();
        if (exists) {
            es.indices().delete(d -> d.index(index));
        }
        createIndex();
    }

    private void createIndex() throws IOException {
        es.indices().create(c -> c.index(index).withJson(new StringReader(MAPPING_JSON)));
    }

    public void indexDoc(EsDoc doc) throws IOException {
        es.index(i -> i.index(index).id(doc.docId()).document(doc).refresh(Refresh.True));
    }

    public void deleteDoc(String docId) throws IOException {
        es.delete(d -> d.index(index).id(docId).refresh(Refresh.True));
    }

    public SearchResponse<EsDoc> search(String q, int page, int size,
                                        String categoryId, List<String> tags) throws IOException {
        Query main = (q == null || q.isBlank())
                ? Query.of(b -> b.matchAll(m -> m))
                : Query.of(b -> b.multiMatch(m -> m.query(q).fields("text", "filename")));

        List<Query> filters = new ArrayList<>();
        if (categoryId != null && !categoryId.isBlank()) {
            filters.add(Query.of(b -> b.term(t -> t.field("categoryId").value(categoryId))));
        }
        if (tags != null && !tags.isEmpty()) {
            List<FieldValue> values = tags.stream().map(FieldValue::of).toList();
            filters.add(Query.of(b -> b.terms(t -> t.field("tags").terms(v -> v.value(values)))));
        }

        return es.search(s -> s
                        .index(index)
                        .from(page * size)
                        .size(size)
                        .source(src -> src.filter(f -> f.excludes("text")))
                        .query(qb -> qb.bool(b -> b.must(main).filter(filters)))
                        // encoder=html：讓文件內容本身的 HTML 被跳脫，前端才能安全渲染 <mark>
                        .highlight(h -> h
                                .encoder(HighlighterEncoder.Html)
                                .fields(NamedValue.of("text", HighlightField.of(
                                f -> f.preTags("<mark>").postTags("</mark>")
                                        .numberOfFragments(2).fragmentSize(150))))),
                EsDoc.class);
    }
}
