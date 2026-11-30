package com.example.booktalk.modules.book.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.example.booktalk.common.BizException;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.entity.Category;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final BookMapper bookMapper;

    public CategoryService(CategoryMapper categoryMapper, BookMapper bookMapper) {
        this.categoryMapper = categoryMapper;
        this.bookMapper = bookMapper;
    }

    public List<Category> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    @Transactional
    public Long create(Category category) {
        validate(category, null);
        category.setId(null);
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        if (category.getSort() == null) {
            category.setSort(0);
        }
        categoryMapper.insert(category);
        return category.getId();
    }

    @Transactional
    public void update(Long id, Category category) {
        Category exists = categoryMapper.selectById(id);
        if (exists == null) {
            throw new BizException(404, "分类不存在");
        }
        validate(category, id);
        Category update = new Category();
        update.setId(id);
        update.setName(category.getName());
        update.setParentId(category.getParentId() == null ? exists.getParentId() : category.getParentId());
        update.setSort(category.getSort() == null ? exists.getSort() : category.getSort());
        categoryMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        Long bookCount = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                .eq(Book::getCategoryId, id));
        if (bookCount != null && bookCount > 0) {
            throw new BizException("该分类下仍有书籍，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    private void validate(Category category, Long excludeId) {
        if (StringUtils.isBlank(category.getName())) {
            throw new BizException("分类名称不能为空");
        }
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .eq(Category::getName, category.getName().trim());
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException("分类名称已存在");
        }
        category.setName(category.getName().trim());
    }
}
