package com.se.project.resaleplatform.controller;

import com.se.project.resaleplatform.dto.Result;
import com.se.project.resaleplatform.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 通用图片上传：POST /upload/image?type=product|avatar|review
 * 落盘到 ProductPics / IconPics / ReviewPics，返回相对 URL，不写数据库。
 */
@RestController
public class UploadController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_SIZE_BYTES = 5 * 1024 * 1024;

    private final Path picBase;

    public UploadController(@Value("${resale.pic-base}") String picBase) {
        this.picBase = Paths.get(picBase);
    }

    /** 上传一张图片：按 type 落盘到对应目录（含当天日期子目录），返回相对 URL */
    @PostMapping("/upload/image")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam("type") String type) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择图片");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BusinessException("图片不能超过 5MB");
        }

        String nowStr = LocalDate.now().toString().replace("-", "/");
        String dirName;
        String urlPrefix;
        switch (type == null ? "" : type) {
            case "product" -> { dirName = "ProductPics"; urlPrefix = "/images/product"; }
            case "avatar" -> { dirName = "IconPics"; urlPrefix = "/images/avatar"; }
            case "review" -> { dirName = "ReviewPics"; urlPrefix = "/images/review"; }
            default -> throw new BusinessException("图片类型不合法");
        }

        String original = file.getOriginalFilename();
        String ext = (original != null && original.lastIndexOf('.') >= 0)
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("仅支持 jpg/jpeg/png/gif/webp");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = picBase.resolve(dirName).resolve(nowStr);
        try {
            Files.createDirectories(dir);
        } catch (Exception e) {
            throw new BusinessException("创建图片目录失败");
        }
        file.transferTo(dir.resolve(filename).toFile());

        return Result.success(Map.of("url", urlPrefix + "/" + nowStr + "/" + filename));
    }
}
