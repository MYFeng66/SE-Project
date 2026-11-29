package com.se.project.resaleplatform.service.impl;

import com.se.project.resaleplatform.entity.Product;
import com.se.project.resaleplatform.mapper.ProductMapper;
import com.se.project.resaleplatform.service.ProductService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 商品表 服务实现类
 * </p>
 *
 * @author baomidou
 * @since 2026-11-29
 */
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

}
