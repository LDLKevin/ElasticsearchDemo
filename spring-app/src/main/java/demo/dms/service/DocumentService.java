package demo.dms.service;

import demo.dms.common.NotFoundException;
import demo.dms.domain.Category;
import demo.dms.domain.Document;
import demo.dms.domain.DocumentVersion;
import demo.dms.domain.Tag;
import demo.dms.dto.Dtos.*;
import demo.dms.repository.CategoryRepository;
import demo.dms.repository.DocumentRepository;
import demo.dms.repository.DocumentVersionRepository;
import demo.dms.repository.TagRepository;
import demo.dms.search.EsDoc;
import demo.dms.search.EsService;
import demo.dms.storage.StorageService;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documents;
    private final DocumentVersionRepository versions;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final StorageService storage;
    private final TextExtractionService extraction;
    private final EsService es;

    public DocumentService(DocumentRepository documents, DocumentVersionRepository versions,
                           CategoryRepository categories, TagRepository tags,
                           StorageService storage, TextExtractionService extraction, EsService es) {
        this.documents = documents;
        this.versions = versions;
        this.categories = categories;
        this.tags = tags;
        this.storage = storage;
        this.extraction = extraction;
        this.es = es;
    }

    /** 檔案內容 + metadata，供下載/預覽串流。 */
    public record FileContent(InputStream stream, String filename, String mime, Long sizeBytes) {}

    /** 純文字預覽的長度上限(字元)。 */
    private static final int TEXT_PREVIEW_LIMIT = 50_000;

    /** 即時 Tika 抽文字供前端純文字預覽(不支援版面渲染的格式 fallback 用)。 */
    public String extractText(String id, Integer version) throws IOException {
        FileContent fc = openFile(id, version);
        byte[] bytes;
        try (InputStream in = fc.stream()) {
            bytes = in.readAllBytes();
        }
        String text = extraction.extract(bytes, fc.filename());
        return text.length() > TEXT_PREVIEW_LIMIT ? text.substring(0, TEXT_PREVIEW_LIMIT) : text;
    }

    /** 首頁統計卡片與分類文件數。 */
    public StatsDto stats() {
        Instant weekStart = LocalDate.now(ZoneId.systemDefault())
                .with(DayOfWeek.MONDAY).atStartOfDay(ZoneId.systemDefault()).toInstant();
        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        for (Object[] row : documents.countByCategory(Document.Status.ACTIVE)) {
            categoryCounts.put(row[0] == null ? "" : (String) row[0], (Long) row[1]);
        }
        return new StatsDto(
                documents.countByStatus(Document.Status.ACTIVE),
                documents.countByStatusAndCreatedAtGreaterThanEqual(Document.Status.ACTIVE, weekStart),
                documents.countByStatusAndIndexStatus(Document.Status.ACTIVE, Document.IndexStatus.PENDING),
                categoryCounts);
    }

    @Transactional
    public DocumentDto upload(MultipartFile file, String categoryId, List<String> tagNames, String userId)
            throws IOException {
        byte[] content = file.getBytes();
        String filename = sanitizeFilename(file.getOriginalFilename());
        String resolvedCategoryId = resolveCategoryId(categoryId);

        String id = UUID.randomUUID().toString();
        Instant now = Instant.now();
        String path = id + "/v1_" + filename;

        Document doc = new Document();
        doc.setId(id);
        doc.setFilename(filename);
        doc.setMime(extraction.detectMime(content, filename));
        doc.setSizeBytes((long) content.length);
        doc.setCategoryId(resolvedCategoryId);
        doc.setStatus(Document.Status.ACTIVE);
        doc.setCurrentVersion(1);
        doc.setUploader(userId);
        doc.setCreatedAt(now);
        doc.setUpdatedAt(now);
        doc.setTags(resolveTags(tagNames));

        storage.store(path, new ByteArrayInputStream(content));

        DocumentVersion ver = newVersion(id, 1, filename, path, content.length, userId, now);
        documents.save(doc);
        versions.save(ver);

        indexToEs(doc, extraction.extract(content, filename));
        return toDto(doc, categoryNameMap());
    }

    @Transactional
    public DocumentDto addVersion(String docId, MultipartFile file, String userId) throws IOException {
        Document doc = activeDoc(docId);
        byte[] content = file.getBytes();
        String filename = sanitizeFilename(file.getOriginalFilename());
        int nextVer = doc.getCurrentVersion() + 1;
        Instant now = Instant.now();
        String path = docId + "/v" + nextVer + "_" + filename;

        storage.store(path, new ByteArrayInputStream(content));

        doc.setFilename(filename);
        doc.setMime(extraction.detectMime(content, filename));
        doc.setSizeBytes((long) content.length);
        doc.setCurrentVersion(nextVer);
        doc.setUpdatedAt(now);

        versions.save(newVersion(docId, nextVer, filename, path, content.length, userId, now));
        documents.save(doc);

        indexToEs(doc, extraction.extract(content, filename));
        return toDto(doc, categoryNameMap());
    }

    @Transactional
    public void delete(String docId) {
        Document doc = activeDoc(docId);
        doc.setStatus(Document.Status.DELETED);
        doc.setUpdatedAt(Instant.now());
        documents.save(doc);
        try {
            es.deleteDoc(docId);
        } catch (IOException e) {
            log.warn("ES delete failed for {} (index may be stale until reindex): {}", docId, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public DocumentDetailDto get(String docId) {
        Document doc = activeDoc(docId);
        List<VersionDto> vers = versions.findByDocumentIdOrderByVersionNoDesc(docId).stream()
                .map(v -> new VersionDto(v.getVersionNo(), v.getFilename(), v.getSizeBytes(),
                        v.getUploadedBy(), v.getUploadedAt()))
                .toList();
        return new DocumentDetailDto(toDto(doc, categoryNameMap()), vers);
    }

    @Transactional(readOnly = true)
    public PageDto<DocumentDto> list(int page, int size, String categoryId, String tag, String filename) {
        Specification<Document> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("status"), Document.Status.ACTIVE));
            if (categoryId != null && !categoryId.isBlank()) {
                ps.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (filename != null && !filename.isBlank()) {
                ps.add(cb.like(cb.lower(root.get("filename")), "%" + filename.toLowerCase() + "%"));
            }
            if (tag != null && !tag.isBlank()) {
                ps.add(cb.equal(root.join("tags").get("name"), tag));
            }
            if (query != null) {
                query.distinct(true);
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Document> result = documents.findAll(spec,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt")));
        Map<String, String> catNames = categoryNameMap();
        List<DocumentDto> items = result.getContent().stream().map(d -> toDto(d, catNames)).toList();
        return new PageDto<>(result.getTotalElements(), page, size, items);
    }

    @Transactional(readOnly = true)
    public FileContent openFile(String docId, Integer versionNo) throws IOException {
        Document doc = activeDoc(docId);
        int ver = versionNo == null ? doc.getCurrentVersion() : versionNo;
        DocumentVersion v = versions.findByDocumentIdAndVersionNo(docId, ver)
                .orElseThrow(() -> new NotFoundException("找不到版本 v" + ver));
        String mime = ver == doc.getCurrentVersion() ? doc.getMime() : null;
        return new FileContent(storage.read(v.getStoragePath()), v.getFilename(), mime, v.getSizeBytes());
    }

    /** 供 ReindexService 使用：讀取目前版本的檔案內容。 */
    @Transactional(readOnly = true)
    public byte[] readCurrentContent(Document doc) throws IOException {
        DocumentVersion v = versions.findByDocumentIdAndVersionNo(doc.getId(), doc.getCurrentVersion())
                .orElseThrow(() -> new NotFoundException("找不到版本資料: " + doc.getId()));
        try (InputStream in = storage.read(v.getStoragePath())) {
            return in.readAllBytes();
        }
    }

    public Map<String, String> categoryNameMap() {
        return categories.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
    }

    public static DocumentDto toDto(Document d, Map<String, String> categoryNames) {
        return new DocumentDto(
                d.getId(), d.getFilename(), d.getMime(), d.getSizeBytes(),
                d.getCategoryId(),
                d.getCategoryId() == null ? null : categoryNames.get(d.getCategoryId()),
                d.getTags().stream().map(Tag::getName).sorted().toList(),
                d.getUploader(), d.getCurrentVersion(), d.getIndexStatus().name(),
                d.getCreatedAt(), d.getUpdatedAt());
    }

    public static EsDoc toEsDoc(Document doc, String text) {
        return new EsDoc(doc.getId(), doc.getFilename(), text, doc.getCategoryId(),
                doc.getTags().stream().map(Tag::getName).sorted().toList(),
                doc.getUploader(), doc.getUpdatedAt());
    }

    private void indexToEs(Document doc, String text) {
        try {
            es.indexDoc(toEsDoc(doc, text));
            doc.setIndexStatus(Document.IndexStatus.OK);
        } catch (Exception e) {
            log.warn("ES index failed for {}, marked PENDING: {}", doc.getId(), e.getMessage());
            doc.setIndexStatus(Document.IndexStatus.PENDING);
        }
        documents.save(doc);
    }

    private Document activeDoc(String docId) {
        Document doc = documents.findById(docId)
                .orElseThrow(() -> new NotFoundException("找不到文件: " + docId));
        if (doc.getStatus() != Document.Status.ACTIVE) {
            throw new NotFoundException("文件已刪除: " + docId);
        }
        return doc;
    }

    private String resolveCategoryId(String categoryId) {
        if (categoryId == null || categoryId.isBlank()) {
            return null;
        }
        if (!categories.existsById(categoryId)) {
            throw new IllegalArgumentException("分類不存在: " + categoryId);
        }
        return categoryId;
    }

    private Set<Tag> resolveTags(List<String> tagNames) {
        if (tagNames == null) {
            return new LinkedHashSet<>();
        }
        return tagNames.stream()
                .map(String::trim)
                .filter(n -> !n.isEmpty())
                .distinct()
                .map(name -> tags.findByName(name).orElseGet(() -> {
                    Tag t = new Tag();
                    t.setId(UUID.randomUUID().toString());
                    t.setName(name);
                    return tags.save(t);
                }))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static DocumentVersion newVersion(String docId, int no, String filename, String path,
                                              long size, String userId, Instant at) {
        DocumentVersion v = new DocumentVersion();
        v.setId(UUID.randomUUID().toString());
        v.setDocumentId(docId);
        v.setVersionNo(no);
        v.setFilename(filename);
        v.setStoragePath(path);
        v.setSizeBytes(size);
        v.setUploadedBy(userId);
        v.setUploadedAt(at);
        return v;
    }

    private static String sanitizeFilename(String original) {
        String name = (original == null || original.isBlank()) ? "file" : original;
        // 只留最後一段（防路徑注入），並移除檔案系統不允許的字元
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.replaceAll("[<>:\"|?*]", "_");
    }
}
