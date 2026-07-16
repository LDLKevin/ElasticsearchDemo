package demo.dms.repository;

import demo.dms.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String>, JpaSpecificationExecutor<Document> {

    List<Document> findByStatus(Document.Status status);

    boolean existsByCategoryIdAndStatus(String categoryId, Document.Status status);

    long countByStatus(Document.Status status);

    long countByStatusAndCreatedAtGreaterThanEqual(Document.Status status, Instant after);

    long countByStatusAndIndexStatus(Document.Status status, Document.IndexStatus indexStatus);

    @Query("select d.categoryId, count(d) from Document d where d.status = ?1 group by d.categoryId")
    List<Object[]> countByCategory(Document.Status status);
}
