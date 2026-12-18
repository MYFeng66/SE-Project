package com.se.project.resaleplatform.integration;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.se.project.resaleplatform.dto.form.AddressForm;
import com.se.project.resaleplatform.dto.form.OrderForm;
import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.dto.form.ProfileForm;
import com.se.project.resaleplatform.dto.query.ReviewQuery;
import com.se.project.resaleplatform.dto.vo.UserAddressVo;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.IAddressService;
import com.se.project.resaleplatform.service.ICartService;
import com.se.project.resaleplatform.service.IOrderService;
import com.se.project.resaleplatform.service.IProductService;
import com.se.project.resaleplatform.service.IReservationService;
import com.se.project.resaleplatform.service.IReviewService;
import com.se.project.resaleplatform.service.IUserService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.ReservationStatus;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 集成测试：基于真实 MySQL 事务回滚，串联用户/地址/商品/收藏/购物车/预约/订单/评价 7 个模块。
 */
@SpringBootTest
@Transactional
class ResalePlatformIntegrationTest {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private IUserService userService;
    @Autowired
    private IAddressService addressService;
    @Autowired
    private IProductService productService;
    @Autowired
    private ICartService cartService;
    @Autowired
    private IReservationService reservationService;
    @Autowired
    private IOrderService orderService;
    @Autowired
    private IReviewService reviewService;

    @AfterEach
    void tearDown() {
        UserHolder.remove();
    }

    private User createUser(String nickname, String role, String suffix) {
        User user = new User();
        user.setPhone("139" + suffix);
        user.setPasswordHash("test-hash");
        user.setNickname(nickname);
        user.setRole(role);
        user.setAccountStatus("NORMAL");
        userMapper.insert(user);
        assertNotNull(user.getId());
        return user;
    }

