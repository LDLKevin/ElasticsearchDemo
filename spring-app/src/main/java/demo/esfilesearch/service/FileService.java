
package demo.esfilesearch.service;

import demo.esfilesearch.model.Doc;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FileService {

    private final Path uploadDir;
    private final Tika tika = new Tika();

    public FileService(@Value("${app.upload-dir}") String dir) throws Exception {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
    }

    public Doc saveAndExtract(MultipartFile file) throws Exception {
        String id = UUID.randomUUID().toString();
        String originalName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        Path target = uploadDir.resolve(id + "_" + originalName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String mime = tika.detect(target);
        String text = extractText(target);

        return new Doc(
                id,
                originalName,
                mime,
                target.toString(),
                text,
                List.of(),
                Instant.now()
        );
    }

    private String extractText(Path path) throws Exception {
        Metadata md = new Metadata();
        try (InputStream is = Files.newInputStream(path)) {
            return tika.parseToString(is, md);
        }
    }
}
