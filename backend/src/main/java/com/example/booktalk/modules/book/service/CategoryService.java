package com.example.booktalk.modules.book.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.entity.Category;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.book.mapper.CategoryMapper;
import com.example.booktalk.modules.book.vo.CategoryTreeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final BookMapper bookMapper;
    private final ContentGuard contentGuard;

    public CategoryService(CategoryMapper categoryMapper, BookMapper bookMapper, ContentGuard contentGuard) {
        this.categoryMapper = categoryMapper;
        this.bookMapper = bookMapper;
        this.contentGuard = contentGuard;
    }

    public List<Category> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    public List<CategoryTreeVO> tree() {
        List<Category> categories = list();
        Map<Long, Long> directCounts = new HashMap<>();
        List<Map<String, Object>> rows = bookMapper.selectMaps(new QueryWrapper<Book>()
                .select("category_id AS cid", "COUNT(*) AS cnt")
                .eq("status", 1)
                .eq("deleted", 0)
                .isNotNull("category_id")
                .groupBy("category_id"));
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Object cid = row.get("cid");
                Object cnt = row.get("cnt");
                if (cid != null && cnt != null) {
                    directCounts.put(Long.parseLong(cid.toString()), Long.parseLong(cnt.toString()));
                }
            }
        }

        Map<Long, CategoryTreeVO> nodeMap = new HashMap<>();
        for (Category c : categories) {
            CategoryTreeVO node = new CategoryTreeVO();
            node.setId(c.getId());
            node.setName(c.getName());
            node.setParentId(c.getParentId() == null ? 0L : c.getParentId());
            node.setSort(c.getSort());
            node.setBookCount(directCounts.getOrDefault(c.getId(), 0L));
            nodeMap.put(c.getId(), node);
        }

        List<CategoryTreeVO> roots = new ArrayList<>();
        for (Category c : categories) {
            CategoryTreeVO node = nodeMap.get(c.getId());
            long pid = node.getParentId() == null ? 0L : node.getParentId();
            if (pid > 0 && nodeMap.containsKey(pid)) {
                nodeMap.get(pid).getChildren().add(node);
            } else {
                roots.add(node);
            }
        }
        for (CategoryTreeVO root : roots) {
            accumulateCount(root);
        }
        return roots;
    }

    private long accumulateCount(CategoryTreeVO node) {
        long sum = node.getBookCount();
        for (CategoryTreeVO child : node.getChildren()) {
            sum += accumulateCount(child);
        }
        node.setBookCount(sum);
        return sum;
    }

    @Transactional
    public Long create(Category category) {
        long parentId = category.getParentId() == null ? 0L : category.getParentId();
        validate(category, null, parentId);
        category.setId(null);
        category.setParentId(parentId);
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
        long parentId = category.getParentId() == null
                ? (exists.getParentId() == null ? 0L : exists.getParentId())
                : category.getParentId();
        validate(category, id, parentId);
        Category update = new Category();
        update.setId(id);
        update.setName(category.getName());
        update.setParentId(parentId);
        update.setSort(category.getSort() == null ? exists.getSort() : category.getSort());
        categoryMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        Category exists = categoryMapper.selectById(id);
        if (exists == null) {
            throw new BizException(404, "分类不存在");
        }
        Long childCount = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BizException("该分类下仍有子分类，请先移除子分类");
        }
        Long bookCount = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                .eq(Book::getCategoryId, id));
        if (bookCount != null && bookCount > 0) {
            throw new BizException("该分类下仍有书籍，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    private void validate(Category category, Long excludeId, long parentId) {
        if (StringUtils.isBlank(category.getName())) {
            throw new BizException("分类名称不能为空");
        }
        String trimmed = category.getName().trim();
        if (trimmed.length() > 50) {
            throw new BizException("分类名称不能超过 50 个字符");
        }
        contentGuard.checkSensitive(trimmed);
        if (parentId < 0) {
            throw new BizException("父级分类不合法");
        }
        if (parentId > 0) {
            if (excludeId != null && Objects.equals(excludeId, parentId)) {
                throw new BizException("不能将分类自身设为父级分类");
            }
            Category parent = categoryMapper.selectById(parentId);
            if (parent == null) {
                throw new BizException("父级分类不存在");
            }
            if (excludeId != null && createsCycle(excludeId, parentId)) {
                throw new BizException("不能将子孙分类设为父级分类");
            }
        }
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .eq(Category::getName, trimmed);
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException("分类名称已存在");
        }
        category.setName(trimmed);
    }

    private boolean createsCycle(Long targetId, long newParentId) {
        Set<Long> visited = new HashSet<>();
        long curr = newParentId;
        while (curr > 0) {
            if (Objects.equals(curr, targetId)) {
                return true;
            }
            if (!visited.add(curr)) {
                break;
            }
            Category p = categoryMapper.selectById(curr);
            if (p == null || p.getParentId() == null) {
                break;
            }
            curr = p.getParentId();
        }
        return false;
    }
}
