// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.catalog;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.kdshop.catalog.entity.Product;
import com.kdshop.catalog.entity.ProductViewLog;
import com.kdshop.catalog.mapper.ProductMapper;
import com.kdshop.catalog.mapper.ProductViewLogMapper;
import com.kdshop.common.BusinessException;
import com.kdshop.common.ErrorCode;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrowseLogServiceTest {

    @Mock private ProductViewLogMapper viewLogMapper;
    @Mock private ProductMapper productMapper;

    private BrowseLogService service;

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ProductViewLog.class);
        TableInfoHelper.initTableInfo(assistant, Product.class);
    }

    @BeforeEach
    void setUp() {
        service = new BrowseLogService(viewLogMapper, productMapper);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(7L, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsViewForOnSaleProduct() {
        Product product = new Product();
        product.setId(28L);
        product.setStatus("ON");
        when(productMapper.selectById(28L)).thenReturn(product);

        service.record(28L);

        ArgumentCaptor<ProductViewLog> captor = ArgumentCaptor.forClass(ProductViewLog.class);
        verify(viewLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getProductId()).isEqualTo(28L);
        assertThat(captor.getValue().getCreatedAt()).isNotNull();
    }

    @Test
    void rejectsMissingOrOffShelfProduct() {
        when(productMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> service.record(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
        verify(viewLogMapper, never()).insert(org.mockito.ArgumentMatchers.any(ProductViewLog.class));
    }

    @Test
    void anonymousCannotRecord() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> service.record(28L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.UNAUTHENTICATED);
    }
}
