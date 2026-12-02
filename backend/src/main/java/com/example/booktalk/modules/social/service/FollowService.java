package com.example.booktalk.modules.social.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.book.entity.Book;
import com.example.booktalk.modules.book.mapper.BookMapper;
import com.example.booktalk.modules.booklist.entity.BookList;
import com.example.booktalk.modules.booklist.entity.BookListItem;
import com.example.booktalk.modules.booklist.mapper.BookListItemMapper;
import com.example.booktalk.modules.booklist.mapper.BookListMapper;
import com.example.booktalk.modules.forum.entity.Post;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.review.entity.Review;
import com.example.booktalk.modules.review.mapper.ReviewMapper;
import com.example.booktalk.modules.social.entity.UserFollow;
import com.example.booktalk.modules.social.mapper.UserFollowMapper;
import com.example.booktalk.modules.social.vo.FeedItemVO;
import com.example.booktalk.modules.social.vo.FollowUserVO;
import com.example.booktalk.modules.social.vo.PublicUserVO;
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
public class FollowService {

    private final UserFollowMapper followMapper;
    private final UserService userService;
    private final ReviewMapper reviewMapper;
    private final BookListMapper bookListMapper;
    private final BookListItemMapper bookListItemMapper;
    private final PostMapper postMapper;
    private final BookMapper bookMapper;
    private final NotificationService notificationService;

    public FollowService(UserFollowMapper followMapper, UserService userService,
                         ReviewMapper reviewMapper, BookListMapper bookListMapper,
                         BookListItemMapper bookListItemMapper, PostMapper postMapper,
                         BookMapper bookMapper, NotificationService notificationService) {
        this.followMapper = followMapper;
        this.userService = userService;
        this.reviewMapper = reviewMapper;
        this.bookListMapper = bookListMapper;
        this.bookListItemMapper = bookListItemMapper;
        this.postMapper = postMapper;
        this.bookMapper = bookMapper;
        this.notificationService = notificationService;
    }

