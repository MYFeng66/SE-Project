package com.se.project.resaleplatform;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.config.rules.DateType;
import com.baomidou.mybatisplus.generator.config.rules.NamingStrategy;

import java.util.Collections;

/**
 * MyBatis-Plus 代码生成器（3.5.9 / 3.5.16 通用的 FastAutoGenerator 写法）。
 *
 * <p>运行：IDEA 里右键本类 → Run 'Generator.main()'，或
 * <pre>mvn -q compile exec:java -Dexec.mainClass=com.se.project.resaleplatform.Generator</pre>
 *
 * <p>注意：
 * <ul>
 *   <li>生成前确认 MySQL 已启动、库 resale_platform 已建（schema.sql 跑过）</li>
 *   <li>默认输出到 src/main/java，已存在的同名文件不会覆盖</li>
 *   <li>只想看效果不动源码，把 OUTPUT_DIR 改成 {@code projectPath + "/gen-tmp"}</li>
 * </ul>
 */
public class Generator {

    // ==================== 改成你自己的环境 ====================
    private static final String URL =
            "jdbc:mysql://localhost:3306/resale_platform"
                    + "?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "123456";

    /** 基础包名，与项目一致 */
    private static final String BASE_PACKAGE = "com.se.project.resaleplatform";

    /** 要生成的表，多了会一起生成，少了就不生成 */
    private static final String[] TABLES = {
            "user", "invite_code", "appeal",
            "product", "product_image", "audit_record", "product_status_change",
            "reservation",
            "order_info", "order_item", "cart_item", "payment", "refund_request",
            "review", "review_reply",
            "report", "ticket", "ticket_message",
            "notification", "operation_log"
    };

    public static void main(String[] args) {
        String projectPath = System.getProperty("user.dir");

        // 生成到项目源码目录；想先看效果就换成 projectPath + "/gen-tmp"
        String outputDir = projectPath + "/src/main/java";
        // XML 单独放 resources，别混在 java 目录里
        String xmlDir = projectPath + "/src/main/resources/mapper";

        FastAutoGenerator.create(URL, USERNAME, PASSWORD)
                // ---------- 全局配置 ----------
                .globalConfig(builder -> builder
                        .outputDir(outputDir)
                        .disableOpenDir()              // 生成完不自动打开文件夹
                        .dateType(DateType.TIME_PACK)  // DATETIME -> LocalDateTime
                        .commentDate("yyyy-MM-dd"))

                // ---------- 包配置 ----------
                .packageConfig(builder -> builder
                        .parent(BASE_PACKAGE)
                        .entity("entity")
                        .mapper("mapper")
                        .service("service")
                        .serviceImpl("service.impl")
                        .controller("controller")
                        .xml("mapper")
                        .pathInfo(Collections.singletonMap(OutputFile.xml, xmlDir)))

                // ---------- 策略配置 ----------
                .strategyConfig(builder -> builder
                        .addInclude(TABLES)
                        // 表名没有前缀，不需要 addTablePrefix
                        .entityBuilder()
                        .enableLombok()
                        .enableTableFieldAnnotation()               // @TableField 注明列名
                        .idType(IdType.AUTO)                        // 建表用的是 AUTO_INCREMENT
                        .logicDeleteColumnName("deleted")           // 带 deleted 的表自动 @TableLogic
                        .naming(NamingStrategy.underline_to_camel)  // order_info -> OrderInfo
                        .columnNaming(NamingStrategy.underline_to_camel) // seller_id -> sellerId
                        .serviceBuilder()
                        .formatServiceFileName("%sService")         // UserService，不加 I 前缀
                        .formatServiceImplFileName("%sServiceImpl")
                        .controllerBuilder()
                        .enableRestStyle()                          // @RestController
                        .mapperBuilder()
                        .enableBaseResultMap()
                        .enableBaseColumnList())

                // ---------- 执行 ----------
                .execute();
    }
}
