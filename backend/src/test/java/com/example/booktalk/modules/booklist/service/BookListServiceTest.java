package com.example.booktalk.modules.booklist.service;

import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.booklist.dto.BookListDTO;
import com.example.booktalk.modules.booklist.dto.BookListItemDTO;
import com.example.booktalk.modules.booklist.entity.BookList;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.booklist.mapper.BookListSubscribeMapper;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookListServiceTest {

    @Mock
    private BookListMapper bookListMapper;
    @Mock
    private BookListItemMapper bookListItemMapper;
    @Mock
    private BookListSubscribeMapper subscribeMapper;
    @Mock
    private BookMapper bookMapper;
    @Mock
    private UserService userService;
    @Mock
    private PointService pointService;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private BookListService bookListService;

    @Test
    void addItemRejectsOffShelfBook() {
        BookList list = new BookList();
        list.setId(1L);
        list.setUserId(2L);
        when(bookListMapper.selectById(1L)).thenReturn(list);

        Book offShelf = new Book();
        offShelf.setId(9L);
        offShelf.setStatus(0);
        when(bookMapper.selectById(9L)).thenReturn(offShelf);

        BookListItemDTO dto = new BookListItemDTO();
        dto.setBookId(9L);

        try (MockedStatic<SecurityUtils> sec = Mockito.mockStatic(SecurityUtils.class)) {
            assertThatThrownBy(() -> bookListService.addItem(1L, dto))
                    .isInstanceOf(BizException.class)
                    .hasMessageContaining("下架");
        }
    }

    @Test
    void createRejectsInvalidVisibility() {
        BookListDTO dto = new BookListDTO();
        dto.setTitle("测试书单");
        dto.setIsPublic(9);

        assertThatThrownBy(() -> bookListService.create(dto))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("可见性");
    }
}
