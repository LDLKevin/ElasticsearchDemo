package demo.dms.repository;

import demo.dms.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String>, JpaSpecificationExecutor<Document> {

    List<Document> findByStatus(Document.Status status);

    boolean existsByCategoryIdAndStatus(String categoryId, Document.Status status);
}
