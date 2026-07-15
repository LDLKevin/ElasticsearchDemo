package demo.dms.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "DMS_DOCUMENTS")
public class Document {

    public enum Status { ACTIVE, DELETED }
    public enum IndexStatus { OK, PENDING }

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 500)
    private String filename;

    @Column(length = 200)
    private String mime;

    private Long sizeBytes;

    @Column(length = 36)
    private String categoryId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private Status status = Status.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private IndexStatus indexStatus = IndexStatus.OK;

    private Integer currentVersion;

    @Column(length = 100)
    private String uploader;

    private Instant createdAt;

    private Instant updatedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "DMS_DOCUMENT_TAGS",
            joinColumns = @JoinColumn(name = "DOCUMENT_ID"),
            inverseJoinColumns = @JoinColumn(name = "TAG_ID"))
    private Set<Tag> tags = new LinkedHashSet<>();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getFilename() { return filename; }
    public void setFilename(String filename) { this.filename = filename; }
    public String getMime() { return mime; }
    public void setMime(String mime) { this.mime = mime; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public IndexStatus getIndexStatus() { return indexStatus; }
    public void setIndexStatus(IndexStatus indexStatus) { this.indexStatus = indexStatus; }
    public Integer getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(Integer currentVersion) { this.currentVersion = currentVersion; }
    public String getUploader() { return uploader; }
    public void setUploader(String uploader) { this.uploader = uploader; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Set<Tag> getTags() { return tags; }
    public void setTags(Set<Tag> tags) { this.tags = tags; }
}
