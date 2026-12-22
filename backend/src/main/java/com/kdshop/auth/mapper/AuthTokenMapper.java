// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.kdshop.auth.entity.AuthToken;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthTokenMapper extends BaseMapper<AuthToken> {
}
