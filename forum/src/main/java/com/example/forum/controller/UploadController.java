package com.example.forum.controller;

import com.example.forum.config.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/upload")
public class UploadController {

    /**
     * 图片上传接口 (返回 String 类型的 URL)
     */
    @PostMapping("/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        if (file == null || file.isEmpty()) {
            return Result.error("上传文件不能为空");
        }

        // 1. 获取原文件名并提取后缀（例如: .jpg / .png）
        String originalFilename = file.getOriginalFilename();
        String suffix = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        // 2. UUID 生成新文件名
        String newFilename = UUID.randomUUID().toString().replaceAll("-", "") + suffix;

        try {
            // 3. 计算保存路径
            String projectPath = System.getProperty("user.dir");
            String savePath = projectPath + File.separator + "uploads" + File.separator + newFilename;

            File dest = new File(savePath);

            // 💡 关键修复：判断父级文件夹是否存在，不存在则自动创建
            if (!dest.getParentFile().exists()) {
                dest.getParentFile().mkdirs();
            }

            // 4. 保存文件到磁盘
            file.transferTo(dest);

            // 5. 拼接访问 URL
            String scheme = request.getScheme();       // http / https
            String serverName = request.getServerName(); // localhost / 域名
            int serverPort = request.getServerPort();   // 8080

            String fileUrl = scheme + "://" + serverName + ":" + serverPort + "/uploads/" + newFilename;

            return Result.success(fileUrl);

        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("图片上传失败，服务器内部错误");
        }
    }

    /**
     * 仅支持 PDF 文件上传
     */
    @PostMapping("/file")
    public Result<Map<String, String>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "fileName", required = false) String fileNameParam,
            HttpServletRequest request) {

        if (file == null || file.isEmpty()) {
            return Result.error("上传文件不能为空");
        }

        // 1. 获取文件名（优先取前端 formData 传上来的 fileNameParam）
        String originalFilename = (fileNameParam != null && !fileNameParam.trim().isEmpty())
                ? fileNameParam
                : file.getOriginalFilename();

        // 2. 双重校验文件格式（类型 OR 后缀）：
        // 校验①： Content-Type 是否为 application/pdf
        String contentType = file.getContentType();
        boolean isPdfMime = contentType != null && contentType.equalsIgnoreCase("application/pdf");

        // 校验②： 文件名后缀是否为 .pdf
        boolean isPdfExtension = originalFilename != null && originalFilename.toLowerCase().endsWith(".pdf");

        // 如果既不是 PDF 类型，后缀也不是 .pdf，则拦截报错
        if (!isPdfMime && !isPdfExtension) {
            return Result.error("系统仅支持上传 PDF 格式的文件！");
        }

        // 3. 💡 修复 H5 端上传 Blob 时文件名变成 "blob" 或缺失后缀的问题
        if (originalFilename == null || "blob".equalsIgnoreCase(originalFilename) || !originalFilename.toLowerCase().endsWith(".pdf")) {
            if (fileNameParam != null && !fileNameParam.trim().isEmpty()) {
                originalFilename = fileNameParam;
            } else {
                originalFilename = "PDF文档.pdf";
            }
            // 确保文件名带有 .pdf 后缀
            if (!originalFilename.toLowerCase().endsWith(".pdf")) {
                originalFilename += ".pdf";
            }
        }

        // 4. 生成服务器保存的物理文件名 (UUID.pdf)
        String newFilename = UUID.randomUUID().toString().replaceAll("-", "") + ".pdf";

        try {
            String projectPath = System.getProperty("user.dir");
            String savePath = projectPath + File.separator + "uploads" + File.separator + newFilename;

            File dest = new File(savePath);
            if (!dest.getParentFile().exists()) {
                dest.getParentFile().mkdirs();
            }

            file.transferTo(dest);

            String scheme = request.getScheme();
            String serverName = request.getServerName();
            int serverPort = request.getServerPort();

            String fileUrl = scheme + "://" + serverName + ":" + serverPort + "/uploads/" + newFilename;

            Map<String, String> resultMap = new HashMap<>();
            resultMap.put("url", fileUrl);
            resultMap.put("fileName", originalFilename);

            return Result.success(resultMap);
        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("文件上传失败，服务器内部错误");
        }
    }
}