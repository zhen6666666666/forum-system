package com.example.forum.service.impl;

import com.example.forum.dto.PostReportVo;
import com.example.forum.mapper.PostMapper;
import com.example.forum.mapper.PostReportMapper;
import com.example.forum.service.PostReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostReportServiceImpl implements PostReportService {

    @Autowired
    private PostReportMapper postReportMapper;

    @Autowired
    private PostMapper postMapper;

    @Override
    public boolean addReport(Long postId, Long userId, String reason) {
        return postReportMapper.insertReport(postId, userId, reason) > 0;
    }

    /**
     * 1. 查询举报列表（将前端传来的 PENDING/PROCESSED/REJECTED 转换为 0/1/2）
     */
    @Override
    public List<PostReportVo> getReportListByStatus(String status) {
        Integer statusCode = parseStatusCode(status);
        return postReportMapper.selectReportListByStatus(statusCode);
    }

    /**
     * 2. 举报受理：下架原帖(status=2) + 举报单设为已处理(status=1)
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean acceptReport(Long reportId, Long postId) {
        if (postId != null) {
            // 将原帖状态修改为 2 (下架/需修改)
            postMapper.updateStatus(postId, 2, "收到违规举报，已被管理员下架");
        }
        // 更新举报状态为 1 (已处理)
        return postReportMapper.updateReportStatus(reportId, 1) > 0;
    }

    /**
     * 3. 举报驳回：保留原帖 + 举报单设为已驳回(status=2)
     */
    @Override
    public boolean rejectReport(Long reportId) {
        // 更新举报状态为 2 (已驳回)
        return postReportMapper.updateReportStatus(reportId, 2) > 0;
    }

    // 辅助工具方法：将字符串状态解析为对应的数据库数字码
    private Integer parseStatusCode(String status) {
        if ("PROCESSED".equalsIgnoreCase(status) || "1".equals(status)) {
            return 1;
        } else if ("REJECTED".equalsIgnoreCase(status) || "2".equals(status)) {
            return 2;
        }
        return 0; // 默认 0 (PENDING 待处理)
    }
}