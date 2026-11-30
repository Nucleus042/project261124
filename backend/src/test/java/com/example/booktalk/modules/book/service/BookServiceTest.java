package com.example.booktalk.modules.book.service;

import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.mark.mapper.BookMarkMapper;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookMapper bookMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private BookMarkMapper bookMarkMapper;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private BookListItemMapper bookListItemMapper;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private BookService bookService;

    @Test
    void setStatusRejectsInvalidValues() {
        assertThatThrownBy(() -> bookService.setStatus(1L, 2))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不合法");
    }

    @Test
    void hotCachesQueryWithinTtlAndEvictsOnUpdate() {
        Book book = new Book();
        book.setId(1L);
        book.setTitle("三体");
        book.setAuthor("刘慈欣");
        book.setAvgScore(BigDecimal.valueOf(4.9));
        book.setStatus(1);
        when(bookMapper.selectList(any())).thenReturn(List.of(book));

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            sec.when(SecurityUtils::userIdOrNull).thenReturn(null);
            assertThat(bookService.hot(5)).hasSize(1);
            assertThat(bookService.hot(5)).hasSize(1);
            verify(bookMapper, times(1)).selectList(any());

            bookService.evictHotCache();
            assertThat(bookService.hot(5)).hasSize(1);
            verify(bookMapper, times(2)).selectList(any());
        }
    }
}
