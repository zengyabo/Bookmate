package com.bookmate.backend.initializer;

/**
 * BookDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.SystemConfigEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.SystemConfigRepository;
import com.bookmate.backend.dto.BookDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class BookDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(BookDataInitializer.class);
    private static final String SEED_MARKER = "books_seeded";

    @Bean
    CommandLineRunner initBooks(BookRepository repository, SystemConfigRepository configRepo) {
        return args -> {
            long existingCount = repository.count();
            boolean alreadySeeded = configRepo.findByConfigKey(SEED_MARKER).isPresent();
            List<BookDto> samples = BookDto.sample();

            if (!alreadySeeded && existingCount == 0) {
                // First startup: create all sample books
                log.info("首次启动，创建 {} 本示例书籍", samples.size());
                for (BookDto dto : samples) {
                    BookEntity e = new BookEntity();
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
                SystemConfigEntity marker = new SystemConfigEntity();
                marker.setConfigKey(SEED_MARKER);
                marker.setConfigValue("true");
                configRepo.save(marker);
                log.info("示例书籍初始化完成");
            } else {
                // Subsequent startups: only UPDATE existing books, never re-create deleted ones
                if (!alreadySeeded) {
                    // Existing deployment without marker: set it now to prevent future re-creation
                    SystemConfigEntity marker = new SystemConfigEntity();
                    marker.setConfigKey(SEED_MARKER);
                    marker.setConfigValue("true");
                    configRepo.save(marker);
                    log.info("已有 {} 本书，设置种子标记，不会重建已删除的书籍", existingCount);
                }
                int updated = 0;
                for (BookDto dto : samples) {
                    var opt = repository.findById(dto.id());
                    if (opt.isPresent()) {
                        BookEntity e = opt.get();
                        e.setTitle(dto.title());
                        e.setAuthor(dto.author());
                        e.setCoverUrl(dto.coverUrl());
                        e.setDescription(dto.description());
                        e.setCategory(dto.category());
                        e.setRating(dto.rating());
                        e.setPageCount(dto.pageCount());
                        e.setReaderCount(dto.readerCount());
                        repository.save(e);
                        updated++;
                    }
                }
                if (updated > 0) {
                    log.info("更新了 {} 本已有书籍的元数据，跳过已删除的书籍", updated);
                }
            }
        };
    }
}
