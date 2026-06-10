package com.bookmate.backend.initializer;

/**
 * BookshelfDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.entity.SystemConfigEntity;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.SystemConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BookshelfDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(BookshelfDataInitializer.class);
    private static final String SEED_MARKER = "bookshelf_seeded";

    @Bean
    CommandLineRunner initBookshelf(BookshelfItemRepository repository, SystemConfigRepository configRepo) {
        return args -> {
            boolean alreadySeeded = configRepo.findByConfigKey(SEED_MARKER).isPresent();

            if (!alreadySeeded && repository.count() == 0) {
                log.info("首次启动，创建示例书架数据");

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

                SystemConfigEntity marker = new SystemConfigEntity();
                marker.setConfigKey(SEED_MARKER);
                marker.setConfigValue("true");
                configRepo.save(marker);
                log.info("示例书架数据初始化完成");
            } else if (!alreadySeeded) {
                // Existing deployment: set marker so admin changes never get overwritten
                SystemConfigEntity marker = new SystemConfigEntity();
                marker.setConfigKey(SEED_MARKER);
                marker.setConfigValue("true");
                configRepo.save(marker);
                log.info("书架已有数据，设置种子标记");
            }
        };
    }
}