    @Test
    @DisplayName("端到端交易主流程：跨 7 个模块集成验证")
    void fullTradeFlow_shouldSpanSevenModules() {
        String suffix = String.format("%08d", System.nanoTime() % 100_000_000L);
        User seller = createUser("集成测试卖家", Role.USER, suffix);
        User buyer = createUser("集成测试买家", Role.USER, String.format("%08d", (Long.parseLong(suffix) + 1) % 100_000_000L));
        User admin = createUser("集成测试管理员", Role.ADMIN, String.format("%08d", (Long.parseLong(suffix) + 2) % 100_000_000L));
        Long sellerId = seller.getId();
        Long buyerId = buyer.getId();
        Long adminId = admin.getId();

        // ===== 1. 用户模块：买家修改个人资料并读取 =====
        UserHolder.set(buyerId, Role.USER, "test-token");
        userService.updateProfile(new ProfileForm("买家新昵称", "/images/avatar/buyer.png"));
        Map<String, Object> profile = userService.getProfile();
        assertEquals("买家新昵称", profile.get("nickname"));
        assertEquals("/images/avatar/buyer.png", profile.get("avatarUrl"));

        // ===== 2. 地址模块：新增、修改、设默认、归属与字段正确 =====
        AddressForm form1 = new AddressForm();
        form1.setReceiverName("买家甲");
        form1.setReceiverPhone("13800001111");
        form1.setReceiverAddress("一号宿舍楼 101");
        addressService.addAddress(form1);
        AddressForm form2 = new AddressForm();
        form2.setReceiverName("买家乙");
        form2.setReceiverPhone("13800002222");
        form2.setReceiverAddress("二号宿舍楼 202");
        addressService.addAddress(form2);

        List<UserAddressVo> addresses = addressService.getAddresses();
        assertEquals(2, addresses.size());
        UserAddressVo addr1 = addresses.stream()
                .filter(a -> "买家甲".equals(a.getReceiverName())).findFirst().orElseThrow();
        UserAddressVo addr2 = addresses.stream()
                .filter(a -> "买家乙".equals(a.getReceiverName())).findFirst().orElseThrow();

        AddressForm updated = new AddressForm();
        updated.setReceiverName("买家甲改");
        updated.setReceiverPhone("13800003333");
        updated.setReceiverAddress("三号宿舍楼 303");
        addressService.updateAddress(addr1.getAddressId(), updated);
        addressService.setDefaultAddress(addr2.getAddressId());

        List<UserAddressVo> afterUpdate = addressService.getAddresses();
        UserAddressVo addr1After = afterUpdate.stream()
                .filter(a -> a.getAddressId().equals(addr1.getAddressId())).findFirst().orElseThrow();
        UserAddressVo addr2After = afterUpdate.stream()
                .filter(a -> a.getAddressId().equals(addr2.getAddressId())).findFirst().orElseThrow();
        assertEquals("三号宿舍楼 303", addr1After.getReceiverAddress());
        assertEquals("买家甲改", addr1After.getReceiverName());
        assertFalse(Boolean.TRUE.equals(addr1After.getIsDefault()));
        assertTrue(Boolean.TRUE.equals(addr2After.getIsDefault()));

        // ===== 3. 商品模块：创建草稿 -> 提交审核 -> 管理员审核通过 =====
        UserHolder.set(sellerId, Role.USER, "seller-token");
        ProductForm productForm = new ProductForm();
        productForm.setTitle("集成测试二手教材");
        productForm.setDescription("九成新，含笔记");
        productForm.setPrice(new BigDecimal("25.50"));
        productForm.setCategory("TEXTBOOK");
        productForm.setImages(List.of("img1.jpg", "img2.jpg"));
        Map<String, Object> created = productService.createProduct(productForm);
        Long productId = (Long) created.get("productId");
        assertEquals(ProductStatus.DRAFT, created.get("status"));

        assertEquals(ProductStatus.PENDING, productService.submit(productId).get("status"));

        UserHolder.set(adminId, Role.ADMIN, "admin-token");
        assertEquals(ProductStatus.PUBLISHED, productService.approve(productId).get("status"));

        UserHolder.set(buyerId, Role.USER, "buyer-token");
        Map<String, Object> detail = productService.getProductDetail(productId);
        assertEquals("img1.jpg", detail.get("cover"));
        assertEquals(2, ((List<?>) detail.get("images")).size());
        assertEquals(Boolean.TRUE, detail.get("canBeReserved"));
        assertEquals(1, detail.get("viewCount"));
        List<Map<String, Object>> sellerProducts = productService.listSellerProducts(sellerId);
        assertTrue(sellerProducts.stream().anyMatch(p -> productId.equals(p.get("id"))));

        // ===== 4. 收藏模块：切换收藏并查询收藏列表 =====
        productService.toggleFavorite(productId);
        List<Map<String, Object>> favorites = productService.listFavoriteProducts();
        assertTrue(favorites.stream().anyMatch(f -> productId.equals(f.get("productId"))));

        // ===== 5. 购物车模块：加入购物车并修改数量 =====
        cartService.addCartItem(productId, 1);
        List<Map<String, Object>> cart = cartService.listCartItems();
        Map<String, Object> cartItem = cart.stream()
                .filter(c -> productId.equals(c.get("productId"))).findFirst().orElseThrow();
        Long cartId = (Long) cartItem.get("cartId");
        cartService.updateQuantity(cartId, 3);
        Map<String, Object> cartItemAfter = cartService.listCartItems().stream()
                .filter(c -> productId.equals(c.get("productId"))).findFirst().orElseThrow();
        assertEquals(3, cartItemAfter.get("quantity"));

        // ===== 6. 预约模块：买家预约 -> 卖家确认生成待付款订单 =====
        Map<String, Object> reservation = reservationService.createReservation(productId);
        Long reservationId = (Long) reservation.get("reservationId");
        assertEquals(ReservationStatus.WAITING, reservation.get("status"));

        UserHolder.set(sellerId, Role.USER, "seller-token");
        Map<String, Object> confirm = reservationService.confirm(reservationId);
        String orderNo = (String) confirm.get("orderNo");
        assertNotNull(orderNo);
        assertEquals(ReservationStatus.CONFIRMED, confirm.get("reservationStatus"));
        Product productAfterConfirm = productService.getById(productId);
        assertEquals(ProductStatus.SOLD_OUT, productAfterConfirm.getStatus());

        // ===== 7. 订单模块：支付 -> 发货 -> 确认收货 -> 查看详情 =====
        UserHolder.set(buyerId, Role.USER, "buyer-token");
        assertEquals(OrderStatus.PAID, orderService.pay(orderNo, "SUCCESS", "req-" + suffix).get("status"));

        UserHolder.set(sellerId, Role.USER, "seller-token");
        assertEquals(OrderStatus.SHIPPED, orderService.ship(orderNo).get("status"));

        UserHolder.set(buyerId, Role.USER, "buyer-token");
        assertEquals(OrderStatus.FINISHED, orderService.receive(orderNo).get("status"));
        Map<String, Object> orderDetail = orderService.detail(orderNo);
        assertEquals("集成测试二手教材", orderDetail.get("title"));
        assertEquals("买家新昵称", orderDetail.get("receiverName"));
        assertEquals(1, ((List<?>) orderDetail.get("items")).size());

        // ===== 8. 评价模块：买家评价 -> 追评 -> 卖家回复 -> 分页查询 =====
        Map<String, Object> review = reviewService.createReview(orderNo, (byte) 5, "书很新，交易顺利", "r1.jpg");
        Long reviewId = (Long) review.get("reviewId");
        reviewService.appendReview(reviewId, "补充：卖家发货很快");
        UserHolder.set(sellerId, Role.USER, "seller-token");
        Map<String, Object> reply = reviewService.replyReview(reviewId, "感谢支持");
        assertNotNull(reply.get("replyId"));

        ReviewQuery query = new ReviewQuery();
        query.setSellerId(sellerId);
        query.setPage(1);
        query.setSize(10);
        IPage<Map<String, Object>> page = reviewService.pageReviews(query);
        Map<String, Object> reviewView = page.getRecords().stream()
                .filter(r -> reviewId.equals(r.get("reviewId"))).findFirst().orElseThrow();
        assertEquals("书很新，交易顺利", reviewView.get("content"));
        assertEquals("补充：卖家发货很快", reviewView.get("appendContent"));
        List<?> replies = (List<?>) reviewView.get("replies");
        assertEquals(1, replies.size());
    }

