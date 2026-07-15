package demo.dms.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "DMS_DOCUMENT_VERSIONS",
        uniqueConstraints = @UniqueConstraint(columnNames = {"DOCUMENT_ID", "VERSION_NO"}))
public class DocumentVersion {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "DOCUMENT_ID", length = 36, nullable = false)
    private String documentId;

    @Column(name = "VERSION_NO", nullable = false)
    private Integer versionNo;

    @Column(nullable = false, length = 500)
    private String filename;

    @Column(length = 1000, nullable = false)
    private String storagePath;

    private Long sizeBytes;

    @Column(length = 100)
    private String uploadedBy;

    private Instant uploadedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }
    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
}
