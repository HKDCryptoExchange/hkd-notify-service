package com.hkd.notify.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hkd.notify.entity.MessageTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * Message Template Mapper
 *
 * @author HKD Team
 */
@Mapper
public interface MessageTemplateMapper extends BaseMapper<MessageTemplate> {

    /**
     * Find template by ID and language
     */
    @Select("SELECT * FROM message_templates " +
            "WHERE template_id = #{templateId} " +
            "AND language = #{language} " +
            "AND status = 'ACTIVE' " +
            "LIMIT 1")
    MessageTemplate findByTemplateIdAndLanguage(
            @Param("templateId") String templateId,
            @Param("language") String language
    );
}
