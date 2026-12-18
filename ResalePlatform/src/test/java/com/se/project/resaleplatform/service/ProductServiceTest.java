package com.se.project.resaleplatform.service;

import com.se.project.resaleplatform.dto.form.ProductForm;
import com.se.project.resaleplatform.entity.AuditRecord;
import com.se.project.resaleplatform.entity.Favorite;
import com.se.project.resaleplatform.entity.OrderInfo;
import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.entity.ProductImage;
import com.se.project.resaleplatform.entity.ProductStatusChange;
import com.se.project.resaleplatform.entity.Reservation;
import com.se.project.resaleplatform.entity.User;
import com.se.project.resaleplatform.exception.BusinessException;
import com.se.project.resaleplatform.mapper.AuditRecordMapper;
import com.se.project.resaleplatform.mapper.FavoriteMapper;
import com.se.project.resaleplatform.mapper.OrderInfoMapper;
import com.se.project.resaleplatform.mapper.ProductImageMapper;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.mapper.ProductStatusChangeMapper;
import com.se.project.resaleplatform.mapper.ReservationMapper;
import com.se.project.resaleplatform.mapper.UserMapper;
import com.se.project.resaleplatform.service.impl.ProductService;
import com.se.project.resaleplatform.utils.OrderStatus;
import com.se.project.resaleplatform.utils.ProductStatus;
import com.se.project.resaleplatform.utils.ReservationStatus;
import com.se.project.resaleplatform.utils.Role;
import com.se.project.resaleplatform.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductService 商品状态流转子功能单元测试（Mockito 隔离持久层）。
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductMapper productMapper;
    @Mock
    private ProductImageMapper imageMapper;
    @Mock
    private ProductStatusChangeMapper changeMapper;
    @Mock
    private AuditRecordMapper auditMapper;
    @Mock
    private ReservationMapper reservationMapper;
    @Mock
    private OrderInfoMapper orderMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private FavoriteMapper favoriteMapper;

    private ProductService productService;

    private static final Long SELLER_ID = 2L;
    private static final Long OTHER_USER_ID = 3L;
    private static final Long ADMIN_ID = 5L;
    private static final Long PRODUCT_ID = 100L;

    @BeforeEach
    void setUp() {
        productService = new ProductService(imageMapper, changeMapper, auditMapper,
                reservationMapper, orderMapper, userMapper, favoriteMapper);
        ReflectionTestUtils.setField(productService, "baseMapper", productMapper);
    }

    @AfterEach
    void tearDown() {
        UserHolder.remove();
    }

    private Product product(String status, Long sellerId) {
        Product p = new Product();
        p.setId(PRODUCT_ID);
        p.setSellerId(sellerId);
        p.setTitle("二手教材");
        p.setDescription("九成新");
        p.setPrice(new BigDecimal("19.90"));
        p.setCategory("TEXTBOOK");
        p.setStatus(status);
        p.setDeleted(false);
        return p;
    }

    private ProductForm validForm() {
        ProductForm form = new ProductForm();
        form.setTitle("二手教材");
        form.setDescription("九成新");
        form.setPrice(new BigDecimal("19.90"));
        form.setCategory("TEXTBOOK");
        form.setImages(List.of("a.jpg", "b.jpg"));
        return form;
    }

    // ==================== submit ====================

    @Test
    @DisplayName("submit：草稿 -> 待审核，写入状态变更日志")
    void submit_draft_shouldBecomePending() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.submit(PRODUCT_ID);

        assertEquals(ProductStatus.PENDING, result.get("status"));
        assertEquals(ProductStatus.PENDING, p.getStatus());
        assertNotNull(p.getSubmitTime());
        assertNull(p.getRejectReason());
        verify(productMapper).updateById(p);
        ArgumentCaptor<ProductStatusChange> captor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(captor.capture());
        assertEquals(ProductStatus.DRAFT, captor.getValue().getFromStatus());
        assertEquals(ProductStatus.PENDING, captor.getValue().getToStatus());
        assertEquals(SELLER_ID, captor.getValue().getOperatorId());
    }

    @Test
    @DisplayName("submit：非草稿状态抛出业务异常")
    void submit_nonDraft_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.submit(PRODUCT_ID));
        assertEquals("只有草稿可以提交审核", ex.getMessage());
        verify(productMapper, never()).updateById(any(Product.class));
    }

    @Test
    @DisplayName("submit：非卖家本人操作抛出业务异常")
    void submit_notOwner_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.submit(PRODUCT_ID));
        assertEquals("只能操作自己发布的内容", ex.getMessage());
    }

    @Test
    @DisplayName("submit：商品不存在抛出业务异常")
    void submit_productNotFound_shouldThrow() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.submit(PRODUCT_ID));
        assertEquals("商品不存在", ex.getMessage());
    }

    // ==================== soldOut ====================

    @Test
    @DisplayName("soldOut：已发布 -> 售罄，并关闭在途预约")
    void soldOut_published_shouldCloseReservations() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        Reservation waiting = new Reservation();
        waiting.setId(1L);
        waiting.setStatus(ReservationStatus.WAITING);
        waiting.setActiveFlag((byte) 1);
        Reservation confirmed = new Reservation();
        confirmed.setId(2L);
        confirmed.setStatus(ReservationStatus.CONFIRMED);
        confirmed.setActiveFlag((byte) 1);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(reservationMapper.selectList(any())).thenReturn(Arrays.asList(waiting, confirmed));

        Map<String, Object> result = productService.soldOut(PRODUCT_ID);

        assertEquals(ProductStatus.SOLD_OUT, result.get("status"));
        assertEquals(ProductStatus.SOLD_OUT, p.getStatus());
        assertEquals(ReservationStatus.CLOSED, waiting.getStatus());
        assertEquals("卖家标记售罄", waiting.getCloseReason());
        assertNull(waiting.getActiveFlag());
        assertEquals(ReservationStatus.CLOSED, confirmed.getStatus());
        verify(reservationMapper, times(2)).updateById(any(Reservation.class));
    }

    @Test
    @DisplayName("soldOut：非已发布状态抛出业务异常")
    void soldOut_notPublished_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.soldOut(PRODUCT_ID));
        assertEquals("只有已发布的商品可以标记售罄", ex.getMessage());
    }

    @Test
    @DisplayName("soldOut：非卖家本人操作抛出业务异常")
    void soldOut_notOwner_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.soldOut(PRODUCT_ID));
        assertEquals("只能操作自己发布的内容", ex.getMessage());
    }

    // ==================== offline ====================

    @Test
    @DisplayName("offline：卖家下架商品，关闭预约并取消待付款订单")
    void offline_bySeller_shouldCloseReservationsAndCancelUnpaidOrders() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setStatus(ReservationStatus.WAITING);
        reservation.setActiveFlag((byte) 1);
        OrderInfo unpaid = new OrderInfo();
        unpaid.setId(9L);
        unpaid.setStatus(OrderStatus.UNPAID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(reservationMapper.selectList(any())).thenReturn(List.of(reservation));
        when(orderMapper.selectList(any())).thenReturn(List.of(unpaid));

        Map<String, Object> result = productService.offline(PRODUCT_ID);

        assertEquals(ProductStatus.OFFLINE, result.get("status"));
        assertEquals(1, result.get("cancelledReservations"));
        assertEquals(1, result.get("cancelledOrders"));
        assertEquals(ReservationStatus.CLOSED, reservation.getStatus());
        assertEquals("商品已下架", reservation.getCloseReason());
        assertNull(reservation.getActiveFlag());
        assertEquals(OrderStatus.CANCELLED, unpaid.getStatus());
        assertEquals("商品已下架", unpaid.getCancelReason());
        assertNotNull(unpaid.getCancelTime());
    }

    @Test
    @DisplayName("offline：管理员可以下架他人商品")
    void offline_byAdmin_shouldSucceed() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(reservationMapper.selectList(any())).thenReturn(List.of());
        when(orderMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> result = productService.offline(PRODUCT_ID);

        assertEquals(ProductStatus.OFFLINE, result.get("status"));
        assertEquals(0, result.get("cancelledReservations"));
        assertEquals(0, result.get("cancelledOrders"));
        verify(productMapper).updateById(p);
        verify(changeMapper).insert(any(ProductStatusChange.class));
    }

    @Test
    @DisplayName("offline：草稿/待审核等未上架状态不允许下架")
    void offline_draft_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.offline(PRODUCT_ID));
        assertEquals("只有已发布或已售罄的商品可以下架", ex.getMessage());
        verify(productMapper, never()).updateById(any(Product.class));
    }

    @Test
    @DisplayName("offline：已售罄商品允许下架")
    void offline_soldOut_shouldSucceed() {
        Product p = product(ProductStatus.SOLD_OUT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(reservationMapper.selectList(any())).thenReturn(List.of());
        when(orderMapper.selectList(any())).thenReturn(List.of());

        Map<String, Object> result = productService.offline(PRODUCT_ID);

        assertEquals(ProductStatus.OFFLINE, result.get("status"));
    }

    @Test
    @DisplayName("offline：普通用户下架他人商品抛出业务异常")
    void offline_notOwner_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.offline(PRODUCT_ID));
        assertEquals("只能操作自己发布的内容", ex.getMessage());
    }

    @Test
    @DisplayName("offline：未登录（无角色）抛出请先登录")
    void offline_withoutLogin_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.offline(PRODUCT_ID));
        assertEquals("请先登录", ex.getMessage());
    }

    // ==================== reOnline ====================

    @Test
    @DisplayName("reOnline：已下架 -> 待审核")
    void reOnline_offline_shouldBecomePending() {
        Product p = product(ProductStatus.OFFLINE, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.reOnline(PRODUCT_ID);

        assertEquals(ProductStatus.PENDING, result.get("status"));
        assertNotNull(p.getSubmitTime());
        ArgumentCaptor<ProductStatusChange> captor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(captor.capture());
        assertEquals(ProductStatus.OFFLINE, captor.getValue().getFromStatus());
        assertEquals(ProductStatus.PENDING, captor.getValue().getToStatus());
    }

    @Test
    @DisplayName("reOnline：已售罄 -> 待审核")
    void reOnline_soldOut_shouldBecomePending() {
        Product p = product(ProductStatus.SOLD_OUT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.reOnline(PRODUCT_ID);

        assertEquals(ProductStatus.PENDING, result.get("status"));
        verify(productMapper).updateById(p);
    }

    @Test
    @DisplayName("reOnline：草稿状态不允许重新上架")
    void reOnline_draft_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.reOnline(PRODUCT_ID));
        assertEquals("只有已下架或已售罄的商品可以重新上架", ex.getMessage());
    }

    // ==================== approve / reject ====================

    @Test
    @DisplayName("approve：待审核 -> 已发布，写入审核通过与状态变更记录")
    void approve_pending_shouldPublish() {
        Product p = product(ProductStatus.PENDING, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.approve(PRODUCT_ID);

        assertEquals(ProductStatus.PUBLISHED, result.get("status"));
        assertNotNull(p.getPublishTime());
        assertNull(p.getRejectReason());
        ArgumentCaptor<AuditRecord> auditCaptor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditMapper).insert(auditCaptor.capture());
        assertEquals("APPROVED", auditCaptor.getValue().getResult());
        assertEquals(ADMIN_ID, auditCaptor.getValue().getAdminId());
        assertNull(auditCaptor.getValue().getReason());
    }

    @Test
    @DisplayName("approve：非待审核状态抛出业务异常")
    void approve_notPending_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.approve(PRODUCT_ID));
        assertEquals("只有待审核的商品可以审核通过", ex.getMessage());
    }

    @Test
    @DisplayName("reject：待审核 -> 草稿并记录驳回原因")
    void reject_pending_shouldBackToDraftWithReason() {
        Product p = product(ProductStatus.PENDING, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.reject(PRODUCT_ID, "图片不清晰");

        assertEquals(ProductStatus.DRAFT, result.get("status"));
        assertEquals("图片不清晰", p.getRejectReason());
        ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditMapper).insert(captor.capture());
        assertEquals("REJECTED", captor.getValue().getResult());
        assertEquals("图片不清晰", captor.getValue().getReason());
    }

    @Test
    @DisplayName("reject：驳回原因为空抛出业务异常")
    void reject_blankReason_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.reject(PRODUCT_ID, "   "));
        assertEquals("驳回必须填写原因", ex.getMessage());
        verify(productMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("reject：非待审核状态抛出业务异常")
    void reject_notPending_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.reject(PRODUCT_ID, "不符合规范"));
        assertEquals("只有待审核的商品可以驳回", ex.getMessage());
    }

    // ==================== create / update / remove ====================

    @Test
    @DisplayName("createProduct：合法表单创建草稿并跳过空图片 URL")
    void createProduct_validForm_shouldSaveDraftAndImages() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.insert(any(Product.class))).thenAnswer(invocation -> {
            Product p = invocation.getArgument(0);
            p.setId(PRODUCT_ID);
            return 1;
        });
        ProductForm form = validForm();
        form.setImages(Arrays.asList("a.jpg", "", "b.jpg"));

        Map<String, Object> result = productService.createProduct(form);

        assertEquals(PRODUCT_ID, result.get("productId"));
        assertEquals(ProductStatus.DRAFT, result.get("status"));
        ArgumentCaptor<ProductImage> imageCaptor = ArgumentCaptor.forClass(ProductImage.class);
        verify(imageMapper, times(2)).insert(imageCaptor.capture());
        assertEquals("a.jpg", imageCaptor.getAllValues().get(0).getUrl());
        assertEquals(0, imageCaptor.getAllValues().get(0).getSortNo());
        assertEquals("b.jpg", imageCaptor.getAllValues().get(1).getUrl());
        assertEquals(1, imageCaptor.getAllValues().get(1).getSortNo());
        ArgumentCaptor<ProductStatusChange> changeCaptor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(changeCaptor.capture());
        assertNull(changeCaptor.getValue().getFromStatus());
        assertEquals(ProductStatus.DRAFT, changeCaptor.getValue().getToStatus());
    }

    @Test
    @DisplayName("createProduct：价格不大于 0 抛出业务异常")
    void createProduct_invalidPrice_shouldThrow() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        ProductForm form = validForm();
        form.setPrice(BigDecimal.ZERO);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.createProduct(form));
        assertEquals("价格必须大于 0", ex.getMessage());
    }

    @Test
    @DisplayName("createProduct：标题为空抛出业务异常")
    void createProduct_blankTitle_shouldThrow() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        ProductForm form = validForm();
        form.setTitle(" ");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.createProduct(form));
        assertEquals("商品标题不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("createProduct：表单为 null 抛出业务异常")
    void createProduct_nullForm_shouldThrow() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.createProduct(null));
        assertEquals("商品标题不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("createProduct：图片超过 9 张抛出业务异常")
    void createProduct_tooManyImages_shouldThrow() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        ProductForm form = validForm();
        form.setImages(Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.createProduct(form));
        assertEquals("商品图片最多 9 张", ex.getMessage());
    }

    @Test
    @DisplayName("updateProduct：已发布商品修改后回到待审核并重建图片")
    void updateProduct_published_shouldBackToPendingAndRebuildImages() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        ProductForm form = validForm();
        form.setTitle("新标题");

        Map<String, Object> result = productService.updateProduct(PRODUCT_ID, form);

        assertEquals(ProductStatus.PENDING, result.get("status"));
        assertEquals("新标题", p.getTitle());
        assertNotNull(p.getSubmitTime());
        verify(imageMapper).delete(any());
        verify(imageMapper, times(2)).insert(any(ProductImage.class));
        ArgumentCaptor<ProductStatusChange> captor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(captor.capture());
        assertEquals(ProductStatus.PUBLISHED, captor.getValue().getFromStatus());
        assertEquals(ProductStatus.PENDING, captor.getValue().getToStatus());
    }

    @Test
    @DisplayName("updateProduct：非卖家且非管理员抛出业务异常")
    void updateProduct_notOwner_shouldThrow() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.updateProduct(PRODUCT_ID, validForm()));
        assertEquals("只能操作自己发布的内容", ex.getMessage());
    }

    @Test
    @DisplayName("updateProduct：管理员可以修改他人商品")
    void updateProduct_byAdmin_shouldSucceed() {
        Product p = product(ProductStatus.DRAFT, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        Map<String, Object> result = productService.updateProduct(PRODUCT_ID, validForm());

        assertEquals(ProductStatus.DRAFT, result.get("status"));
        verify(productMapper).updateById(p);
    }

    @Test
    @DisplayName("removeProduct：卖家删除商品置为已删除")
    void removeProduct_bySeller_shouldMarkDeleted() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        productService.removeProduct(PRODUCT_ID);

        assertTrue(p.getDeleted());
        assertEquals(ProductStatus.DELETED, p.getStatus());
        ArgumentCaptor<ProductStatusChange> captor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(captor.capture());
        assertEquals("卖家删除", captor.getValue().getRemark());
    }

    @Test
    @DisplayName("removeProduct：删除时关闭在途预约并取消待付款订单")
    void removeProduct_shouldCloseReservationsAndCancelUnpaidOrders() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        Reservation waiting = new Reservation();
        waiting.setId(1L);
        waiting.setStatus(ReservationStatus.WAITING);
        waiting.setActiveFlag((byte) 1);
        OrderInfo unpaid = new OrderInfo();
        unpaid.setId(9L);
        unpaid.setStatus(OrderStatus.UNPAID);
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(reservationMapper.selectList(any())).thenReturn(List.of(waiting));
        when(orderMapper.selectList(any())).thenReturn(List.of(unpaid));

        productService.removeProduct(PRODUCT_ID);

        assertEquals(ReservationStatus.CLOSED, waiting.getStatus());
        assertEquals("商品已删除", waiting.getCloseReason());
        assertNull(waiting.getActiveFlag());
        assertEquals(OrderStatus.CANCELLED, unpaid.getStatus());
        assertEquals("商品已删除", unpaid.getCancelReason());
        verify(reservationMapper).updateById(waiting);
        verify(orderMapper).updateById(unpaid);
    }

    // ==================== toggleFavorite ====================

    @Test
    @DisplayName("toggleFavorite：商品不存在抛出业务异常")
    void toggleFavorite_productMissing_shouldThrow() {
        UserHolder.set(SELLER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.toggleFavorite(PRODUCT_ID));
        assertEquals("商品不存在或已下架", ex.getMessage());
        verify(favoriteMapper, never()).insert(any(Favorite.class));
    }

    @Test
    @DisplayName("toggleFavorite：未收藏则新增收藏")
    void toggleFavorite_notFavorited_shouldInsert() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(favoriteMapper.selectList(any())).thenReturn(List.of());

        productService.toggleFavorite(PRODUCT_ID);

        ArgumentCaptor<Favorite> captor = ArgumentCaptor.forClass(Favorite.class);
        verify(favoriteMapper).insert(captor.capture());
        assertEquals(OTHER_USER_ID, captor.getValue().getUserId());
        assertEquals(PRODUCT_ID, captor.getValue().getProductId());
    }

    @Test
    @DisplayName("toggleFavorite：已收藏则取消收藏")
    void toggleFavorite_favorited_shouldDelete() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        Favorite favorite = new Favorite();
        favorite.setId(1L);
        favorite.setUserId(OTHER_USER_ID);
        favorite.setProductId(PRODUCT_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(favoriteMapper.selectList(any())).thenReturn(List.of(favorite));

        productService.toggleFavorite(PRODUCT_ID);

        verify(favoriteMapper).delete(any());
        verify(favoriteMapper, never()).insert(any(Favorite.class));
    }

    @Test
    @DisplayName("removeProduct：非卖家非管理员抛出业务异常")
    void removeProduct_notOwner_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(OTHER_USER_ID, Role.USER, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.removeProduct(PRODUCT_ID));
        assertEquals("只能操作自己发布的内容", ex.getMessage());
    }

    @Test
    @DisplayName("removeProduct：管理员删除他人商品")
    void removeProduct_byAdmin_shouldMarkDeleted() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        UserHolder.set(ADMIN_ID, Role.ADMIN, "t");
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        productService.removeProduct(PRODUCT_ID);

        assertTrue(p.getDeleted());
        ArgumentCaptor<ProductStatusChange> captor = ArgumentCaptor.forClass(ProductStatusChange.class);
        verify(changeMapper).insert(captor.capture());
        assertEquals("管理员删除", captor.getValue().getRemark());
    }

    // ==================== getProductDetail ====================

    @Test
    @DisplayName("getProductDetail：已删除商品抛出业务异常")
    void getProductDetail_deleted_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        p.setDeleted(true);
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.getProductDetail(PRODUCT_ID));
        assertEquals("商品不存在或已下架", ex.getMessage());
    }

    @Test
    @DisplayName("getProductDetail：浏览量+1，返回卖家与图片信息")
    void getProductDetail_published_shouldIncreaseViewCountAndFillView() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        p.setViewCount(4);
        User seller = new User();
        seller.setId(SELLER_ID);
        seller.setNickname("卖家A");
        seller.setAvatarUrl("avatar.png");
        ProductImage img = new ProductImage();
        img.setProductId(PRODUCT_ID);
        img.setUrl("cover.jpg");
        img.setSortNo(0);
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(userMapper.selectById(SELLER_ID)).thenReturn(seller);
        when(imageMapper.selectList(any())).thenReturn(List.of(img));

        Map<String, Object> detail = productService.getProductDetail(PRODUCT_ID);

        assertEquals(5, p.getViewCount());
        assertEquals("卖家A", detail.get("sellerNickname"));
        assertEquals("cover.jpg", detail.get("cover"));
        assertEquals(List.of("cover.jpg"), detail.get("images"));
        assertEquals(Boolean.TRUE, detail.get("canBeReserved"));
        verify(productMapper).updateById(p);
    }

    @Test
    @DisplayName("getProductDetail：卖家不存在抛出业务异常")
    void getProductDetail_sellerMissing_shouldThrow() {
        Product p = product(ProductStatus.PUBLISHED, SELLER_ID);
        p.setViewCount(0);
        when(productMapper.selectById(PRODUCT_ID)).thenReturn(p);
        when(userMapper.selectById(SELLER_ID)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.getProductDetail(PRODUCT_ID));
        assertEquals("卖家不存在", ex.getMessage());
    }
}
