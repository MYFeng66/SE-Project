package com.se.project.resaleplatform.fuzz;

import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.entity.UserAddress;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.UserAddressMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IAddressService;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 模糊测试（变异式随机模糊器）：对下单/收货地址入口持续喂入边界与随机变异输入，
 * 捕获非业务异常（崩溃）并输出可复现输入到 target/fuzz-artifacts/crashes.json。
 */
@SpringBootTest
@Transactional
class ResalePlatformFuzzTest {

    private static final long SEED = 20261218L;
    private static final int ORDER_ITERATIONS = 300;
    private static final int ADDRESS_ITERATIONS = 300;
    private static final Path OUT_DIR = Path.of("target", "fuzz-artifacts");

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private UserAddressMapper userAddressMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private IOrderService orderService;
    @Autowired
    private IAddressService addressService;

    private final List<String> crashes = new ArrayList<>();

    @AfterEach
    void tearDown() {
        UserHolder.remove();
    }

    private User insertUser(String nickname, String suffix) {
        User user = new User();
        user.setPhone("137" + suffix);
        user.setPasswordHash("fuzz-hash");
        user.setNickname(nickname);
        user.setRole(Role.USER);
        user.setAccountStatus("NORMAL");
        userMapper.insert(user);
        return user;
    }

    @Test
    @DisplayName("模糊测试：OrderService.create 与 AddressService 边界/变异输入")
    void fuzzOrderAndAddressInputs() throws IOException {
        String suffix = String.format("%08d", System.nanoTime() % 100_000_000L);
        User buyer = insertUser("模糊测试买家", suffix);
        User seller = insertUser("模糊测试卖家", String.format("%08d", (Long.parseLong(suffix) + 1) % 100_000_000L));
        Long buyerId = buyer.getId();

        UserAddress otherAddress = new UserAddress();
        otherAddress.setUserId(seller.getId());
        otherAddress.setName("卖家地址");
        otherAddress.setPhone("13800009999");
        otherAddress.setAddress("卖家宿舍 1 号");
        otherAddress.setIsDefault(false);
        userAddressMapper.insert(otherAddress);

        UserAddress ownAddress = new UserAddress();
        ownAddress.setUserId(buyerId);
        ownAddress.setName("买家地址");
        ownAddress.setPhone("13800008888");
        ownAddress.setAddress("买家宿舍 2 号");
        ownAddress.setIsDefault(true);
        userAddressMapper.insert(ownAddress);

        Product product = new Product();
        product.setSellerId(seller.getId());
        product.setTitle("模糊测试商品");
        product.setDescription("fuzz");
        product.setPrice(new BigDecimal("10.00"));
        product.setCategory("OTHER");
        product.setStatus("PUBLISHED");
        product.setViewCount(0);
        product.setDeleted(false);
        productMapper.insert(product);

        UserHolder.set(buyerId, Role.USER, "fuzz-token");
        Random rnd = new Random(SEED);

        // ===== 目标 1：OrderService.create(OrderForm) =====
        Long[] addressSeeds = {null, -1L, 0L, 999_999_999L, otherAddress.getId(), ownAddress.getId()};
        Long[] productSeeds = {null, -1L, 0L, product.getId(), 999_999_999L};
        Integer[] quantitySeeds = {null, -5, 0, 1, 2, Integer.MAX_VALUE};
        for (int i = 0; i < ORDER_ITERATIONS; i++) {
            OrderForm form = new OrderForm();
            form.setAddressId(pickLong(rnd, addressSeeds));
            int itemMode = rnd.nextInt(6);
            if (itemMode == 0) {
                form.setItems(null);
            } else if (itemMode == 1) {
                form.setItems(List.of());
            } else {
                List<OrderForm.Item> items = new ArrayList<>();
                int count = 1 + rnd.nextInt(2);
                for (int j = 0; j < count; j++) {
                    OrderForm.Item item = new OrderForm.Item();
                    item.setProductId(pickLong(rnd, productSeeds));
                    Integer qty;
                    if (rnd.nextInt(3) == 0) {
                        qty = rnd.nextInt();
                    } else {
                        qty = pickInt(rnd, quantitySeeds);
                    }
                    item.setQuantity(qty);
                    items.add(item);
                }
                form.setItems(items);
            }
            try {
                orderService.create(form);
            } catch (BusinessException expected) {
                // 预期内的业务拒绝
            } catch (Throwable crash) {
                crashes.add(crashRecord("OrderService.create", describe(form), crash));
            }
        }

        // ===== 目标 2：AddressService.updateAddress / addAddress 表单变异 =====
        String[] stringSeeds = {null, "", " ", "正常姓名", "a".repeat(300), "<script>", "'; DROP TABLE user;--"};
        for (int i = 0; i < ADDRESS_ITERATIONS; i++) {
            AddressForm form;
            if (rnd.nextInt(5) == 0) {
                form = null;
            } else {
                form = new AddressForm();
                form.setReceiverName(stringSeeds[rnd.nextInt(stringSeeds.length)]);
                form.setReceiverPhone(stringSeeds[rnd.nextInt(stringSeeds.length)]);
                form.setReceiverAddress(stringSeeds[rnd.nextInt(stringSeeds.length)]);
            }
            boolean isUpdate = rnd.nextBoolean();
            try {
                if (isUpdate) {
                    addressService.updateAddress(ownAddress.getId(), form);
                } else {
                    addressService.addAddress(form);
                }
            } catch (BusinessException expected) {
                // 预期内的业务拒绝
            } catch (Throwable crash) {
                crashes.add(crashRecord(isUpdate ? "AddressService.updateAddress" : "AddressService.addAddress",
                        describe(form), crash));
            }
        }

        Files.createDirectories(OUT_DIR);
        Files.writeString(OUT_DIR.resolve("crashes.json"),
                buildCrashReport(), StandardCharsets.UTF_8);
        if (!crashes.isEmpty()) {
            throw new AssertionError("模糊测试发现 " + crashes.size()
                    + " 个崩溃输入，详见 " + OUT_DIR.resolve("crashes.json").toAbsolutePath());
        }
    }

