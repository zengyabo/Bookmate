package com.bookmate.backend.initializer;

/**
 * AchievementDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.AchievementEntity;
import com.bookmate.backend.repository.AchievementRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AchievementDataInitializer implements CommandLineRunner {

    private final AchievementRepository repository;

    public AchievementDataInitializer(AchievementRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        repository.save(new AchievementEntity("初次到访", "注册并登录BookMate", null, "入门", 1, "次"));
        repository.save(new AchievementEntity("阅读新星", "完成第1本书的阅读", null, "阅读", 1, "本"));
        repository.save(new AchievementEntity("书虫初成", "累计阅读5本书", null, "阅读", 5, "本"));
        repository.save(new AchievementEntity("阅读达人", "累计阅读20本书", null, "阅读", 20, "本"));
        repository.save(new AchievementEntity("知识海洋", "累计阅读50本书", null, "阅读", 50, "本"));
        repository.save(new AchievementEntity("笔耕不辍", "写下第1条想法", null, "互动", 1, "条"));
        repository.save(new AchievementEntity("思想火花", "累计写下20条想法", null, "互动", 20, "条"));
        repository.save(new AchievementEntity("社交达人", "获得10个关注者", null, "社交", 10, "人"));
        repository.save(new AchievementEntity("人气之星", "获得50个关注者", null, "社交", 50, "人"));
        repository.save(new AchievementEntity("坚持不懈", "连续7天阅读", null, "毅力", 7, "天"));
        repository.save(new AchievementEntity("阅读马拉松", "连续30天阅读", null, "毅力", 30, "天"));
        repository.save(new AchievementEntity("评论家", "发表第1篇书评", null, "互动", 1, "篇"));
        repository.save(new AchievementEntity("AI思想者", "与AI助手对话50次", null, "探索", 50, "次"));
    }
}
