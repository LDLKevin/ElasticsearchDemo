package demo.dms.repository;

import demo.dms.domain.DocumentVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, String> {

    List<DocumentVersion> findByDocumentIdOrderByVersionNoDesc(String documentId);

    Optional<DocumentVersion> findByDocumentIdAndVersionNo(String documentId, Integer versionNo);
}
