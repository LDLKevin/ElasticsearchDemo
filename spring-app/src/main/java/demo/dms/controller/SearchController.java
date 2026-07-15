package demo.dms.controller;

import demo.dms.dto.Dtos.SearchResultDto;
import demo.dms.service.SearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public SearchResultDto search(@RequestParam String q,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  @RequestParam(required = false) String categoryId,
                                  @RequestParam(required = false) List<String> tags) throws IOException {
        return searchService.search(q, page, Math.min(size, 100), categoryId, tags);
    }
}
