package com.example.booktalk.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentGuardTest {

    private final ContentGuard guard = new ContentGuard("违禁测试词");

    @Test
    void validateHttpUrlAllowsHttpAndHttps() {
        assertThat(guard.validateHttpUrl("  https://book.douban.com/subject/1/ ", "来源链接"))
                .isEqualTo("https://book.douban.com/subject/1/");
        assertThat(guard.validateHttpUrl("http://example.com", "来源链接"))
                .isEqualTo("http://example.com");
        assertThat(guard.validateHttpUrl("   ", "来源链接")).isNull();
    }

    @Test
    void validateHttpUrlRejectsXssSchemes() {
        assertThatThrownBy(() -> guard.validateHttpUrl("javascript:alert(1)", "来源链接"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("http://");
        assertThatThrownBy(() -> guard.validateHttpUrl("data:text/html,<script>alert(1)</script>", "来源链接"))
                .isInstanceOf(BizException.class);
        assertThatThrownBy(() -> guard.validateHttpUrl("ftp://example.com/a", "来源链接"))
                .isInstanceOf(BizException.class);
    }

    @Test
    void validateImageUrlAllowsLocalImagesAndRejectsTraversal() {
        assertThat(guard.validateImageUrl("/images/202611/cover.png", "封面地址"))
                .isEqualTo("/images/202611/cover.png");
        assertThatThrownBy(() -> guard.validateImageUrl("/images/../secret.png", "封面地址"))
                .isInstanceOf(BizException.class);
        assertThatThrownBy(() -> guard.validateImageUrl("javascript:alert(1)", "封面地址"))
                .isInstanceOf(BizException.class);
    }

    @Test
    void checkSensitiveDetectsWordsIgnoringWhitespace() {
        guard.checkSensitive("这是一本非常好看的科幻小说", "三体");
        assertThatThrownBy(() -> guard.checkSensitive("这里面有 违 禁 测 试 词 哦"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("敏感");
    }
}
