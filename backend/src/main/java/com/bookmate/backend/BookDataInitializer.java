package com.bookmate.backend;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class BookDataInitializer {

    @Bean
    CommandLineRunner initBooks(BookRepository repository) {
        return args -> {
            List<BookDto> samples = BookDto.sample();
            for (BookDto dto : samples) {
                BookEntity e = repository.findById(dto.id()).orElseGet(BookEntity::new);
                e.setId(dto.id());
                e.setTitle(dto.title());
                e.setAuthor(dto.author());
                e.setCoverUrl(dto.coverUrl());
                e.setDescription(dto.description());
                e.setCategory(dto.category());
                e.setRating(dto.rating());
                e.setPageCount(dto.pageCount());
                e.setReaderCount(dto.readerCount());
                repository.save(e);
            }
        };
    }
}
