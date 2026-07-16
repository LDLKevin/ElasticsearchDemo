package demo.dms.controller;

import demo.dms.dto.Dtos.DocumentDetailDto;
import demo.dms.dto.Dtos.DocumentDto;
import demo.dms.dto.Dtos.PageDto;
import demo.dms.dto.Dtos.StatsDto;
import demo.dms.service.DocumentService;
import demo.dms.service.DocumentService.FileContent;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public PageDto<DocumentDto> list(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "10") int size,
                                     @RequestParam(required = false) String categoryId,
                                     @RequestParam(required = false) String tag,
                                     @RequestParam(required = false) String filename) {
        return documentService.list(page, Math.min(size, 100), categoryId, tag, filename);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentDto upload(@RequestPart("file") MultipartFile file,
                              @RequestParam(required = false) String categoryId,
                              @RequestParam(required = false) List<String> tags,
                              Authentication auth) throws IOException {
        return documentService.upload(file, categoryId, tags, auth.getName());
    }

    @GetMapping("/stats")
    public StatsDto stats() {
        return documentService.stats();
    }

    @GetMapping("/{id}")
    public DocumentDetailDto get(@PathVariable String id) {
        return documentService.get(id);
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentDto addVersion(@PathVariable String id,
                                  @RequestPart("file") MultipartFile file,
                                  Authentication auth) throws IOException {
        return documentService.addVersion(id, file, auth.getName());
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> download(@PathVariable String id,
                                                        @RequestParam(required = false) Integer version)
            throws IOException {
        return stream(documentService.openFile(id, version), false);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<InputStreamResource> preview(@PathVariable String id,
                                                       @RequestParam(required = false) Integer version)
            throws IOException {
        return stream(documentService.openFile(id, version), true);
    }

    @GetMapping("/{id}/text")
    public Map<String, Object> text(@PathVariable String id,
                                    @RequestParam(required = false) Integer version) throws IOException {
        return Map.of("text", documentService.extractText(id, version));
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        documentService.delete(id);
        return Map.of("ok", true);
    }

    private static ResponseEntity<InputStreamResource> stream(FileContent fc, boolean inline) {
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(fc.filename(), java.nio.charset.StandardCharsets.UTF_8)
                .build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(disposition);
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (fc.mime() != null) {
            try {
                mediaType = MediaType.parseMediaType(fc.mime());
            } catch (Exception ignored) {
            }
        }
        headers.setContentType(mediaType);
        if (fc.sizeBytes() != null) {
            headers.setContentLength(fc.sizeBytes());
        }
        return ResponseEntity.ok().headers(headers).body(new InputStreamResource(fc.stream()));
    }
}