    @Test
    @DisplayName("模糊测试崩溃输入回归：非法地址与不完整表单抛出业务异常")
    void fuzzCrashInputs_shouldBeRejectedWithBusinessException() {
        String suffix = String.format("%08d", System.nanoTime() % 100_000_000L);
        User seller = createUser("回归卖家", Role.USER, suffix);
        User buyer = createUser("回归买家", Role.USER, String.format("%08d", (Long.parseLong(suffix) + 1) % 100_000_000L));
        Long sellerId = seller.getId();
        Long buyerId = buyer.getId();

        AddressForm sellerForm = new AddressForm();
        sellerForm.setReceiverName("卖家");
        sellerForm.setReceiverPhone("13800000001");
        sellerForm.setReceiverAddress("卖家地址");
        UserHolder.set(sellerId, Role.USER, "seller-token");
        addressService.addAddress(sellerForm);
        Long sellerAddressId = addressService.getAddresses().get(0).getAddressId();

        UserHolder.set(buyerId, Role.USER, "buyer-token");
        AddressForm buyerForm = new AddressForm();
        buyerForm.setReceiverName("买家");
        buyerForm.setReceiverPhone("13800000002");
        buyerForm.setReceiverAddress("买家地址");
        addressService.addAddress(buyerForm);
        Long buyerAddressId = addressService.getAddresses().get(0).getAddressId();

        // 崩溃输入 1：OrderService.create addressId 为 null / 不存在 / 属于他人
        OrderForm.Item item = new OrderForm.Item();
        item.setProductId(null);
        item.setQuantity(1);
        for (Long badAddressId : new Long[]{null, 999_999_999L, sellerAddressId}) {
            OrderForm orderForm = new OrderForm();
            orderForm.setAddressId(badAddressId);
            orderForm.setItems(List.of(item));
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> orderService.create(orderForm));
            assertEquals("收货地址不存在", ex.getMessage());
        }

        // 崩溃输入 2：AddressService 表单为 null / 空字段 / 超长字段
        assertThrows(BusinessException.class, () -> addressService.addAddress(null));
        AddressForm blankForm = new AddressForm();
        blankForm.setReceiverName(" ");
        blankForm.setReceiverPhone("13800000002");
        blankForm.setReceiverAddress("买家地址");
        BusinessException blankEx = assertThrows(BusinessException.class,
                () -> addressService.addAddress(blankForm));
        assertEquals("收货地址不完整", blankEx.getMessage());

        AddressForm longForm = new AddressForm();
        longForm.setReceiverName("a".repeat(300));
        longForm.setReceiverPhone("13800000002");
        longForm.setReceiverAddress("买家地址");
        BusinessException longEx = assertThrows(BusinessException.class,
                () -> addressService.addAddress(longForm));
        assertEquals("收货地址内容过长", longEx.getMessage());

        assertThrows(BusinessException.class, () -> addressService.updateAddress(buyerAddressId, null));
        BusinessException updateLongEx = assertThrows(BusinessException.class,
                () -> addressService.updateAddress(buyerAddressId, longForm));
        assertEquals("收货地址内容过长", updateLongEx.getMessage());
        UserAddressVo buyerAfter = addressService.getAddresses().get(0);
        assertEquals("买家", buyerAfter.getReceiverName());
    }
}
