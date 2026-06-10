package com.bookmate.backend.controller;

/**
 * BookBattleController - BookBattle模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookEntity;
import com.bookmate.backend.entity.BookBattleEntity;
import com.bookmate.backend.entity.BookBattleVoteEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookBattleRepository;
import com.bookmate.backend.repository.BookBattleVoteRepository;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.exception.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/battles")
public class BookBattleController {

    private static final Logger log = LoggerFactory.getLogger(BookBattleController.class);

    private final BookBattleRepository battleRepository;
    private final BookBattleVoteRepository voteRepository;
    private final BookRepository bookRepository;

    public BookBattleController(BookBattleRepository battleRepository,
                                BookBattleVoteRepository voteRepository,
                                BookRepository bookRepository) {
        this.battleRepository = battleRepository;
        this.voteRepository = voteRepository;
        this.bookRepository = bookRepository;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) throw new AuthException("请先登录");
        return userId;
    }

    @GetMapping("/current")
    @Transactional
    public ApiResponse<List<Map<String, Object>>> getCurrentBattles(
            @RequestParam(defaultValue = "false") boolean refresh,
            HttpServletRequest request) {
        Long userId;
        try { userId = getAuthenticatedUserId(request); } catch (Exception e) { userId = null; }

        List<Map<String, Object>> result = new ArrayList<>();

        // If refresh requested, deactivate all active battles
        if (refresh) {
            List<BookBattleEntity> active = battleRepository.findCurrentBattles();
            for (BookBattleEntity b : active) {
                b.setActive(false);
                battleRepository.save(b);
            }
            log.info("刷新对决：已停用 {} 场旧对决", active.size());
        }

        try {
            List<BookBattleEntity> battles = battleRepository.findCurrentBattles();
            log.info("查询到 {} 场进行中的对决", battles.size());
            for (BookBattleEntity battle : battles) {
                result.add(buildBattleDto(battle, userId));
            }
        } catch (Exception e) {
            log.error("查询当前对决失败: {}", e.getMessage(), e);
        }

        // If fewer than 2 active battles, generate more from top books
        if (result.size() < 2) {
            try {
                long bookCount = bookRepository.count();
                log.info("数据库共有 {} 本书，尝试自动生成对决", bookCount);

                List<BookEntity> topBooks = new ArrayList<>(bookRepository.findAll(
                    org.springframework.data.domain.PageRequest.of(0, 10,
                        org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "readerCount"))
                ).getContent());

                log.info("查询到 {} 本热门书籍", topBooks.size());

                int needed = 2 - result.size();
                int generated = 0;
                Collections.shuffle(topBooks);

                for (int i = 0; i + 1 < topBooks.size() && generated < needed; i += 2) {
                    BookEntity bookA = topBooks.get(i);
                    BookEntity bookB = topBooks.get(i + 1);

                    BookBattleEntity b = new BookBattleEntity(
                        bookA.getId(), bookB.getId(),
                        "本周对决：" + bookA.getTitle() + " VS " + bookB.getTitle(),
                        LocalDateTime.now().plusDays(7)
                    );
                    b = battleRepository.save(b);
                    result.add(buildBattleDto(b, userId));
                    generated++;
                    log.info("自动生成新对决: id={}, {} VS {}", b.getId(), bookA.getTitle(), bookB.getTitle());
                }
            } catch (Exception e) {
                log.error("自动生成对决失败", e);
            }
        }

        return ApiResponse.ok(result, "获取成功");
    }

    @GetMapping("/leaderboard")
    public ApiResponse<List<Map<String, Object>>> getLeaderboard() {
        List<BookBattleEntity> finished = battleRepository.findFinishedBattles();
        List<Map<String, Object>> result = new ArrayList<>();

        for (BookBattleEntity battle : finished) {
            int totalVotes = battle.getVotesA() + battle.getVotesB();
            if (totalVotes == 0) continue;

            String winner = battle.getVotesA() > battle.getVotesB() ? "A" : "B";
            Long winnerBookId = winner.equals("A") ? battle.getBookAId() : battle.getBookBId();
            var winnerBook = bookRepository.findById(winnerBookId);

            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("battleId", battle.getId());
            dto.put("title", battle.getTitle());
            dto.put("winnerTitle", winnerBook.map(BookEntity::getTitle).orElse("未知"));
            dto.put("winnerCoverUrl", winnerBook.map(BookEntity::getCoverUrl).orElse(""));
            dto.put("votesA", battle.getVotesA());
            dto.put("votesB", battle.getVotesB());
            dto.put("totalVotes", totalVotes);
            result.add(dto);
        }

        return ApiResponse.ok(result, "获取成功");
    }

    @PostMapping("/vote/{battleId}/{side}")
    public ApiResponse<Map<String, Object>> vote(@PathVariable Long battleId,
                                                  @PathVariable String side,
                                                  HttpServletRequest request) {
        Long userId = getAuthenticatedUserId(request);

        if (!"A".equalsIgnoreCase(side) && !"B".equalsIgnoreCase(side)) {
            return ApiResponse.fail("请选择 A 或 B 进行投票");
        }
        side = side.toUpperCase();

        var battleOpt = battleRepository.findById(battleId);
        if (battleOpt.isEmpty() || !battleOpt.get().isActive()) {
            return ApiResponse.fail("该对决已结束或不存在");
        }

        var existingVote = voteRepository.findByBattleIdAndUserId(battleId, userId);
        if (existingVote.isPresent()) {
            return ApiResponse.fail("你已经投过票了");
        }

        BookBattleEntity battle = battleOpt.get();
        BookBattleVoteEntity vote = new BookBattleVoteEntity(battleId, userId, side);
        voteRepository.save(vote);

        if ("A".equals(side)) {
            battle.setVotesA(battle.getVotesA() + 1);
        } else {
            battle.setVotesB(battle.getVotesB() + 1);
        }
        battleRepository.save(battle);

        return ApiResponse.ok(buildBattleDto(battle, userId), "投票成功");
    }

    @GetMapping("/my-vote/{battleId}")
    public ApiResponse<Map<String, String>> getMyVote(@PathVariable Long battleId,
                                                       HttpServletRequest request) {
        Long userId;
        try { userId = getAuthenticatedUserId(request); } catch (Exception e) {
            return ApiResponse.ok(Map.of("voted", "false"), "未登录");
        }

        var vote = voteRepository.findByBattleIdAndUserId(battleId, userId);
        return vote.map(v -> ApiResponse.ok(Map.of("voted", "true", "side", v.getSide()), "已投票"))
            .orElseGet(() -> ApiResponse.ok(Map.of("voted", "false"), "未投票"));
    }

    private Map<String, Object> buildBattleDto(BookBattleEntity battle, Long userId) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", battle.getId());
        dto.put("title", battle.getTitle());
        dto.put("votesA", battle.getVotesA());
        dto.put("votesB", battle.getVotesB());
        dto.put("startTime", battle.getStartTime().toString());
        dto.put("endTime", battle.getEndTime().toString());
        dto.put("active", battle.isActive());

        int totalVotes = battle.getVotesA() + battle.getVotesB();
        dto.put("totalVotes", totalVotes);
        dto.put("percentA", totalVotes > 0 ? (int)((battle.getVotesA() * 100.0) / totalVotes) : 50);
        dto.put("percentB", totalVotes > 0 ? (int)((battle.getVotesB() * 100.0) / totalVotes) : 50);

        var bookA = bookRepository.findById(battle.getBookAId());
        var bookB = bookRepository.findById(battle.getBookBId());

        bookA.ifPresent(b -> {
            dto.put("bookATitle", b.getTitle());
            dto.put("bookAAuthor", b.getAuthor());
            dto.put("bookACoverUrl", b.getCoverUrl());
        });
        bookB.ifPresent(b -> {
            dto.put("bookBTitle", b.getTitle());
            dto.put("bookBAuthor", b.getAuthor());
            dto.put("bookBCoverUrl", b.getCoverUrl());
        });

        if (userId != null) {
            var myVote = voteRepository.findByBattleIdAndUserId(battle.getId(), userId);
            dto.put("myVote", myVote.map(BookBattleVoteEntity::getSide).orElse(null));
        }

        return dto;
    }
}
