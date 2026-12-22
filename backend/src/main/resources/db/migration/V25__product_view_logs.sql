-- V25：顾客浏览日志（课程要求：客户浏览/购买日志记录）
-- 只记录登录用户的浏览；匿名访问不落库。
CREATE TABLE product_view_logs (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED NOT NULL COMMENT '浏览用户',
    product_id  BIGINT UNSIGNED NOT NULL COMMENT '浏览商品',
    created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '浏览时间',
    PRIMARY KEY (id),
    KEY idx_pvl_user_time (user_id, created_at),
    KEY idx_pvl_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='顾客商品浏览日志';
