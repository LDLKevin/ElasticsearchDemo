
package demo.esfilesearch.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.MultiMatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.util.NamedValue;
import demo.esfilesearch.model.Doc;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;

@Service
public class EsService {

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
            es.indices().create(c -> c.index(index).withJson(new StringReader("""
            {
              "settings": {
                "index": { "number_of_shards": 1, "number_of_replicas": 0 }
              },
              "mappings": {
                "properties": {
                  "filename":   { "type": "keyword" },
                  "mime":       { "type": "keyword" },
                  "path":       { "type": "keyword" },
                  "text":       { "type": "text"    },
                  "tags":       { "type": "keyword" },
                  "uploadedAt": { "type": "date"    }
                }
              }
            }
            """)));
        }
    }

    public void indexDoc(Doc d) throws IOException {
        es.index(i -> i.index(index).id(d.id()).document(d));
        es.indices().refresh(r -> r.index(index));
    }

    public SearchResponse<Map> search(String q, int size) throws IOException {
        return es.search(s -> s
                .index(index)
                .size(size)
                .query(qb -> qb.bool(b -> b
                        .should(shouldQuery("text", q))
                        .should(shouldQuery("filename", q))
                ))
                .highlight(h -> h
                        .fields(NamedValue.of("text", HighlightField.of(
                                f -> f.preTags("<mark>").postTags("</mark>").numberOfFragments(2).fragmentSize(120))))
                ),
                Map.class
        );
    }

    private static Query shouldQuery(String field, String q) {
        return MultiMatchQuery.of(m -> m
                .query(q)
                .fields(field)
                .type(co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType.BestFields)
        )._toQuery();
    }
}
