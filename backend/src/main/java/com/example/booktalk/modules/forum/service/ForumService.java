package com.example.booktalk.modules.forum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.admin.service.AdminLogService;
import com.example.booktalk.modules.forum.dto.PostDTO;
import com.example.booktalk.modules.forum.dto.PostUpdateDTO;
import com.example.booktalk.modules.forum.dto.ReplyDTO;
import com.example.booktalk.modules.forum.entity.ForumBoard;
import com.example.booktalk.modules.forum.entity.Post;
import com.example.booktalk.modules.forum.entity.PostLike;
import com.example.booktalk.modules.forum.entity.Reply;
import com.example.booktalk.modules.forum.mapper.ForumBoardMapper;
import com.example.booktalk.modules.forum.mapper.PostLikeMapper;
import com.example.booktalk.modules.forum.mapper.PostMapper;
import com.example.booktalk.modules.forum.mapper.ReplyMapper;
import com.example.booktalk.modules.forum.vo.PostVO;
import com.example.booktalk.modules.forum.vo.ReplyVO;
import com.example.booktalk.modules.message.service.NotificationService;
import com.example.booktalk.modules.point.service.PointService;
import com.example.booktalk.modules.point.vo.LevelInfo;
import com.example.booktalk.modules.user.entity.User;
import com.example.booktalk.modules.user.service.UserService;
import com.example.booktalk.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ForumService {

    private final ForumBoardMapper boardMapper;
    private final PostMapper postMapper;
    private final ReplyMapper replyMapper;
    private final PostLikeMapper postLikeMapper;
    private final UserService userService;
    private final ContentGuard contentGuard;
    private final PointService pointService;
    private final NotificationService notificationService;
    private final AdminLogService adminLogService;

    public ForumService(ForumBoardMapper boardMapper, PostMapper postMapper, ReplyMapper replyMapper,
                        PostLikeMapper postLikeMapper, UserService userService,
                        ContentGuard contentGuard, PointService pointService,
                        NotificationService notificationService, AdminLogService adminLogService) {
        this.boardMapper = boardMapper;
        this.postMapper = postMapper;
        this.replyMapper = replyMapper;
        this.postLikeMapper = postLikeMapper;
        this.userService = userService;
        this.contentGuard = contentGuard;
        this.pointService = pointService;
        this.notificationService = notificationService;
        this.adminLogService = adminLogService;
    }

    // ------------------------------------------------------------------ 板块

    public List<ForumBoard> boards() {
        return boardMapper.selectList(new LambdaQueryWrapper<ForumBoard>()
                .orderByAsc(ForumBoard::getSort).orderByAsc(ForumBoard::getId));
    }

    public ForumBoard requireBoard(Long id) {
        ForumBoard board = boardMapper.selectById(id);
        if (board == null) {
            throw new BizException(404, "板块不存在");
        }
        return board;
    }

    @Transactional
    public Long createBoard(ForumBoard board) {
        String name = validateBoard(board, null);
        board.setId(null);
        board.setName(name);
        if (board.getSort() == null) {
            board.setSort(0);
        }
        boardMapper.insert(board);
        return board.getId();
    }

    @Transactional
    public void updateBoard(Long id, ForumBoard board) {
        ForumBoard exists = requireBoard(id);
        String name = validateBoard(board, id);
        ForumBoard update = new ForumBoard();
        update.setId(id);
        update.setName(name);
        update.setDescription(board.getDescription());
        update.setSort(board.getSort() == null ? exists.getSort() : board.getSort());
        boardMapper.updateById(update);
    }

    private String validateBoard(ForumBoard board, Long excludeId) {
        if (StringUtils.isBlank(board.getName())) {
            throw new BizException("板块名称不能为空");
        }
        String name = board.getName().trim();
        if (name.length() > 50) {
            throw new BizException("板块名称不能超过 50 个字符");
        }
        if (board.getDescription() != null && board.getDescription().length() > 255) {
            throw new BizException("板块描述不能超过 255 个字符");
        }
        contentGuard.checkSensitive(name, board.getDescription());
        LambdaQueryWrapper<ForumBoard> wrapper = new LambdaQueryWrapper<ForumBoard>()
                .eq(ForumBoard::getName, name);
        if (excludeId != null) {
            wrapper.ne(ForumBoard::getId, excludeId);
        }
        Long dup = boardMapper.selectCount(wrapper);
        if (dup != null && dup > 0) {
            throw new BizException("板块名称已存在");
        }
        return name;
    }

    @Transactional
    public void deleteBoard(Long id) {
        requireBoard(id);
        Long posts = postMapper.selectCount(new LambdaQueryWrapper<Post>().eq(Post::getBoardId, id));
        if (posts != null && posts > 0) {
            throw new BizException("该板块下仍有帖子，无法删除");
        }
        boardMapper.deleteById(id);
    }

    // ------------------------------------------------------------------ 帖子列表 / 详情

    public PageResult<PostVO> page(PageQuery query, Long boardId, String sortBy) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<Post>().eq(Post::getStatus, 1);
        if (boardId != null) {
            wrapper.eq(Post::getBoardId, boardId);
        }
        if (StringUtils.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(Post::getTitle, kw).or().like(Post::getContent, kw));
        }
        if ("hot".equals(sortBy)) {
            wrapper.orderByDesc(Post::getTop).orderByDesc(Post::getLikeCount).orderByDesc(Post::getReplyCount);
        } else {
            wrapper.orderByDesc(Post::getTop).orderByDesc(Post::getCreateTime);
        }
        Page<Post> page = postMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<PostVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<PostVO> myPosts(PageQuery query) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<Post>()
                .eq(Post::getUserId, SecurityUtils.userId())
                .orderByDesc(Post::getCreateTime);
        Page<Post> page = postMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<PostVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<PostVO> userPublicPage(Long userId, PageQuery query) {
        userService.require(userId);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<Post>()
                .eq(Post::getUserId, userId)
                .eq(Post::getStatus, 1)
                .orderByDesc(Post::getCreateTime);
        Page<Post> page = postMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<PostVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public PageResult<PostVO> adminPage(PageQuery query) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<Post>()
                .orderByDesc(Post::getCreateTime);
        if (StringUtils.isNotBlank(query.getKeyword())) {
            wrapper.like(Post::getTitle, query.getKeyword().trim());
        }
        Page<Post> page = postMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        List<PostVO> records = assemble(page.getRecords(), false);
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public PostVO detail(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new BizException(404, "帖子不存在");
        }
        Long currentUser = SecurityUtils.userIdOrNull();
        boolean owner = Objects.equals(post.getUserId(), currentUser);
        if (post.getStatus() != null && post.getStatus() == 0 && !owner && !SecurityUtils.isAdmin()) {
            throw new BizException(404, "帖子不存在或已被隐藏");
        }
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, id).setSql("view_count = view_count + 1"));
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        return assemble(List.of(post), true).get(0);
    }

    // ------------------------------------------------------------------ 发帖 / 编辑 / 回帖 / 点赞

    @Transactional
    public Long createPost(PostDTO dto) {
        requireBoard(dto.getBoardId());
        String title = dto.getTitle().trim();
        String content = dto.getContent().trim();
        if (title.length() < 2) {
            throw new BizException("标题至少 2 个字符");
        }
        if (content.length() < 2) {
            throw new BizException("内容至少 2 个字符");
        }
        contentGuard.checkSensitive(title, content);
        Post post = new Post();
        post.setBoardId(dto.getBoardId());
        post.setUserId(SecurityUtils.userId());
        post.setTitle(title);
        post.setContent(content);
        post.setLikeCount(0);
        post.setReplyCount(0);
        post.setViewCount(0);
        post.setFeatured(0);
        post.setTop(0);
        post.setStatus(1);
        postMapper.insert(post);
        pointService.award(post.getUserId(), "post", 10, "post", post.getId(),
                "发布帖子《" + title + "》", true, 5);
        return post.getId();
    }

    @Transactional
    public void updatePost(Long id, PostDTO dto) {
        Post post = requirePost(id);
        SecurityUtils.checkOwnerOrAdmin(post.getUserId());
        if (post.getStatus() != null && post.getStatus() == 0 && !SecurityUtils.isAdmin()) {
            throw new BizException("该帖子已被管理员隐藏，暂不可编辑");
        }
        requireBoard(dto.getBoardId());
        String title = dto.getTitle().trim();
        String content = dto.getContent().trim();
        if (title.length() < 2) {
            throw new BizException("标题至少 2 个字符");
        }
        if (content.length() < 2) {
            throw new BizException("内容至少 2 个字符");
        }
        contentGuard.checkSensitive(title, content);
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, id)
                .set(Post::getBoardId, dto.getBoardId())
                .set(Post::getTitle, title)
                .set(Post::getContent, content));
    }

    @Transactional
    public void deletePost(Long id) {
        Post post = requirePost(id);
        SecurityUtils.checkOwnerOrAdmin(post.getUserId());
        postMapper.deleteById(id);
        replyMapper.delete(new LambdaQueryWrapper<Reply>().eq(Reply::getPostId, id));
        postLikeMapper.delete(new LambdaQueryWrapper<PostLike>().eq(PostLike::getPostId, id));
    }

    @Transactional
    public Map<String, Object> likePost(Long id) {
        Post post = requirePost(id);
        if (post.getStatus() != null && post.getStatus() == 0) {
            throw new BizException("帖子已被隐藏");
        }
        Long userId = SecurityUtils.userId();
        PostLike exists = postLikeMapper.selectOne(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, id).eq(PostLike::getUserId, userId).last("limit 1"));
        boolean liked;
        if (exists == null) {
            PostLike like = new PostLike();
            like.setPostId(id);
            like.setUserId(userId);
            postLikeMapper.insert(like);
            liked = true;
        } else {
            postLikeMapper.deleteById(exists.getId());
            liked = false;
        }
        Long count = postLikeMapper.selectCount(new LambdaQueryWrapper<PostLike>()
                .eq(PostLike::getPostId, id));
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, id).set(Post::getLikeCount, count == null ? 0 : count));
        if (liked) {
            User actor = userService.findById(userId);
            notificationService.send(post.getUserId(), userId, "post_like",
                    displayName(actor) + " 赞了你的帖子", post.getTitle(), "post", id);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("liked", liked);
        data.put("likeCount", count == null ? 0 : count);
        return data;
    }

    @Transactional
    public ReplyVO reply(Long postId, ReplyDTO dto) {
        Post post = requirePost(postId);
        if (post.getStatus() != null && post.getStatus() == 0) {
            throw new BizException("帖子已被隐藏，无法回复");
        }
        String content = dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BizException("回复内容不能为空");
        }
        contentGuard.checkSensitive(content);
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        Reply parent = null;
        if (parentId > 0) {
            parent = replyMapper.selectById(parentId);
            if (parent == null || !Objects.equals(parent.getPostId(), postId)) {
                throw new BizException("回复的楼层不存在");
            }
        }
        Reply reply = new Reply();
        reply.setPostId(postId);
        reply.setUserId(SecurityUtils.userId());
        reply.setParentId(parentId);
        reply.setContent(content);
        reply.setLikeCount(0);
        replyMapper.insert(reply);
        refreshReplyCount(postId);

        ReplyVO vo = new ReplyVO();
        vo.setId(reply.getId());
        vo.setPostId(postId);
        vo.setUserId(reply.getUserId());
        vo.setParentId(parentId);
        vo.setContent(reply.getContent());
        vo.setLikeCount(0);
        vo.setCreateTime(java.time.LocalDateTime.now());
        User author = userService.findById(reply.getUserId());
        vo.setNickname(displayName(author));
        vo.setAvatar(author == null ? null : author.getAvatar());
        if (parent != null) {
            vo.setReplyToNickname(displayName(userService.findById(parent.getUserId())));
        }

        String actorName = displayName(author);
        notificationService.send(post.getUserId(), reply.getUserId(), "post_reply",
                actorName + " 回复了你的帖子《" + post.getTitle() + "》", content, "post", postId);
        if (parent != null && !Objects.equals(parent.getUserId(), post.getUserId())) {
            notificationService.send(parent.getUserId(), reply.getUserId(), "post_reply",
                    actorName + " 回复了你在帖子中的发言", content, "post", postId);
        }
        return vo;
    }

    @Transactional
    public void deleteReply(Long id) {
        Reply reply = replyMapper.selectById(id);
        if (reply == null) {
            throw new BizException(404, "回复不存在");
        }
        SecurityUtils.checkOwnerOrAdmin(reply.getUserId());
        List<Reply> allReplies = replyMapper.selectList(new LambdaQueryWrapper<Reply>()
                .eq(Reply::getPostId, reply.getPostId()));
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (Reply item : allReplies) {
            childrenMap.computeIfAbsent(item.getParentId() == null ? 0L : item.getParentId(), k -> new ArrayList<>())
                    .add(item.getId());
        }
        List<Long> toDelete = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(id);
        while (!queue.isEmpty()) {
            Long curr = queue.poll();
            toDelete.add(curr);
            List<Long> children = childrenMap.get(curr);
            if (children != null) {
                queue.addAll(children);
            }
        }
        replyMapper.deleteBatchIds(toDelete);
        refreshReplyCount(reply.getPostId());
        if (SecurityUtils.isAdmin() && !Objects.equals(reply.getUserId(), SecurityUtils.userIdOrNull())) {
            adminLogService.log("content", "删除帖子回复", "reply", id, reply.getContent());
        }
    }

    @Transactional
    public void adminUpdate(Long id, PostUpdateDTO dto) {
        requirePost(id);
        LambdaUpdateWrapper<Post> update = new LambdaUpdateWrapper<Post>().eq(Post::getId, id);
        boolean changed = false;
        if (dto.getFeatured() != null) {
            update.set(Post::getFeatured, dto.getFeatured());
            changed = true;
        }
        if (dto.getTop() != null) {
            update.set(Post::getTop, dto.getTop());
            changed = true;
        }
        if (dto.getStatus() != null) {
            update.set(Post::getStatus, dto.getStatus());
            changed = true;
        }
        if (changed) {
            postMapper.update(null, update);
        }
    }

    public Post requirePost(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null) {
            throw new BizException(404, "帖子不存在");
        }
        return post;
    }

    public long countAll() {
        return postMapper.selectCount(new LambdaQueryWrapper<Post>().eq(Post::getStatus, 1));
    }

    private void refreshReplyCount(Long postId) {
        Long count = replyMapper.selectCount(new LambdaQueryWrapper<Reply>().eq(Reply::getPostId, postId));
        postMapper.update(null, new LambdaUpdateWrapper<Post>()
                .eq(Post::getId, postId).set(Post::getReplyCount, count == null ? 0 : count));
    }

    // ------------------------------------------------------------------ VO

    private List<PostVO> assemble(List<Post> posts, boolean withReplies) {
        if (posts.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, User> users = userService.mapByIds(posts.stream()
                .map(Post::getUserId).collect(Collectors.toSet()));
        Map<Long, String> boards = boardMapper.selectBatchIds(posts.stream()
                        .map(Post::getBoardId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ForumBoard::getId, ForumBoard::getName, (a, b) -> a));

        Long currentUser = SecurityUtils.userIdOrNull();
        Set<Long> likedIds = currentUser == null ? Set.of()
                : postLikeMapper.selectList(new LambdaQueryWrapper<PostLike>()
                        .eq(PostLike::getUserId, currentUser)
                        .in(PostLike::getPostId, posts.stream().map(Post::getId).collect(Collectors.toList())))
                .stream().map(PostLike::getPostId).collect(Collectors.toSet());

        Map<Long, List<ReplyVO>> repliesByPost = new HashMap<>();
        if (withReplies) {
            List<Reply> replies = replyMapper.selectList(new LambdaQueryWrapper<Reply>()
                    .in(Reply::getPostId, posts.stream().map(Post::getId).collect(Collectors.toList()))
                    .orderByAsc(Reply::getCreateTime));
            Map<Long, User> replyUsers = userService.mapByIds(replies.stream()
                    .map(Reply::getUserId).collect(Collectors.toSet()));
            Map<Long, Reply> byId = replies.stream()
                    .collect(Collectors.toMap(Reply::getId, r -> r, (a, b) -> a));
            for (Reply reply : replies) {
                ReplyVO vo = toReplyVO(reply, replyUsers, byId);
                repliesByPost.computeIfAbsent(reply.getPostId(), k -> new ArrayList<>()).add(vo);
            }
        }

        List<PostVO> result = new ArrayList<>();
        for (Post post : posts) {
            PostVO vo = new PostVO();
            vo.setId(post.getId());
            vo.setBoardId(post.getBoardId());
            vo.setUserId(post.getUserId());
            vo.setTitle(post.getTitle());
            vo.setContent(post.getContent());
            vo.setLikeCount(post.getLikeCount());
            vo.setReplyCount(post.getReplyCount());
            vo.setViewCount(post.getViewCount());
            vo.setFeatured(post.getFeatured());
            vo.setTop(post.getTop());
            vo.setStatus(post.getStatus());
            vo.setCreateTime(post.getCreateTime());
            vo.setUpdateTime(post.getUpdateTime());
            User user = users.get(post.getUserId());
            vo.setNickname(displayName(user));
            vo.setAvatar(user == null ? null : user.getAvatar());
            LevelInfo levelInfo = LevelInfo.fromPoints(user == null ? 0 : user.getPoints());
            vo.setAuthorLevel(levelInfo.getLevel());
            vo.setAuthorLevelName(levelInfo.getLevelName());
            vo.setBoardName(boards.get(post.getBoardId()));
            vo.setLiked(likedIds.contains(post.getId()));
            if (withReplies) {
                List<ReplyVO> replies = repliesByPost.getOrDefault(post.getId(), new ArrayList<>());
                replies.sort(Comparator.comparing(ReplyVO::getId));
                vo.setReplies(replies);
            }
            result.add(vo);
        }
        return result;
    }

    private ReplyVO toReplyVO(Reply reply, Map<Long, User> users, Map<Long, Reply> byId) {
        ReplyVO vo = new ReplyVO();
        vo.setId(reply.getId());
        vo.setPostId(reply.getPostId());
        vo.setUserId(reply.getUserId());
        vo.setParentId(reply.getParentId());
        vo.setContent(reply.getContent());
        vo.setLikeCount(reply.getLikeCount());
        vo.setCreateTime(reply.getCreateTime());
        User user = users.get(reply.getUserId());
        vo.setNickname(displayName(user));
        vo.setAvatar(user == null ? null : user.getAvatar());
        if (reply.getParentId() != null && reply.getParentId() > 0) {
            Reply parent = byId.get(reply.getParentId());
            if (parent != null) {
                vo.setReplyToNickname(displayName(users.get(parent.getUserId())));
            }
        }
        return vo;
    }

    private String displayName(User user) {
        if (user == null) {
            return "已注销用户";
        }
        return StringUtils.isBlank(user.getNickname()) ? user.getUsername() : user.getNickname();
    }
}
