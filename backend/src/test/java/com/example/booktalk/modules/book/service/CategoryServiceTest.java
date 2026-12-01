package com.example.booktalk.modules.book.service;

import com.example.booktalk.MybatisTestSupport;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.book.entity.Category;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import com.example.booktalk.modules.book.vo.CategoryTreeVO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private BookMapper bookMapper;
    @Spy
    private ContentGuard contentGuard = new ContentGuard("");

    @InjectMocks
    private CategoryService categoryService;

    @BeforeAll
    static void initTableInfo() {
        MybatisTestSupport.init(Category.class);
    }

    @Test
    void treeAggregatesChildBookCounts() {
        Category parent = new Category();
        parent.setId(1L);
        parent.setName("科幻");
        parent.setParentId(0L);
        parent.setSort(1);

        Category child = new Category();
        child.setId(9L);
        child.setName("硬科幻");
        child.setParentId(1L);
        child.setSort(1);

        when(categoryMapper.selectList(any())).thenReturn(List.of(parent, child));
        when(bookMapper.selectMaps(any())).thenReturn(List.of(
                Map.of("cid", 1L, "cnt", 1L),
                Map.of("cid", 9L, "cnt", 3L)
        ));

        List<CategoryTreeVO> tree = categoryService.tree();
        assertThat(tree).hasSize(1);
        assertThat(tree.get(0).getBookCount()).isEqualTo(4L);
        assertThat(tree.get(0).getChildren()).hasSize(1);
        assertThat(tree.get(0).getChildren().get(0).getBookCount()).isEqualTo(3L);
    }

    @Test
    void updateRejectsParentCycle() {
        Category root = new Category();
        root.setId(1L);
        root.setName("科幻");
        root.setParentId(0L);

        Category child = new Category();
        child.setId(9L);
        child.setName("硬科幻");
        child.setParentId(1L);

        when(categoryMapper.selectById(1L)).thenReturn(root);
        when(categoryMapper.selectById(9L)).thenReturn(child);

        Category req = new Category();
        req.setName("科幻");
        req.setParentId(9L);

        assertThatThrownBy(() -> categoryService.update(1L, req))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("子孙分类");
    }

    @Test
    void deleteRejectsWhenChildrenExist() {
        Category root = new Category();
        root.setId(1L);
        root.setName("科幻");
        when(categoryMapper.selectById(1L)).thenReturn(root);
        when(categoryMapper.selectCount(any())).thenReturn(2L);

        assertThatThrownBy(() -> categoryService.delete(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("子分类");
    }
}
