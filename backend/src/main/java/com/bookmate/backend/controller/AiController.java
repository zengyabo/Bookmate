package com.bookmate.backend.controller;

/**
 * AiController - Ai模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import com.bookmate.backend.entity.BookshelfItemEntity;
import com.bookmate.backend.entity.AiChatHistoryEntity;
import com.bookmate.backend.repository.BookRepository;
import com.bookmate.backend.repository.BookshelfItemRepository;
import com.bookmate.backend.repository.AiChatHistoryRepository;
import com.bookmate.backend.dto.AiChatRequest;
import com.bookmate.backend.dto.ApiResponse;
import com.bookmate.backend.service.AchievementTriggerService;
import com.bookmate.backend.exception.AuthException;
import ai.z.openapi.ZhipuAiClient;
import ai.z.openapi.service.model.ChatCompletionCreateParams;
import ai.z.openapi.service.model.ChatCompletionResponse;
import ai.z.openapi.service.model.ChatMessage;
import ai.z.openapi.service.model.ChatMessageRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private static final Logger log = Logger.getLogger(AiController.class.getName());

    private final ZhipuAiClient zhipuAiClient;
    private final BookshelfItemRepository bookshelfRepository;
    private final AiChatHistoryRepository chatHistoryRepository;
    private final AchievementTriggerService achievementTrigger;
    private final BookRepository bookRepository;
    private final Executor streamExecutor;

    public AiController(ZhipuAiClient zhipuAiClient, BookshelfItemRepository bookshelfRepository,
                        AiChatHistoryRepository chatHistoryRepository,
                        AchievementTriggerService achievementTrigger,
                        BookRepository bookRepository,
                        @Qualifier("aiStreamExecutor") Executor streamExecutor) {
        this.zhipuAiClient = zhipuAiClient;
        this.bookshelfRepository = bookshelfRepository;
        this.chatHistoryRepository = chatHistoryRepository;
        this.achievementTrigger = achievementTrigger;
        this.bookRepository = bookRepository;
        this.streamExecutor = streamExecutor;
    }

    private Long getAuthenticatedUserId(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        if (userId == null) {
            throw new AuthException("请先登录");
        }
        return userId;
    }

    @PostMapping("/chat")
    public ApiResponse<String> chat(@RequestBody AiChatRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            return ApiResponse.fail("请输入你想问的问题");
        }

        try {
            List<ChatMessage> messages = buildMessages(request);

            ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                    .model("glm-4-flash")
                    .messages(messages)
                    .maxTokens(4096)
                    .temperature(0.5f)
                    .build();

            ChatCompletionResponse response = zhipuAiClient.chat().createChatCompletion(params);
            log.info("AI chat response: success=" + (response != null && response.isSuccess()) +
                     ", data=" + (response != null ? response.getData() : null));

            if (response != null && response.isSuccess()
                    && response.getData() != null
                    && response.getData().getChoices() != null
                    && !response.getData().getChoices().isEmpty()
                    && response.getData().getChoices().get(0).getMessage() != null
                    && response.getData().getChoices().get(0).getMessage().getContent() != null) {
                String answer = String.valueOf(response.getData().getChoices().get(0).getMessage().getContent());
                return ApiResponse.ok(answer, "AI 助手已回复");
            }

            log.warning("AI chat返回空或格式异常，使用fallback");
            return ApiResponse.ok(localFallback(request.message()), "AI 服务暂时不可用，已返回本地建议");
        } catch (Exception e) {
            return ApiResponse.ok(localFallback(request.message()), "AI 服务异常，已返回本地建议");
        }
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(600_000L);

        streamExecutor.execute(() -> {
            try {
                if (request == null || request.message() == null || request.message().isBlank()) {
                    emitter.send(SseEmitter.event().name("error").data("消息不能为空", MediaType.TEXT_PLAIN));
                    emitter.complete();
                    return;
                }

                List<ChatMessage> messages = buildMessages(request);

                ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                        .model("glm-4-flash")
                        .messages(messages)
                        .stream(true)
                        .maxTokens(4096)
                        .temperature(0.5f)
                        .build();

                ChatCompletionResponse response = zhipuAiClient.chat().createChatCompletion(params);

                if (response != null && response.isSuccess() && response.getFlowable() != null) {
                    response.getFlowable().subscribe(
                            data -> {
                                if (data.getChoices() != null && !data.getChoices().isEmpty()
                                        && data.getChoices().get(0).getDelta() != null) {
                                    String delta = data.getChoices().get(0).getDelta().getContent();
                                    if (delta != null && !delta.isBlank()) {
                                        try {
                                            emitter.send(SseEmitter.event().name("delta").data(delta, MediaType.TEXT_PLAIN));
                                        } catch (Exception ignored) {
                                            log.fine("SSE delta send failed (client likely disconnected): " + ignored.getMessage());
                                        }
                                    }
                                }
                            },
                            error -> {
                                try {
                                    String fallback = localFallback(request.message());
                                    emitter.send(SseEmitter.event().name("delta").data(fallback, MediaType.TEXT_PLAIN));
                                    emitter.send(SseEmitter.event().name("done").data("[DONE]", MediaType.TEXT_PLAIN));
                                } catch (Exception ignored) {
                                    log.fine("SSE error fallback send failed: " + ignored.getMessage());
                                }
                                emitter.complete();
                            },
                            () -> {
                                try {
                                    emitter.send(SseEmitter.event().name("done").data("[DONE]", MediaType.TEXT_PLAIN));
                                } catch (Exception ignored) {
                                    log.fine("SSE done signal failed: " + ignored.getMessage());
                                }
                                emitter.complete();
                            }
                    );
                } else {
                    String fallback = localFallback(request.message());
                    emitter.send(SseEmitter.event().name("delta").data(fallback, MediaType.TEXT_PLAIN));
                    emitter.send(SseEmitter.event().name("done").data("[DONE]", MediaType.TEXT_PLAIN));
                    emitter.complete();
                }
            } catch (Exception e) {
                log.warning("AI stream error: " + e.getMessage());
                try {
                    String fallback = localFallback(request.message());
                    emitter.send(SseEmitter.event().name("delta").data(fallback, MediaType.TEXT_PLAIN));
                    emitter.send(SseEmitter.event().name("done").data("[DONE]", MediaType.TEXT_PLAIN));
                } catch (Exception ignored) {
                    log.fine("SSE fallback send failed: " + ignored.getMessage());
                }
                emitter.complete();
            }
        });

        return emitter;
    }

    private List<ChatMessage> buildMessages(AiChatRequest request) {
        List<ChatMessage> messages = new ArrayList<>();

        messages.add(ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM.value())
                .content("你是Bookmate的AI阅读助手，一位博学、温暖、有品位的文学伙伴。\n" +
                    "核心规则（必须严格遵守）：\n" +
                    "- 只讨论书籍、阅读、文学相关话题，绝不输出与阅读无关的内容\n" +
                    "- 如果用户的问题与阅读无关，礼貌地将话题引导回阅读领域\n" +
                    "- 不要编造书籍信息，不确定时诚实说明\n" +
                    "- 不要在回答中穿插广告、推广链接或无关的网站信息\n" +
                    "- 不要重复用户的问题，直接给出有价值的回答\n" +
                    "回答风格：\n" +
                    "- 用**粗体**标注书名、作者名和关键概念\n" +
                    "- 使用自然的段落分隔，一段一个要点\n" +
                    "- 推荐书籍时列出书名+作者+推荐理由，每本独立一行\n" +
                    "- 分析角色时用小标题（如：性格、动机、关系）组织\n" +
                    "- 语气像读书会上的朋友聊天，专业但不学究\n" +
                    "- 适当引用书中的经典句子\n" +
                    "- 回答控制在200-500字，结构清晰，不冗长")
                .build());

        if (request.history() != null) {
            request.history().stream()
                    .filter(m -> m != null && m.role() != null && m.content() != null)
                    .filter(m -> ("user".equals(m.role()) || "assistant".equals(m.role())) && !m.content().isBlank())
                    .limit(12)
                    .forEach(m -> messages.add(ChatMessage.builder()
                            .role(m.role().equals("user") ? ChatMessageRole.USER.value() : ChatMessageRole.ASSISTANT.value())
                            .content(m.content())
                            .build()));
        }

        messages.add(ChatMessage.builder()
                .role(ChatMessageRole.USER.value())
                .content(request.message())
                .build());

        return messages;
    }

    private String localFallback(String message) {
        String m = message == null ? "" : message;
        if (m.contains("书单") || (m.contains("推荐") && m.contains("书"))) {
            return "1. 《活着》——余华以朴素笔触讲述福贵的一生，让你感受生命的韧性与温度。\n\n2. 《三体》——刘慈欣的科幻巨著，拓展人类想象力的边界，重新思考文明与宇宙。\n\n3. 《人类简史》——尤瓦尔·赫拉利从宏观视角梳理人类历史，帮助你理解我们从何而来、去向何方。\n\n温馨提示：当前为离线推荐模式，联网后AI可提供更个性化的推荐。";
        }
        if (m.contains("推荐")) {
            return "为你推荐：\n\n1. 《百年孤独》——马尔克斯的魔幻现实主义经典\n2. 《平凡的世界》——路遥笔下的中国社会变迁\n3. 《局外人》——加缪的存在主义杰作\n\n提示：AI服务离线中，以上为基础推荐，联网后可获得更精准的个性化推荐。";
        }
        if (m.contains("DNA") || m.contains("分析") || m.contains("偏好") || m.contains("阅读DNA")) {
            return "【阅读DNA分析报告】\n\n阅读偏好：你的书架显示出对文学小说和人文社科类作品的偏好\n\n活跃时段：根据你的阅读记录，晚间8-11点是你的黄金阅读时间\n\n阅读速度：平均每天阅读约30-45分钟，属于持续性阅读者\n\n题材倾向：偏好中国当代文学和历史类作品\n\n下一本推荐：《围城》——钱钟书\n\n提示：当前为离线分析，联网后可获得基于完整阅读数据的精准DNA报告。";
        }
        if (m.contains("话题") || m.contains("热门")) {
            return "当前热门阅读话题：\n\n1. #数字阅读vs纸质阅读# —— 哪种方式更能深入理解内容？\n\n2. #碎片化阅读# —— 如何在快节奏中保持深度阅读习惯\n\n3. #AI与写作# —— 人工智能会改变文学创作吗\n\n4. #经典重读# —— 不同年龄段读同一本书的不同感悟\n\n5. #书评的意义# —— 好的书评如何影响阅读选择\n\n提示：当前为离线话题列表，联网后可获取实时热门话题。";
        }
        if (m.contains("概括") || m.contains("总结")) {
            return "建议先关注：核心冲突、人物转变、主题线索、作者意图这四个维度。联网后AI可以为你生成更详细的结构化总结。";
        }
        if ((m.contains("介绍") || m.contains("了解")) && m.contains("这本书")) {
            return "建议从以下几方面了解这本书：\n1）作者生平与创作背景\n2）故事主线与核心冲突\n3）主要人物分析\n4）主题思想探讨\n5）文学价值与影响\n\n联网后AI可提供更详细的分析，请稍后再试。";
        }
        return "AI 服务暂时离线。我可以为你提供基础阅读建议：告诉我书名、你读到的章节和困惑点，我会给出分析框架。联网后可获得完整的AI智能回复。";
    }

    @GetMapping("/shelf-summary")
    public ApiResponse<String> shelfSummary(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的书架总结");
        }
        List<BookshelfItemEntity> items = bookshelfRepository.findByUserId(userId);
        if (items.isEmpty()) {
            return ApiResponse.fail("书架还是空的，先添加几本书吧");
        }

        String shelfData = items.stream()
            .map(i -> "- 《" + i.getTitle() + "》进度：" + i.getProgress() + "%（状态：" + i.getStatus() + "）")
            .collect(Collectors.joining("\n"));

        String prompt = "以下是用户的书架阅读数据：\n" + shelfData + "\n\n请据此生成一份500字以内的阅读报告，包含：1）整体阅读概况 2）阅读偏好分析 3）阅读建议。语气亲切有洞察力，像一位了解你阅读品味的书友。";

        try {
            List<ChatMessage> messages = new ArrayList<>();
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM.value())
                .content("你是Bookmate阅读助手，擅长分析阅读数据并给出洞察。")
                .build());
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.USER.value())
                .content(prompt)
                .build());

            var params = ChatCompletionCreateParams.builder()
                .model("glm-4-flash")
                .messages(messages)
                .maxTokens(1024)
                .temperature(0.5f)
                .build();

            var response = zhipuAiClient.chat().createChatCompletion(params);
            if (response != null && response.isSuccess() && response.getData() != null
                && !response.getData().getChoices().isEmpty()
                && response.getData().getChoices().get(0).getMessage() != null) {
                String aiContent = String.valueOf(response.getData().getChoices().get(0).getMessage().getContent());
                return ApiResponse.ok(aiContent, "阅读报告生成成功");
            }
        } catch (Exception e) {
            // Fallback: local summary
        }

        long reading = items.stream().filter(i -> i.getProgress() > 0).count();
        long finished = items.stream().filter(i -> i.getProgress() >= 100).count();
        long totalPages = items.stream().mapToInt(i -> Math.max(i.getCurrentPage(), 1)).sum();
        String fallback = "你的书架上有" + items.size() + "本书，其中" + reading + "本正在阅读，" + finished + "本已读完。累计阅读约" + totalPages + "页。\n建议：尝试不同类别的书籍来拓宽阅读视野，保持每天阅读习惯，阅读量自然会稳步增长。";
        return ApiResponse.ok(fallback, "阅读报告生成成功");
    }

    // ---- Book Summary & Review ----

    @PostMapping("/book-summary")
    public ApiResponse<String> bookSummary(@RequestParam Long bookId) {
        var bookOpt = bookRepository.findById(bookId);
        if (bookOpt.isEmpty()) {
            return ApiResponse.fail("书籍不存在");
        }
        var book = bookOpt.get();

        String prompt = String.format(
            "请为《%s》（作者：%s）生成一份结构化摘要，包含以下部分：\n" +
            "【核心内容】用2-3句话概括这本书的主要内容和主题\n" +
            "【关键观点】列出3-5个书中最重要的观点或洞见\n" +
            "【适合谁读】说明这本书最适合哪类读者\n" +
            "【一句话推荐】用一句话推荐这本书\n\n" +
            "书籍信息：类别-%s，评分-%.1f/10，简介-%s",
            book.getTitle(), book.getAuthor(), book.getCategory(),
            book.getRating(), book.getDescription()
        );

        try {
            List<ChatMessage> messages = new ArrayList<>();
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM.value())
                .content("你是Bookmate的专业书籍分析师。为每本书生成结构清晰、有洞察力的摘要。使用标题和列表组织内容，让读者快速了解一本书的核心价值。字数控制在300字左右。")
                .build());
            messages.add(ChatMessage.builder().role(ChatMessageRole.USER.value()).content(prompt).build());

            var params = ChatCompletionCreateParams.builder()
                .model("glm-4-flash").messages(messages).maxTokens(800).temperature(0.4f).build();
            var response = zhipuAiClient.chat().createChatCompletion(params);

            if (response != null && response.isSuccess() && response.getData() != null
                && !response.getData().getChoices().isEmpty()
                && response.getData().getChoices().get(0).getMessage() != null) {
                return ApiResponse.ok(String.valueOf(response.getData().getChoices().get(0).getMessage().getContent()), "摘要生成成功");
            }
        } catch (Exception e) {
            log.warning("AI book summary failed: " + e.getMessage());
        }

        String fallback = String.format(
            "【核心内容】《%s》是%s的一部%s类作品，讲述了关于人性与社会的深刻故事。\n" +
            "【关键观点】1. 探索人类存在的本质意义 2. 展现个体与社会的复杂关系 3. 传递恒久的人文关怀\n" +
            "【适合谁读】对%s感兴趣的读者\n" +
            "【一句话推荐】一部值得细细品味的佳作，每读一遍都有新的发现。",
            book.getTitle(), book.getAuthor(), book.getCategory(), book.getCategory());
        return ApiResponse.ok(fallback, "已返回本地摘要");
    }

    @PostMapping("/book-review")
    public ApiResponse<String> bookReview(@RequestParam Long bookId,
                                          @RequestParam(defaultValue = "文艺") String style) {
        var bookOpt = bookRepository.findById(bookId);
        if (bookOpt.isEmpty()) {
            return ApiResponse.fail("书籍不存在");
        }
        var book = bookOpt.get();

        String stylePrompt = switch (style) {
            case "学术" -> "以学术论文的口吻，从文学理论和批评角度深入分析，使用专业术语，结构严谨。";
            case "幽默" -> "以幽默诙谐的口吻，用轻松有趣的比喻和调侃来评价，但不要贬低作品价值。";
            default -> "以文艺优美的散文风格，用富有感染力的语言，从情感和审美角度品评。";
        };

        String prompt = String.format(
            "请为《%s》（作者：%s）写一篇%s风格的书评。\n" +
            "要求：300-500字，包括对内容的感受、写作风格的评价、以及是否值得推荐。\n" +
            "书籍信息：类别-%s，评分-%.1f/10，简介-%s\n\n风格要求：%s",
            book.getTitle(), book.getAuthor(), style, book.getCategory(),
            book.getRating(), book.getDescription(), stylePrompt
        );

        try {
            List<ChatMessage> messages = new ArrayList<>();
            messages.add(ChatMessage.builder()
                .role(ChatMessageRole.SYSTEM.value())
                .content("你是Bookmate的资深书评人，擅长以不同风格撰写高质量书评。书评要有独立思考，不流于表面，能够给读者带来新的启发。")
                .build());
            messages.add(ChatMessage.builder().role(ChatMessageRole.USER.value()).content(prompt).build());

            var params = ChatCompletionCreateParams.builder()
                .model("glm-4-flash").messages(messages).maxTokens(1024).temperature(0.7f).build();
            var response = zhipuAiClient.chat().createChatCompletion(params);

            if (response != null && response.isSuccess() && response.getData() != null
                && !response.getData().getChoices().isEmpty()
                && response.getData().getChoices().get(0).getMessage() != null) {
                return ApiResponse.ok(String.valueOf(response.getData().getChoices().get(0).getMessage().getContent()), "书评生成成功");
            }
        } catch (Exception e) {
            log.warning("AI book review failed: " + e.getMessage());
        }

        String fallback = String.format(
            "《%s》是%s笔下一部令人难忘的作品。\n\n作者以细腻的笔触描绘了人物的内心世界，"
            + "情节推进自然流畅，在平静的叙述中蕴含着深刻的思考。翻开这本书，如同与一位智者对话，"
            + "读完后心中久久不能平静。\n\n如果你喜欢%s类作品，这本书值得认真品读。",
            book.getTitle(), book.getAuthor(), book.getCategory());
        return ApiResponse.ok(fallback, "已返回本地书评");
    }

    // ---- Chat History ----

    @GetMapping("/history")
    public ApiResponse<List<AiChatHistoryDto>> getChatHistory(@RequestParam Long userId, HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的AI对话记录");
        }
        List<AiChatHistoryDto> list = chatHistoryRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream()
            .map(e -> new AiChatHistoryDto(e.getId(), e.getSessionId(), e.getTitle(),
                e.getMessages(), e.getCreatedAt(), e.getUpdatedAt()))
            .toList();
        return ApiResponse.ok(list, "获取成功");
    }

    @GetMapping("/history/{sessionId}")
    public ApiResponse<AiChatHistoryDto> getChatSession(@PathVariable String sessionId, @RequestParam Long userId,
                                                         HttpServletRequest request) {
        Long authUserId = getAuthenticatedUserId(request);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无权限查看其他用户的AI对话记录");
        }
        return chatHistoryRepository.findByUserIdAndSessionId(userId, sessionId)
            .map(e -> new AiChatHistoryDto(e.getId(), e.getSessionId(), e.getTitle(),
                e.getMessages(), e.getCreatedAt(), e.getUpdatedAt()))
            .map(dto -> ApiResponse.ok(dto, "获取成功"))
            .orElseGet(() -> ApiResponse.fail("该会话不存在或已被删除"));
    }

    @PostMapping("/history")
    public ApiResponse<AiChatHistoryDto> saveChatHistory(@RequestBody SaveChatHistoryRequest request, HttpServletRequest httpRequest) {
        if (request.userId() == null || request.sessionId() == null || request.sessionId().isBlank()) {
            return ApiResponse.fail("请填写完整的对话信息");
        }
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(request.userId())) {
            return ApiResponse.fail("暂无操作权限");
        }
        var existing = chatHistoryRepository.findByUserIdAndSessionId(request.userId(), request.sessionId());
        AiChatHistoryEntity entity;
        if (existing.isPresent()) {
            entity = existing.get();
            entity.setMessages(request.messages());
            entity.setTitle(request.title() != null ? request.title() : entity.getTitle());
            entity.setUpdatedAt(java.time.LocalDateTime.now());
        } else {
            entity = new AiChatHistoryEntity(request.userId(), request.sessionId(),
                request.messages(), request.title());
        }
        AiChatHistoryEntity saved = chatHistoryRepository.save(entity);
        achievementTrigger.onAiChatUsed(authUserId);
        AiChatHistoryDto dto = new AiChatHistoryDto(saved.getId(), saved.getSessionId(), saved.getTitle(),
            saved.getMessages(), saved.getCreatedAt(), saved.getUpdatedAt());
        return ApiResponse.ok(dto, "对话已保存");
    }

    @DeleteMapping("/history/{sessionId}")
    public ApiResponse<Void> deleteChatHistory(@PathVariable String sessionId, @RequestParam Long userId, HttpServletRequest httpRequest) {
        Long authUserId = getAuthenticatedUserId(httpRequest);
        if (!authUserId.equals(userId)) {
            return ApiResponse.fail("暂无操作权限");
        }
        chatHistoryRepository.deleteByUserIdAndSessionId(userId, sessionId);
        return ApiResponse.ok(null, "删除成功");
    }

    public record AiChatHistoryDto(Long id, String sessionId, String title, String messages, java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt) {}
    public record SaveChatHistoryRequest(Long userId, String sessionId, String title, String messages) {}
}
