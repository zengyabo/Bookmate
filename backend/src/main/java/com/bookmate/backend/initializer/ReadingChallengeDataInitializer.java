package com.bookmate.backend.initializer;

/**
 * ReadingChallengeDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.ReadingChallengeEntity;
import com.bookmate.backend.repository.ReadingChallengeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ReadingChallengeDataInitializer implements CommandLineRunner {

    private final ReadingChallengeRepository repository;

    public ReadingChallengeDataInitializer(ReadingChallengeRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        repository.save(new ReadingChallengeEntity("年度阅读计划", "在2026年完成24本书的阅读目标", 24, "2026-01-01", "2026-12-31", "年度"));
        repository.save(new ReadingChallengeEntity("夏季阅读马拉松", "6-8月期间阅读8本书", 8, "2026-06-01", "2026-08-31", "季节"));
        repository.save(new ReadingChallengeEntity("经典文学挑战", "读完12本世界经典文学名著", 12, "2026-01-01", "2026-12-31", "主题"));
        repository.save(new ReadingChallengeEntity("科幻探索之旅", "阅读10本科幻小说，拓展想象力", 10, "2026-03-01", "2026-09-30", "主题"));
        repository.save(new ReadingChallengeEntity("每周一书", "坚持每周读完一本书，全年52本", 52, "2026-01-01", "2026-12-31", "年度"));
        repository.save(new ReadingChallengeEntity("哲学入门", "读完6本哲学入门经典", 6, "2026-04-01", "2026-10-31", "主题"));
    }
}
