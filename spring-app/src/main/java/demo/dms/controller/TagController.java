package demo.dms.controller;

import demo.dms.domain.Tag;
import demo.dms.repository.TagRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagRepository tags;

    public TagController(TagRepository tags) {
        this.tags = tags;
    }

    @GetMapping
    public List<String> list() {
        return tags.findAll().stream().map(Tag::getName).sorted().toList();
    }
}
