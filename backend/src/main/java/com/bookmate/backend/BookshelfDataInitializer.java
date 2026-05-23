package com.bookmate.backend;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BookshelfDataInitializer {

    @Bean
    CommandLineRunner initBookshelf(BookshelfItemRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                BookshelfItemEntity a = new BookshelfItemEntity();
                a.setUserId(1L);
                a.setBookId(1L);
                a.setTitle("红楼梦");
                a.setCoverUrl("https://picsum.photos/seed/bookmate-classic-1/320/480");
                a.setProgress(72);
                a.setCurrentPage(642);
                a.setStatus("reading");

                BookshelfItemEntity b = new BookshelfItemEntity();
                b.setUserId(1L);
                b.setBookId(2L);
                b.setTitle("三体");
                b.setCoverUrl("https://picsum.photos/seed/bookmate-classic-2/320/480");
                b.setProgress(25);
                b.setCurrentPage(76);
                b.setStatus("reading");

                BookshelfItemEntity c = new BookshelfItemEntity();
                c.setUserId(2L);
                c.setBookId(3L);
                c.setTitle("活着");
                c.setCoverUrl("https://picsum.photos/seed/bookmate-classic-3/320/480");
                c.setProgress(45);
                c.setCurrentPage(86);
                c.setStatus("reading");

                repository.save(a);
                repository.save(b);
                repository.save(c);
            }
        };
    }
}
