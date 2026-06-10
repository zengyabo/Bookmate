package com.bookmate.backend.initializer;

/**
 * PostDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.PostEntity;
import com.bookmate.backend.repository.PostRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Configuration
public class PostDataInitializer {

    @Bean
    CommandLineRunner initPosts(PostRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                PostEntity a = new PostEntity();
                a.setUserId(1L);
                a.setAuthorName("林知白");
                a.setBookId(1L);
                a.setContent("刚读完《红楼梦》，黛玉葬花那一段写得太美了。花落人亡两不知，每次读到都忍不住落泪。");
                a.setAiSummary("情感真挚，对《红楼梦》经典片段的深刻感触。");
                a.setLikes(124);
                a.setComments(12);
                a.setCreatedAt(LocalDateTime.now().minusHours(2));

                PostEntity b = new PostEntity();
                b.setUserId(1L);
                b.setAuthorName("沈望川");
                b.setBookId(2L);
                b.setContent("《三体》里黑暗森林法则让人脊背发凉。刘慈欣用硬科幻的外壳，包裹了最深刻的文明反思。");
                b.setAiSummary("对《三体》核心思想的精准概括，引入文明层面的思考。");
                b.setLikes(89);
                b.setComments(8);
                b.setCreatedAt(LocalDateTime.now().minusHours(5));

                PostEntity c = new PostEntity();
                c.setUserId(1L);
                c.setAuthorName("苏听雨");
                c.setBookId(3L);
                c.setContent("余华的《活着》让我重新思考生命的意义。福贵的一生就是中国半个世纪的缩影，苦难中透着坚韧。");
                c.setAiSummary("从《活着》中提炼出关于生命韧性的深刻感悟。");
                c.setLikes(67);
                c.setComments(5);
                c.setCreatedAt(LocalDateTime.now().minusHours(8));

                repository.save(a);
                repository.save(b);
                repository.save(c);
            }
        };
    }
}
