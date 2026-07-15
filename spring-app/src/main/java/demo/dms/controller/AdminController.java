package demo.dms.controller;

import demo.dms.service.ReindexService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReindexService reindexService;

    public AdminController(ReindexService reindexService) {
        this.reindexService = reindexService;
    }

    @PostMapping("/reindex")
    public Map<String, Object> reindex() throws IOException {
        return reindexService.reindexAll();
    }
}
