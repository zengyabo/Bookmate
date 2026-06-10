package com.bookmate.backend.service;

/**
 * SensitiveWordFilter - 系统配置/组件类
 * Spring 配置、过滤器、WebSocket 处理器或应用入口
 */

import com.bookmate.backend.entity.ContentAuditLogEntity;
import com.bookmate.backend.repository.ContentAuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.regex.Pattern;

@Component
public class SensitiveWordFilter {

    private static final Logger log = LoggerFactory.getLogger(SensitiveWordFilter.class);
    private final ContentAuditLogRepository auditLogRepo;

    @Value("${sensitive-word.block-mode:false}")
    private boolean blockMode;

    public SensitiveWordFilter(ContentAuditLogRepository auditLogRepo) {
        this.auditLogRepo = auditLogRepo;
    }

    private static final Set<String> SENSITIVE_WORDS = Set.of(
        "fuck", "shit", "damn", "asshole", "bastard", "bitch",
        "傻逼", "操你", "sb", "cnm", "nmsl", "草泥马", "他妈",
        "妈的", "滚蛋", "去死", "废物", "垃圾人", "脑残", "弱智",
        "二维码", "加微信", "加v信", "加我微信", "扫码加",
        "日赚", "兼职赚钱", "刷单", "信誉平台", "彩票",
        "赌博", "赌场", "博彩", "六合彩"
    );

    private static final Pattern AD_PATTERN = Pattern.compile(
        "(https?://|www\\.|[a-zA-Z0-9]+\\.(com|cn|net|xyz|top|vip|club|shop))",
        Pattern.CASE_INSENSITIVE);

    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");

    public FilterResult filter(String text) {
        return filterInternal(text);
    }

    /** Filter text and also write audit log if flagged. */
    public FilterResult filterAndAudit(String text, Long userId, String contentType, Long targetId) {
        FilterResult result = filterInternal(text);
        if (result.flagged()) {
            auditLogRepo.save(new ContentAuditLogEntity(
                    userId, contentType, targetId,
                    text, result.filteredText(), result.reason(),
                    blockMode ? "blocked" : "masked"));
            log.warn("Content flagged: userId={}, type={}, reason={}", userId, contentType, result.reason());
        }
        return result;
    }

    private FilterResult filterInternal(String text) {
        if (text == null || text.isBlank()) {
            return new FilterResult(text, false, null);
        }

        String lower = text.toLowerCase();

        for (String word : SENSITIVE_WORDS) {
            if (lower.contains(word.toLowerCase())) {
                String cleaned = text.replaceAll("(?i)" + Pattern.quote(word), "***");
                return new FilterResult(blockMode ? null : cleaned, true, "内容包含不当用语，已自动屏蔽");
            }
        }

        if (AD_PATTERN.matcher(text).find()) {
            return new FilterResult(blockMode ? null : text, true, "内容包含广告链接，已拦截");
        }

        if (PHONE_PATTERN.matcher(text).find()) {
            String cleaned = PHONE_PATTERN.matcher(text).replaceAll("****");
            return new FilterResult(blockMode ? null : cleaned, true, "内容包含手机号，已自动隐藏");
        }

        return new FilterResult(text, false, null);
    }

    public record FilterResult(String filteredText, boolean flagged, String reason) {}
}
