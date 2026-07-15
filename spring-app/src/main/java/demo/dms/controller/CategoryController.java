package demo.dms.controller;

import demo.dms.common.NotFoundException;
import demo.dms.domain.Category;
import demo.dms.domain.Document;
import demo.dms.dto.Dtos.CategoryDto;
import demo.dms.dto.Dtos.CategoryRequest;
import demo.dms.repository.CategoryRepository;
import demo.dms.repository.DocumentRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categories;
    private final DocumentRepository documents;

    public CategoryController(CategoryRepository categories, DocumentRepository documents) {
        this.categories = categories;
        this.documents = documents;
    }

    @GetMapping
    public List<CategoryDto> list() {
        return categories.findAllByOrderByNameAsc().stream()
                .map(c -> new CategoryDto(c.getId(), c.getName(), c.getParentId()))
                .toList();
    }

    @PostMapping
    @Transactional
    public CategoryDto create(@Valid @RequestBody CategoryRequest req, Authentication auth) {
        String parentId = normalizeParent(req.parentId());
        if (parentId != null && !categories.existsById(parentId)) {
            throw new IllegalArgumentException("上層分類不存在");
        }
        if (categories.existsByNameAndParentId(req.name().trim(), parentId)) {
            throw new IllegalArgumentException("同層已有同名分類");
        }
        Category c = new Category();
        c.setId(UUID.randomUUID().toString());
        c.setName(req.name().trim());
        c.setParentId(parentId);
        c.setCreatedBy(auth.getName());
        categories.save(c);
        return new CategoryDto(c.getId(), c.getName(), c.getParentId());
    }

    @PutMapping("/{id}")
    @Transactional
    public CategoryDto rename(@PathVariable String id, @Valid @RequestBody CategoryRequest req) {
        Category c = categories.findById(id)
                .orElseThrow(() -> new NotFoundException("找不到分類: " + id));
        c.setName(req.name().trim());
        categories.save(c);
        return new CategoryDto(c.getId(), c.getName(), c.getParentId());
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, Object> delete(@PathVariable String id) {
        if (!categories.existsById(id)) {
            throw new NotFoundException("找不到分類: " + id);
        }
        if (categories.existsByParentId(id)) {
            throw new IllegalArgumentException("此分類下還有子分類，請先刪除子分類");
        }
        if (documents.existsByCategoryIdAndStatus(id, Document.Status.ACTIVE)) {
            throw new IllegalArgumentException("此分類下還有文件，請先移除或刪除文件");
        }
        categories.deleteById(id);
        return Map.of("ok", true);
    }

    private static String normalizeParent(String parentId) {
        return (parentId == null || parentId.isBlank()) ? null : parentId;
    }
}
