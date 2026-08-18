package com.example.forum.controller;

import com.example.forum.config.Result;
import com.example.forum.dto.ReportProcessDTO;
import com.example.forum.service.PostReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/report")
public class AdminReportController {

    @Autowired
    private PostReportService reportService;

    /**
     * 1. 获取举报列表
     */
    @GetMapping("/list")
    public Result<?> getReportList(@RequestParam(value = "status", defaultValue = "PENDING") String status) {
        return Result.success(reportService.getReportListByStatus(status));
    }

    /**
     * 2. 处理举报（受理 / 驳回）
     */
    @PostMapping("/process")
    public Result<?> processReport(@RequestBody ReportProcessDTO dto) {
        if ("ACCEPT".equalsIgnoreCase(dto.getAction())) {
            // 受理举报
            reportService.acceptReport(dto.getReportId(), dto.getPostId());
        } else if ("REJECT".equalsIgnoreCase(dto.getAction())) {
            // 驳回举报
            reportService.rejectReport(dto.getReportId());
        } else {
            return Result.error("未知操作指令");
        }
        return Result.success(null);
    }
}