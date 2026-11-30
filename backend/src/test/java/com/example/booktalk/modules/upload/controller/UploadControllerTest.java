package com.example.booktalk.modules.upload.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.RateLimiter;
import com.example.booktalk.common.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UploadControllerTest {

    @TempDir
    Path tempDir;

    private UploadController createController() {
        RateLimiter limiter = new RateLimiter();
        ReflectionTestUtils.setField(limiter, "enabled", false);
        UploadController controller = new UploadController(limiter);
        ReflectionTestUtils.setField(controller, "uploadDir", tempDir.toString());
        return controller;
    }

    @Test
    void uploadImageRejectsSpoofedExtension() {
        UploadController controller = createController();
        MockMultipartFile fakeJpg = new MockMultipartFile(
                "file", "evil.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(1L);
            assertThatThrownBy(() -> controller.uploadImage(fakeJpg))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("真实图片");
        }
    }

    @Test
    void uploadImageRejectsUnsupportedExtension() {
        UploadController controller = createController();
        MockMultipartFile svg = new MockMultipartFile(
                "file", "x.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8));

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(1L);
            assertThatThrownBy(() -> controller.uploadImage(svg))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("仅支持");
        }
    }

    @Test
    void uploadImageAcceptsValidPngMagicAndSavesFile() {
        UploadController controller = createController();
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};
        MockMultipartFile png = new MockMultipartFile("file", "cover.png", "image/png", pngBytes);

        try (MockedStatic<StpUtil> stp = Mockito.mockStatic(StpUtil.class)) {
            stp.when(StpUtil::getLoginIdAsLong).thenReturn(1L);
            Result<String> result = controller.uploadImage(png);
            assertThat(result.getCode()).isEqualTo(200);
            assertThat(result.getData()).startsWith("/images/").endsWith(".png");
            String relative = result.getData().replaceFirst("^/images/", "");
            assertThat(Files.exists(tempDir.resolve(relative))).isTrue();
        }
    }
}
