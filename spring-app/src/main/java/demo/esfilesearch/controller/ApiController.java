
package demo.esfilesearch.controller;

import co.elastic.clients.elasticsearch.core.SearchResponse;
import demo.esfilesearch.model.Doc;
import demo.esfilesearch.service.EsService;
import demo.esfilesearch.service.FileService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class ApiController {

    private final FileService fileService;
    private final EsService esService;

    public ApiController(FileService fileService, EsService esService) {
        this.fileService = fileService;
        this.esService = esService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(@RequestPart("file") MultipartFile file) throws Exception {
        Doc doc = fileService.saveAndExtract(file);
        esService.indexDoc(doc);
        return Map.of("ok", true, "id", doc.id(), "filename", doc.filename());
    }

    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam("q") String q,
                                      @RequestParam(value = "size", defaultValue = "10") int size) throws Exception {
        SearchResponse<Map> res = esService.search(q, size);
        List<Map<String, Object>> hits = res.hits().hits().stream().map(h -> {
            Map<String, Object> source = (Map<String, Object>) h.source();
            Map<String, List<String>> hl = h.highlight();
            return Map.of(
                    "id", h.id(),
                    "score", h.score(),
                    "filename", source.get("filename"),
                    "path", source.get("path"),
                    "mime", source.get("mime"),
                    "snippet", hl != null && hl.get("text") != null ? String.join(" … ", hl.get("text")) : ""
            );
        }).toList();
        long total = res.hits().total() == null ? hits.size() : res.hits().total().value();
        return Map.of("total", total, "hits", hits);
    }
}
