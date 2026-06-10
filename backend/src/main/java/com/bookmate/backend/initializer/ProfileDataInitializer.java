package com.bookmate.backend.initializer;

/**
 * ProfileDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.FavoriteItemEntity;
import com.bookmate.backend.entity.ReadingHistoryEntity;
import com.bookmate.backend.repository.FavoriteItemRepository;
import com.bookmate.backend.repository.ReadingHistoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProfileDataInitializer {

    @Bean
    CommandLineRunner initFavorites(FavoriteItemRepository favorites, ReadingHistoryRepository history) {
        return args -> {
            if (favorites.count() == 0) {
                FavoriteItemEntity a = new FavoriteItemEntity();
                a.setUserId(1L);
                a.setTitle("《百年孤独》");
                a.setNote("魔幻现实主义经典，值得反复阅读");
                a.setType("favorite");
                FavoriteItemEntity b = new FavoriteItemEntity();
                b.setUserId(1L);
                b.setTitle("《人类简史》");
                b.setNote("重新理解人类文明发展脉络");
                b.setType("favorite");
                favorites.save(a);
                favorites.save(b);
            }
            if (history.count() == 0) {
                ReadingHistoryEntity a = new ReadingHistoryEntity();
                a.setUserId(1L);
                a.setTitle("《红楼梦》");
                a.setProgress("第642页 · 72%");
                ReadingHistoryEntity b = new ReadingHistoryEntity();
                b.setUserId(1L);
                b.setTitle("《三体》");
                b.setProgress("第76页 · 25%");
                history.save(a);
                history.save(b);
            }
        };
    }
}
