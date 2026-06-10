package com.bookmate.backend.initializer;

/**
 * BookGroupDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.BookGroupEntity;
import com.bookmate.backend.repository.BookGroupRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class BookGroupDataInitializer implements CommandLineRunner {

    private final BookGroupRepository repository;

    public BookGroupDataInitializer(BookGroupRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        repository.save(new BookGroupEntity("深夜读书会", "每晚10点一起安静阅读，分享今日感悟", null, 128, "百年孤独", "活跃"));
        repository.save(new BookGroupEntity("科幻迷聚集地", "三体、基地、沙丘——科幻爱好者的精神角落", null, 256, "三体", "活跃"));
        repository.save(new BookGroupEntity("文学经典共读", "每月一本经典文学作品，深度讨论与解读", null, 89, "红楼梦", "活跃"));
        repository.save(new BookGroupEntity("哲学沉思录", "从柏拉图到海德格尔，探索思想的边界", null, 67, "存在与时间", "活跃"));
        repository.save(new BookGroupEntity("商业与投资", "读书致富，从阅读中获取商业智慧", null, 192, "穷查理宝典", "活跃"));
        repository.save(new BookGroupEntity("诗歌的国度", "读诗、写诗，在文字中找到美", null, 43, "海子诗全集", "活跃"));
        repository.save(new BookGroupEntity("历史研读社", "以史为鉴，读懂过去才能看清未来", null, 156, "万历十五年", "活跃"));
        repository.save(new BookGroupEntity("心理探索家", "理解人心，阅读心理学经典著作", null, 74, "思考，快与慢", "活跃"));
    }
}
