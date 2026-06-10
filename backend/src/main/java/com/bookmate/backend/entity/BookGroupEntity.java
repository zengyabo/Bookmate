package com.bookmate.backend.entity;

/**
 * BookGroupEntity - BookGroup数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;

@Entity
@Table(name = "book_groups")
public class BookGroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 512)
    private String coverUrl;

    @Column(nullable = false)
    private int memberCount;

    @Column(length = 64)
    private String currentBook;

    @Column(length = 32)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String memberIds;

    public BookGroupEntity() {}

    public BookGroupEntity(String name, String description, String coverUrl, int memberCount, String currentBook, String status) {
        this.name = name;
        this.description = description;
        this.coverUrl = coverUrl;
        this.memberCount = memberCount;
        this.currentBook = currentBook;
        this.status = status;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
    public String getCurrentBook() { return currentBook; }
    public void setCurrentBook(String currentBook) { this.currentBook = currentBook; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMemberIds() { return memberIds; }
    public void setMemberIds(String memberIds) { this.memberIds = memberIds; }
}
