package com.example.forum.service;

import java.util.List;

public interface PostReportService {
    boolean addReport(Long postId, Long userId, String reason);

    List<?> getReportListByStatus(String status);

    //举报受理
    boolean acceptReport(Long reportId, Long postId);

    //举报驳回
    boolean rejectReport(Long reportId);
}