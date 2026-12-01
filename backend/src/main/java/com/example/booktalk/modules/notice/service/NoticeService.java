package com.example.booktalk.modules.notice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.booktalk.common.BizException;
import com.example.booktalk.common.ContentGuard;
import com.example.booktalk.common.PageQuery;
import com.example.booktalk.common.PageResult;
import com.example.booktalk.modules.notice.dto.NoticeDTO;
import com.example.booktalk.modules.notice.entity.Notice;
import com.example.booktalk.modules.notice.mapper.NoticeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NoticeService {

    private final NoticeMapper noticeMapper;
    private final ContentGuard contentGuard;

    public NoticeService(NoticeMapper noticeMapper, ContentGuard contentGuard) {
        this.noticeMapper = noticeMapper;
        this.contentGuard = contentGuard;
    }

    /** 前台：公告与轮播图（仅显示状态） */
    public List<Notice> publicList(Integer type) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .eq(Notice::getStatus, 1)
                .orderByAsc(Notice::getSort)
                .orderByDesc(Notice::getCreateTime);
        if (type != null) {
            wrapper.eq(Notice::getType, type);
        }
        return noticeMapper.selectList(wrapper);
    }

    public PageResult<Notice> adminPage(PageQuery query, Integer type) {
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .orderByAsc(Notice::getType).orderByAsc(Notice::getSort)
                .orderByDesc(Notice::getCreateTime);
        if (type != null) {
            wrapper.eq(Notice::getType, type);
        }
        Page<Notice> page = noticeMapper.selectPage(new Page<>(query.getCurrent(), query.getSize()), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public Long create(NoticeDTO dto) {
        Notice notice = new Notice();
        apply(notice, dto);
        noticeMapper.insert(notice);
        return notice.getId();
    }

    @Transactional
    public void update(Long id, NoticeDTO dto) {
        Notice exists = noticeMapper.selectById(id);
        if (exists == null) {
            throw new BizException(404, "公告不存在");
        }
        Notice notice = new Notice();
        apply(notice, dto);
        noticeMapper.update(null, new LambdaUpdateWrapper<Notice>()
                .eq(Notice::getId, id)
                .set(Notice::getTitle, notice.getTitle())
                .set(Notice::getContent, notice.getContent())
                .set(Notice::getType, notice.getType())
                .set(Notice::getImage, notice.getImage())
                .set(Notice::getSort, notice.getSort())
                .set(Notice::getStatus, notice.getStatus()));
    }

    @Transactional
    public void delete(Long id) {
        if (noticeMapper.selectById(id) == null) {
            throw new BizException(404, "公告不存在");
        }
        noticeMapper.deleteById(id);
    }

    private void apply(Notice notice, NoticeDTO dto) {
        contentGuard.checkSensitive(dto.getTitle(), dto.getContent());
        notice.setTitle(dto.getTitle().trim());
        notice.setContent(dto.getContent());
        notice.setType(dto.getType() == null ? 1 : dto.getType());
        notice.setImage(contentGuard.validateImageUrl(dto.getImage(), "配图地址"));
        notice.setSort(dto.getSort() == null ? 0 : dto.getSort());
        notice.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }
}