    public PublicUserVO publicProfile(Long targetUserId) {
        User user = userService.require(targetUserId);
        if ((user.getStatus() == null || user.getStatus() == 0) && !SecurityUtils.isAdmin()) {
            throw new BizException(404, "用户不存在或已禁用");
        }
        PublicUserVO vo = new PublicUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(displayName(user));
        vo.setAvatar(user.getAvatar());
        vo.setBio(user.getBio());
        vo.setPoints(user.getPoints() == null ? 0 : user.getPoints());
        LevelInfo levelInfo = LevelInfo.fromPoints(user.getPoints());
        vo.setLevel(levelInfo.getLevel());
        vo.setLevelName(levelInfo.getLevelName());
        vo.setCreateTime(user.getCreateTime());
        vo.setAdmin(SecurityUtils.hasAdminRole(user.getRole()));
        vo.setSuperAdmin(SecurityUtils.isSuperAdminRole(user.getRole()));
        vo.setFollowerCount(count(followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFolloweeId, targetUserId))));
        vo.setFollowingCount(count(followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, targetUserId))));
        vo.setReviewCount(count(reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, targetUserId).eq(Review::getStatus, 1))));
        vo.setBookListCount(count(bookListMapper.selectCount(new LambdaQueryWrapper<BookList>()
                .eq(BookList::getUserId, targetUserId).eq(BookList::getIsPublic, 1))));
        vo.setPostCount(count(postMapper.selectCount(new LambdaQueryWrapper<Post>()
                .eq(Post::getUserId, targetUserId).eq(Post::getStatus, 1))));
        Long current = SecurityUtils.userIdOrNull();
        vo.setFollowed(current != null && !Objects.equals(current, targetUserId)
                && followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, current)
                .eq(UserFollow::getFolloweeId, targetUserId)) > 0);
        return vo;
    }

    @Transactional
    public Map<String, Object> toggleFollow(Long targetUserId) {
        Long me = SecurityUtils.userId();
        if (Objects.equals(me, targetUserId)) {
            throw new BizException("不能关注自己");
        }
        User target = userService.require(targetUserId);
        if (target.getStatus() == null || target.getStatus() == 0) {
            throw new BizException("该账号已禁用，无法关注");
        }
        UserFollow exists = followMapper.selectOne(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFollowerId, me)
                .eq(UserFollow::getFolloweeId, targetUserId)
                .last("limit 1"));
        boolean followed;
        if (exists == null) {
            UserFollow uf = new UserFollow();
            uf.setFollowerId(me);
            uf.setFolloweeId(targetUserId);
            followMapper.insert(uf);
            followed = true;
            User actor = userService.findById(me);
            notificationService.send(targetUserId, me, "follow",
                    displayName(actor) + " 关注了你",
                    "去看看 TA 的主页和书单吧", "user", me);
        } else {
            followMapper.deleteById(exists.getId());
            followed = false;
        }
        long followerCount = count(followMapper.selectCount(new LambdaQueryWrapper<UserFollow>()
                .eq(UserFollow::getFolloweeId, targetUserId)));
        Map<String, Object> result = new HashMap<>();
        result.put("followed", followed);
        result.put("followerCount", followerCount);
        return result;
    }

    public PageResult<FollowUserVO> following(Long userId, PageQuery query) {
        userService.require(userId);
        Page<UserFollow> page = followMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()),
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, userId)
                        .orderByDesc(UserFollow::getCreateTime));
        return toFollowUsers(page, true);
    }

    public PageResult<FollowUserVO> followers(Long userId, PageQuery query) {
        userService.require(userId);
        Page<UserFollow> page = followMapper.selectPage(
                new Page<>(query.getCurrent(), query.getSize()),
                new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFolloweeId, userId)
                        .orderByDesc(UserFollow::getCreateTime));
        return toFollowUsers(page, false);
    }

    public PageResult<FeedItemVO> feed(PageQuery query, String type) {
        Long me = SecurityUtils.userId();
        List<Long> followeeIds = followMapper.selectList(new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, me))
                .stream().map(UserFollow::getFolloweeId).distinct().collect(Collectors.toList());
        if (followeeIds.isEmpty()) {
            return PageResult.of(List.of(), 0, query.getCurrent(), query.getSize());
        }
        String mode = StringUtils.isBlank(type) ? "all" : type.trim();
        int fetchLimit = (int) Math.min(200, query.getCurrent() * query.getSize() + 20);

        List<Review> reviews = ("all".equals(mode) || "review".equals(mode))
                ? reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .in(Review::getUserId, followeeIds)
                .eq(Review::getStatus, 1)
                .orderByDesc(Review::getCreateTime)
                .last("limit " + fetchLimit))
                : List.of();
        List<BookList> lists = ("all".equals(mode) || "booklist".equals(mode))
                ? bookListMapper.selectList(new LambdaQueryWrapper<BookList>()
                .in(BookList::getUserId, followeeIds)
                .eq(BookList::getIsPublic, 1)
                .orderByDesc(BookList::getCreateTime)
                .last("limit " + fetchLimit))
                : List.of();

        Set<Long> userIds = new java.util.HashSet<>(followeeIds);
        Map<Long, User> users = userService.mapByIds(userIds);
        Map<Long, Book> books = reviews.isEmpty() ? Map.of()
                : bookMapper.selectBatchIds(reviews.stream().map(Review::getBookId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Book::getId, b -> b, (a, b) -> a));
        Map<Long, Long> listItemCounts = new HashMap<>();
        if (!lists.isEmpty()) {
            List<BookListItem> items = bookListItemMapper.selectList(new LambdaQueryWrapper<BookListItem>()
                    .in(BookListItem::getListId, lists.stream().map(BookList::getId).collect(Collectors.toSet())));
            for (BookListItem item : items) {
                listItemCounts.merge(item.getListId(), 1L, Long::sum);
            }
        }

        List<FeedItemVO> all = new ArrayList<>();
        for (Review r : reviews) {
            Book b = books.get(r.getBookId());
            if (b != null && b.getStatus() != null && b.getStatus() == 0) {
                continue;
            }
            FeedItemVO vo = new FeedItemVO();
            vo.setType("review");
            vo.setId(r.getId());
            vo.setUserId(r.getUserId());
            fillUser(vo, users.get(r.getUserId()));
            vo.setCreateTime(r.getCreateTime());
            vo.setBookId(r.getBookId());
            vo.setBookTitle(b == null ? null : b.getTitle());
            vo.setBookCover(b == null ? null : b.getCover());
            vo.setScore(r.getScore());
            vo.setContent(r.getContent());
            vo.setLikeCount(r.getLikeCount());
            vo.setReplyCount(r.getReplyCount());
            vo.setFeatured(r.getFeatured());
            all.add(vo);
        }
        for (BookList l : lists) {
            FeedItemVO vo = new FeedItemVO();
            vo.setType("booklist");
            vo.setId(l.getId());
            vo.setUserId(l.getUserId());
            fillUser(vo, users.get(l.getUserId()));
            vo.setCreateTime(l.getCreateTime());
            vo.setTitle(l.getTitle());
            vo.setDescription(l.getDescription());
            vo.setItemCount(listItemCounts.getOrDefault(l.getId(), 0L));
            vo.setSubscribeCount(l.getSubscribeCount());
            all.add(vo);
        }
        all.sort(Comparator.comparing(FeedItemVO::getCreateTime,
                Comparator.nullsLast(Comparator.reverseOrder())));

        long total = all.size();
        int from = (int) ((query.getCurrent() - 1) * query.getSize());
        if (from >= all.size()) {
            return PageResult.of(List.of(), total, query.getCurrent(), query.getSize());
        }
        int to = (int) Math.min(all.size(), from + query.getSize());
        return PageResult.of(all.subList(from, to), total, query.getCurrent(), query.getSize());
    }

    private PageResult<FollowUserVO> toFollowUsers(Page<UserFollow> page, boolean isFollowingQuery) {
        List<UserFollow> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }
        List<Long> targetIds = records.stream()
                .map(r -> isFollowingQuery ? r.getFolloweeId() : r.getFollowerId())
                .collect(Collectors.toList());
        Map<Long, User> users = userService.mapByIds(targetIds);

        Long me = SecurityUtils.userIdOrNull();
        Set<Long> myFollowings = me == null ? Set.of()
                : followMapper.selectList(new LambdaQueryWrapper<UserFollow>()
                        .eq(UserFollow::getFollowerId, me)
                        .in(UserFollow::getFolloweeId, targetIds))
                .stream().map(UserFollow::getFolloweeId).collect(Collectors.toSet());

        List<FollowUserVO> vos = new ArrayList<>();
        for (UserFollow uf : records) {
            Long uid = isFollowingQuery ? uf.getFolloweeId() : uf.getFollowerId();
            User user = users.get(uid);
            FollowUserVO vo = new FollowUserVO();
            vo.setId(uid);
            vo.setNickname(displayName(user));
            vo.setAvatar(user == null ? null : user.getAvatar());
            vo.setBio(user == null ? null : user.getBio());
            int pts = user == null || user.getPoints() == null ? 0 : user.getPoints();
            vo.setPoints(pts);
            LevelInfo levelInfo = LevelInfo.fromPoints(pts);
            vo.setLevel(levelInfo.getLevel());
            vo.setLevelName(levelInfo.getLevelName());
            vo.setFollowed(myFollowings.contains(uid));
            vo.setFollowTime(uf.getCreateTime());
            vos.add(vo);
        }
        return PageResult.of(vos, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private void fillUser(FeedItemVO vo, User user) {
        vo.setNickname(displayName(user));
        vo.setAvatar(user == null ? null : user.getAvatar());
        LevelInfo levelInfo = LevelInfo.fromPoints(user == null ? 0 : user.getPoints());
        vo.setAuthorLevel(levelInfo.getLevel());
        vo.setAuthorLevelName(levelInfo.getLevelName());
    }

    private String displayName(User user) {
        if (user == null) {
            return "已注销用户";
        }
        return StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname();
    }

    private long count(Long v) {
        return v == null ? 0 : v;
    }
}
