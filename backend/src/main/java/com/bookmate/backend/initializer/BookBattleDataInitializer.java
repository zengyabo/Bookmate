package com.bookmate.backend.initializer;

/**
 * BookBattleDataInitializer - 数据初始化器
 * 应用启动时运行，初始化示例数据或默认配置
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.BookBattleEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookBattleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Configuration
public class BookBattleDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(BookBattleDataInitializer.class);

    @Bean
    CommandLineRunner initBattles(BookBattleRepository battleRepository, BookRepository bookRepository) {
        return args -> {
            try {
                // Always try to generate fresh battles
                List<BookBattleEntity> activeBattles = battleRepository.findCurrentBattles();
                if (activeBattles.size() >= 2) {
                    log.info("已有{}场进行中的对决，跳过初始化", activeBattles.size());
                    return;
                }

                List<BookEntity> topBooks = new ArrayList<>(bookRepository.findAll(
                    PageRequest.of(0, 12, Sort.by(Sort.Direction.DESC, "readerCount"))
                ).getContent());

                if (topBooks.size() < 4) {
                    log.warn("书籍数量不足（需要至少4本），跳过对决初始化");
                    return;
                }

                Collections.shuffle(topBooks);
                int battleCount = 0;

                // Create 2 active battles
                for (int i = 0; i < 4 && battleCount < 2; i += 2) {
                    BookEntity bookA = topBooks.get(i);
                    BookEntity bookB = topBooks.get(i + 1);
                    String title = (battleCount == 0 ? "今日" : "本周") + "对决：" + bookA.getTitle() + " VS " + bookB.getTitle();
                    BookBattleEntity battle = new BookBattleEntity(
                        bookA.getId(), bookB.getId(),
                        title,
                        LocalDateTime.now().plusDays(7)
                    );
                    battleRepository.save(battle);
                    log.info("初始化对决{}: id={}, {} VS {}", battleCount + 1, battle.getId(), bookA.getTitle(), bookB.getTitle());
                    battleCount++;
                }

                // Create a finished battle for leaderboard
                if (topBooks.size() >= 6) {
                    BookEntity bookE = topBooks.get(4);
                    BookEntity bookF = topBooks.get(5);
                    BookBattleEntity finished = new BookBattleEntity(
                        bookE.getId(), bookF.getId(),
                        "经典对决：" + bookE.getTitle() + " VS " + bookF.getTitle(),
                        LocalDateTime.now().minusDays(1)
                    );
                    finished.setVotesA(42);
                    finished.setVotesB(35);
                    finished.setActive(false);
                    battleRepository.save(finished);
                    log.info("初始化历史对决: id={}", finished.getId());
                }
            } catch (Exception e) {
                log.error("对决初始化失败", e);
            }
        };
    }
}