    private static Long pickLong(Random rnd, Long[] seeds) {
        if (rnd.nextInt(4) != 0) {
            return seeds[rnd.nextInt(seeds.length)];
        }
        return switch (rnd.nextInt(3)) {
            case 0 -> Long.MIN_VALUE;
            case 1 -> Long.MAX_VALUE;
            default -> rnd.nextLong();
        };
    }

    private static Integer pickInt(Random rnd, Integer[] seeds) {
        if (rnd.nextInt(4) != 0) {
            return seeds[rnd.nextInt(seeds.length)];
        }
        return rnd.nextInt();
    }

    private static String describe(OrderForm form) {
        if (form == null) {
            return "OrderForm=null";
        }
        StringBuilder sb = new StringBuilder("{\"addressId\":").append(form.getAddressId()).append(",\"items\":");
        if (form.getItems() == null) {
            sb.append("null");
        } else {
            sb.append("[");
            for (int i = 0; i < form.getItems().size(); i++) {
                OrderForm.Item it = form.getItems().get(i);
                if (i > 0) {
                    sb.append(",");
                }
                sb.append("{\"productId\":").append(it == null ? null : it.getProductId())
                        .append(",\"quantity\":").append(it == null ? null : it.getQuantity()).append("}");
            }
            sb.append("]");
        }
        return sb.append("}").toString();
    }

    private static String describe(AddressForm form) {
        if (form == null) {
            return "AddressForm=null";
        }
        return "{\"receiverName\":\"" + escape(form.getReceiverName())
                + "\",\"receiverPhone\":\"" + escape(form.getReceiverPhone())
                + "\",\"receiverAddress\":\"" + escape(form.getReceiverAddress()) + "\"}";
    }

    private static String escape(String s) {
        if (s == null) {
            return "null";
        }
        String v = s.length() > 80 ? s.substring(0, 80) + "...(" + s.length() + " chars)" : s;
        return v.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String crashRecord(String target, String input, Throwable crash) {
        StackTraceElement[] st = crash.getStackTrace();
        StringBuilder sb = new StringBuilder();
        sb.append("{\"target\":\"").append(target).append("\",\"input\":\"")
                .append(escape(input)).append("\",\"exception\":\"")
                .append(crash.getClass().getName()).append("\",\"message\":\"")
                .append(escape(String.valueOf(crash.getMessage()))).append("\",\"stack\":[");
        int limit = Math.min(st.length, 6);
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(escape(String.valueOf(st[i]))).append("\"");
        }
        return sb.append("]}").toString();
    }

    private String buildCrashReport() {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < crashes.size(); i++) {
            if (i > 0) {
                sb.append(",\n");
            }
            sb.append("  ").append(crashes.get(i));
        }
        return sb.append("\n]\n").toString();
    }
}
