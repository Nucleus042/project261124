package com.example.booktalk.modules.booklist.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.booklist.dto.BookListDTO;
import com.example.booktalk.modules.booklist.dto.BookListItemDTO;
import com.example.booktalk.modules.booklist.entity.BookList;
import com.example.booktalk.modules.booklist.entity.BookListItem;
import com.example.booktalk.modules.booklist.entity.BookListSubscribe;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.booklist.mapper.BookListSubscribeMapper;
import com.example.booktalk.modules.booklist.vo.BookListItemVO;
import com.example.booktalk.modules.booklist.vo.BookListVO;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BookListService {

    private final BookListMapper bookListMapper;
    private final BookListItemMapper bookListItemMapper;
    private final BookListSubscribeMapper subscribeMapper;
    private final BookMapper bookMapper;
    private final UserService userService;
    private final ContentGuard contentGuard;
    private final PointService pointService;

    public BookListService(BookListMapper bookListMapper, BookListItemMapper bookListItemMapper,
                           BookListSubscribeMapper subscribeMapper, BookMapper bookMapper,
                           UserService userService, ContentGuard contentGuard, PointService pointService) {
        this.bookListMapper = bookListMapper;
        this.bookListItemMapper = bookListItemMapper;
        this.subscribeMapper = subscribeMapper;
        this.bookMapper = bookMapper;
        this.userService = userService;
        this.contentGuard = contentGuard;
        this.pointService = pointService;
    }

    // ------------------------------------------------------------------ 查询

    public PageResult<BookListVO> page(PageQuery query, Long userId, Long bookId) {
        LambdaQueryWrapper<BookList> wrapper = new LambdaQueryWrapper<BookList>()
                .eq(BookList::getIsPublic, 1);
        if (bookId != null) {
            wrapper.inSql(BookList::getId,
                    "select list_id from book_list_item where book_id = " + bookId);
        }
        if (userId != null) {
            wrapper.eq(BookList::getUserId, userId);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(BookList::getTitle, kw).or().like(BookList::getDescription, kw));
        }
        if ("hot".equals(query.getSortBy())) {
            wrapper.orderByDesc(BookList::getSubscribeCount).orderByDesc(BookList::getCreateTime);
        } else {
            wrapper.orderByDesc(BookList::getCreateTime);
        }
        Page<BookList> page = bookListMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<BookListVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<BookListVO> myLists(PageQuery query) {
        LambdaQueryWrapper<BookList> wrapper = new LambdaQueryWrapper<BookList>()
                .eq(BookList::getUserId, SecurityUtils.userId())
                .orderByDesc(BookList::getCreateTime);
        Page<BookList> page = bookListMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<BookListVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<BookListVO> subscribedLists(PageQuery query) {
        Long userId = SecurityUtils.userId();
        LambdaQueryWrapper<BookListSubscribe> subWrapper = new LambdaQueryWrapper<BookListSubscribe>()
                .eq(BookListSubscribe::getUserId, userId)
                .inSql(BookListSubscribe::getListId,
                        "select id from book_list where is_public = 1 and deleted = 0")
                .orderByDesc(BookListSubscribe::getCreateTime);
        Page<BookListSubscribe> subPage = subscribeMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()), subWrapper);
        List<Long> listIds = subPage.getRecords().stream()
                .map(BookListSubscribe::getListId)
                .collect(Collectors.toList());
        if (listIds.isEmpty()) {
            return PageResult.of(List.of(), subPage.getTotal(), subPage.getCurrent(), subPage.getSize());
        }
        Map<Long, BookList> listMap = bookListMapper.selectList(new LambdaQueryWrapper<BookList>()
                        .in(BookList::getId, listIds)
                        .eq(BookList::getIsPublic, 1))
                .stream()
                .collect(Collectors.toMap(BookList::getId, l -> l, (a, b) -> a));
        List<BookList> ordered = listIds.stream()
                .map(listMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return PageResult.of(assemble(ordered, false), subPage.getTotal(), subPage.getCurrent(), subPage.getSize());
    }

    public PageResult<BookListVO> adminPage(PageQuery query) {
        LambdaQueryWrapper<BookList> wrapper = new LambdaQueryWrapper<BookList>()
                .orderByDesc(BookList::getCreateTime);
        if (StringUtils.isNotBlank(query.getKeyword())) {
            wrapper.like(BookList::getTitle, query.getKeyword().trim());
        }
        Page<BookList> page = bookListMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<BookListVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public BookListVO detail(Long id) {
        BookList list = require(id);
        Long currentUser = SecurityUtils.userIdOrNull();
        boolean owner = Objects.equals(list.getUserId(), currentUser);
        if ((list.getIsPublic() == null || list.getIsPublic() == 0) && !owner && !SecurityUtils.isAdmin()) {
            throw new BizException(403, "该私密书单仅创建者可见");
        }
        return assemble(List.of(list), true).get(0);
    }

    public BookList require(Long id) {
        BookList list = bookListMapper.selectById(id);
        if (list == null) {
            throw new BizException(404, "书单不存在");
        }
        return list;
    }

    private BookList requireOwned(Long id) {
        BookList list = require(id);
        SecurityUtils.checkOwnerOrAdmin(list.getUserId());
        return list;
    }

    // ------------------------------------------------------------------ 写操作

    @Transactional
    public Long create(BookListDTO dto) {
        contentGuard.checkSensitive(dto.getTitle(), dto.getDescription());
        int isPublic = dto.getIsPublic() == null ? 1 : dto.getIsPublic();
        if (isPublic != 0 && isPublic != 1) {
            throw new BizException("书单可见性参数不合法");
        }
        BookList list = new BookList();
        list.setUserId(SecurityUtils.userId());
        list.setTitle(dto.getTitle().trim());
        list.setDescription(dto.getDescription());
        list.setIsPublic(isPublic);
        list.setSubscribeCount(0);
        bookListMapper.insert(list);
        pointService.award(list.getUserId(), "booklist", 15, "book_list", list.getId(),
                "创建书单《" + list.getTitle() + "》", true, 3);
        return list.getId();
    }

    @Transactional
    public void update(Long id, BookListDTO dto) {
        BookList existing = requireOwned(id);
        contentGuard.checkSensitive(dto.getTitle(), dto.getDescription());
        if (dto.getIsPublic() != null && dto.getIsPublic() != 0 && dto.getIsPublic() != 1) {
            throw new BizException("书单可见性参数不合法");
        }
        Integer nextPublic = dto.getIsPublic() == null ? existing.getIsPublic() : dto.getIsPublic();
        String desc = StringUtils.isBlank(dto.getDescription()) ? null : dto.getDescription().trim();
        bookListMapper.update(null, new LambdaUpdateWrapper<BookList>()
                .eq(BookList::getId, id)
                .set(BookList::getTitle, dto.getTitle().trim())
                .set(BookList::getDescription, desc)
                .set(BookList::getIsPublic, nextPublic));
    }

    @Transactional
    public void delete(Long id) {
        requireOwned(id);
        bookListItemMapper.delete(new LambdaQueryWrapper<BookListItem>().eq(BookListItem::getListId, id));
        subscribeMapper.delete(new LambdaQueryWrapper<BookListSubscribe>().eq(BookListSubscribe::getListId, id));
        bookListMapper.deleteById(id);
    }

    @Transactional
    public void addItem(Long listId, BookListItemDTO dto) {
        requireOwned(listId);
        contentGuard.checkSensitive(dto.getNote());
        Book book = bookMapper.selectById(dto.getBookId());
        if (book == null) {
            throw new BizException(404, "书籍不存在");
        }
        if (book.getStatus() != null && book.getStatus() == 0) {
            throw new BizException("书籍已下架，暂不可加入书单");
        }
        BookListItem exists = bookListItemMapper.selectOne(new LambdaQueryWrapper<BookListItem>()
                .eq(BookListItem::getListId, listId).eq(BookListItem::getBookId, dto.getBookId()).last("limit 1"));
        if (exists != null) {
            throw new BizException("该书已在书单中");
        }
        List<BookListItem> items = bookListItemMapper.selectList(new LambdaQueryWrapper<BookListItem>()
                .eq(BookListItem::getListId, listId).orderByDesc(BookListItem::getSort));
        int sort = items.isEmpty() || items.get(0).getSort() == null ? 1 : items.get(0).getSort() + 1;
        BookListItem item = new BookListItem();
        item.setListId(listId);
        item.setBookId(dto.getBookId());
        item.setNote(dto.getNote());
        item.setSort(sort);
        bookListItemMapper.insert(item);
    }

    @Transactional
    public void removeItem(Long listId, Long bookId) {
        requireOwned(listId);
        bookListItemMapper.delete(new LambdaQueryWrapper<BookListItem>()
                .eq(BookListItem::getListId, listId).eq(BookListItem::getBookId, bookId));
    }

    @Transactional
    public Map<String, Object> toggleSubscribe(Long listId) {
        BookList list = require(listId);
        if (list.getIsPublic() == null || list.getIsPublic() == 0) {
            throw new BizException("该私密书单不可订阅");
        }
        Long userId = SecurityUtils.userId();
        BookListSubscribe exists = subscribeMapper.selectOne(new LambdaQueryWrapper<BookListSubscribe>()
                .eq(BookListSubscribe::getListId, listId).eq(BookListSubscribe::getUserId, userId).last("limit 1"));
        boolean subscribed;
        if (exists == null) {
            BookListSubscribe subscribe = new BookListSubscribe();
            subscribe.setListId(listId);
            subscribe.setUserId(userId);
            subscribeMapper.insert(subscribe);
            subscribed = true;
        } else {
            subscribeMapper.deleteById(exists.getId());
            subscribed = false;
        }
        Long count = subscribeMapper.selectCount(new LambdaQueryWrapper<BookListSubscribe>()
                .eq(BookListSubscribe::getListId, listId));
        bookListMapper.update(null, new LambdaUpdateWrapper<BookList>()
                .eq(BookList::getId, listId).set(BookList::getSubscribeCount, count == null ? 0 : count));
        Map<String, Object> result = new HashMap<>();
        result.put("subscribed", subscribed);
        result.put("subscribeCount", count == null ? 0 : count);
        return result;
    }

    public long countAll() {
        return bookListMapper.selectCount(new LambdaQueryWrapper<BookList>().eq(BookList::getIsPublic, 1));
    }

    // ------------------------------------------------------------------ VO 装配

    private List<BookListVO> assemble(List<BookList> lists, boolean withBooks) {
        if (lists.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> users = userService.mapByIds(lists.stream()
                .map(BookList::getUserId).collect(Collectors.toSet()));
        List<Long> listIds = lists.stream().map(BookList::getId).collect(Collectors.toList());

        List<BookListItem> allItems = bookListItemMapper.selectList(new LambdaQueryWrapper<BookListItem>()
                .in(BookListItem::getListId, listIds));
        Map<Long, List<BookListItem>> itemsByList = allItems.stream()
                .collect(Collectors.groupingBy(BookListItem::getListId));

        Long currentUser = SecurityUtils.userIdOrNull();
        Set<Long> subscribedIds = currentUser == null ? Set.of()
                : subscribeMapper.selectList(new LambdaQueryWrapper<BookListSubscribe>()
                        .eq(BookListSubscribe::getUserId, currentUser).in(BookListSubscribe::getListId, listIds))
                .stream().map(BookListSubscribe::getListId).collect(Collectors.toSet());

        Map<Long, Book> books = withBooks && !allItems.isEmpty()
                ? bookMapper.selectBatchIds(allItems.stream().map(BookListItem::getBookId)
                .collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Book::getId, b -> b, (a, b) -> a))
                : Map.of();

        List<BookListVO> result = new ArrayList<>();
        for (BookList list : lists) {
            BookListVO vo = new BookListVO();
            vo.setId(list.getId());
            vo.setUserId(list.getUserId());
            vo.setTitle(list.getTitle());
            vo.setDescription(list.getDescription());
            vo.setIsPublic(list.getIsPublic());
            vo.setSubscribeCount(list.getSubscribeCount());
            vo.setCreateTime(list.getCreateTime());
            vo.setUpdateTime(list.getUpdateTime());
            User user = users.get(list.getUserId());
            vo.setNickname(user == null ? "已注销用户"
                    : StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname());
            vo.setAvatar(user == null ? null : user.getAvatar());
            LevelInfo levelInfo = LevelInfo.fromPoints(user == null ? 0 : user.getPoints());
            vo.setAuthorLevel(levelInfo.getLevel());
            vo.setAuthorLevelName(levelInfo.getLevelName());
            vo.setItemCount(itemsByList.getOrDefault(list.getId(), List.of()).size());
            vo.setSubscribed(subscribedIds.contains(list.getId()));
            if (withBooks) {
                List<BookListItemVO> itemVOs = itemsByList.getOrDefault(list.getId(), List.of()).stream()
                        .sorted(Comparator.comparing(i -> i.getSort() == null ? 0 : i.getSort()))
                        .map(item -> toItemVO(item, books.get(item.getBookId())))
                        .collect(Collectors.toList());
                vo.setBooks(itemVOs);
            }
            result.add(vo);
        }
        return result;
    }

    private BookListItemVO toItemVO(BookListItem item, Book book) {
        BookListItemVO vo = new BookListItemVO();
        vo.setId(item.getId());
        vo.setBookId(item.getBookId());
        vo.setSort(item.getSort());
        vo.setNote(item.getNote());
        if (book != null) {
            vo.setBookTitle(book.getTitle());
            vo.setBookAuthor(book.getAuthor());
            vo.setBookCover(book.getCover());
            vo.setAvgScore(book.getAvgScore());
            vo.setReviewCount(book.getReviewCount());
        }
        return vo;
    }
}
