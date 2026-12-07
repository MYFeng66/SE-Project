package com.se.project.resaleplatform.utils;


import com.se.project.resaleplatform.dto.Result;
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
public class PictureUtils {

    /** 图片保存的根目录（三个子目录都在它下面） */
    private static final Path BASE = Paths.get("D:/Study/Projects/SEProject/ResalePlatform/Pics");

    /** 允许的扩展名白名单；不在此列表的文件一律拒绝 */
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private static final long MAX_SIZE = 5 * 1024 * 1024;

    /** 上传一张图片：按 type 落盘到对应目录（含当天日期子目录），返回相对 URL。 */
    @PostMapping("/upload/image")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam("type") String type) throws IOException {

        //1. 基本校验，空文件或超过 5MB 直接拒绝
        if (file == null || file.isEmpty()) {
            return Result.fail("请选择图片");
        }
        if (file.getSize() > MAX_SIZE) {
            return Result.fail("图片不能超过 5MB");
        }

        //2. 根据 type 选择落盘目录 dirName 和返回的 URL 前缀 urlPrefix
        String nowStr = LocalDate.now().toString().replace("-","/");
        String dirName, urlPrefix;
        switch (type == null ? "" : type) {
            case "product" -> { dirName = "ProductPics"; urlPrefix = "/images/product"; }
            case "avatar"  -> { dirName = "IconPics";    urlPrefix = "/images/avatar"; }
            case "review"  -> { dirName = "ReviewPics";  urlPrefix = "/images/review"; }
            default -> { return Result.fail("图片类型不合法"); }
        }

        //3. 从原始文件名中截取扩展名（例如 "a.JPG" -> "jpg"），并校验白名单
        String original = file.getOriginalFilename();
        String ext = (original != null && original.lastIndexOf('.') >= 0)
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED.contains(ext)) {
            return Result.fail("仅支持 jpg/jpeg/png/gif/webp");
        }

        //4. 用 UUID 生成新文件名，保留扩展名。
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = BASE.resolve(dirName).resolve(nowStr);

        //5. 目录不存在就创建，然后写文件
        try {
            Files.createDirectories(dir);
        } catch (Exception e) {
            return Result.fail("创建图片目录失败");
        }
        file.transferTo(dir.resolve(filename).toFile());

        //6. 只返回相对 URL，数据库存的也是这个字符串.
        return Result.success(Map.of("url", urlPrefix + "/" + nowStr + "/" + filename));

    }
}
