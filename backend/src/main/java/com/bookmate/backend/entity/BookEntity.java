package com.bookmate.backend.entity;

/**
 * BookEntity - Book数据实体类
 * JPA 实体，映射数据库表，定义字段和约束
 */

import jakarta.persistence.*;

@Entity
@Table(name = "books")
public class BookEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false, length = 1024)
    private String coverUrl;

    @Column(nullable = false, length = 2048)
    private String description;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private double rating;

    @Column(nullable = false)
    private int pageCount;

    @Column(nullable = false)
    private int readerCount;

    @Column(length = 512)
    private String tags;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public int getPageCount() { return pageCount; }
    public void setPageCount(int pageCount) { this.pageCount = pageCount; }
    public int getReaderCount() { return readerCount; }
    public void setReaderCount(int readerCount) { this.readerCount = readerCount; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public BookEntity() {}

    public BookEntity(Long id, String title, String author, String coverUrl, String description, String category, int pageCount, double rating, int readerCount, String tags) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.coverUrl = coverUrl;
        this.description = description;
        this.category = category;
        this.rating = rating;
        this.pageCount = pageCount;
        this.readerCount = readerCount;
        this.tags = tags;
    }
}
