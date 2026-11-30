package com.example.booktalk.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 内容合规与链接安全校验（外链协议校验防 XSS + 基础敏感词过滤）
 */
@Component
public class ContentGuard {

    private static final Set<String> DEFAULT_WORDS = Set.of(
            "傻逼", "草泥马", "操你妈", "去死吧", "nmsl",
            "法轮功", "办假证", "代开发票", "赌博平台", "色情网站"
    );

    private final Set<String> sensitiveWords = new LinkedHashSet<>(DEFAULT_WORDS);

    public ContentGuard(@Value("${app.sensitive-words:}") String extraWords) {
        if (StringUtils.hasText(extraWords)) {
            Arrays.stream(extraWords.split(","))
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .map(w -> w.toLowerCase(Locale.ROOT))
                    .forEach(sensitiveWords::add);
        }
    }

    /**
     * 校验外部跳转链接必须为 http:// 或 https://，防止 javascript: 等 XSS 载荷
     */
    public String validateHttpUrl(String url, String fieldName) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException e) {
            throw new BizException(fieldName + "格式不正确");
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if ((!"http".equals(scheme) && !"https".equals(scheme)) || !StringUtils.hasText(uri.getHost())) {
            throw new BizException(fieldName + "仅支持 http:// 或 https:// 开头的有效网址");
        }
        return trimmed;
    }

    /**
     * 校验图片地址（允许站内 /images/ 相对路径或 http(s):// 外链）
     */
    public String validateImageUrl(String url, String fieldName) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        if (trimmed.startsWith("/images/")) {
            if (trimmed.contains("..") || trimmed.contains("\\")) {
                throw new BizException(fieldName + "路径不合法");
            }
            return trimmed;
        }
        return validateHttpUrl(trimmed, fieldName);
    }

    /**
     * 敏感词检测（忽略常见分隔空白后匹配）
     */
    public void checkSensitive(String... texts) {
        if (texts == null) {
            return;
        }
        for (String text : texts) {
            if (!StringUtils.hasText(text)) {
                continue;
            }
            String normalized = text.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
            for (String word : sensitiveWords) {
                if (normalized.contains(word)) {
                    throw new BizException("提交内容包含敏感或违规词汇，请修改后重试");
                }
            }
        }
    }
}
