package com.hkd.notify.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.hkd.notify.entity.MessageTemplate;
import com.hkd.notify.mapper.MessageTemplateMapper;
import com.hkd.notify.model.MessageContent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Message Template Service
 *
 * Features:
 * - Multi-language support
 * - Template caching (Caffeine)
 * - Variable substitution (${variable})
 *
 * @author HKD Team
 */
@Service
@Slf4j
public class MessageTemplateService {

    @Autowired
    private MessageTemplateMapper templateMapper;

    // Local cache for templates
    private final Cache<String, MessageTemplate> templateCache = Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .build();

    /**
     * Render template with parameters
     *
     * @param templateId Template ID
     * @param language   Language code
     * @param params     Template parameters
     * @return Rendered content
     */
    public MessageContent render(String templateId, String language, Map<String, Object> params) {
        // Get template from cache or database
        String cacheKey = templateId + ":" + language;
        MessageTemplate template = templateCache.get(cacheKey, key -> loadTemplate(templateId, language));

        if (template == null) {
            log.error("模板不存在: templateId={}, language={}", templateId, language);
            throw new RuntimeException("模板不存在: " + templateId);
        }

        // Render subject and content
        String subject = renderString(template.getSubject(), params);
        String content = renderString(template.getContent(), params);

        log.debug("模板渲染完成: templateId={}, language={}", templateId, language);

        return MessageContent.builder()
                .subject(subject)
                .content(content)
                .build();
    }

    /**
     * Load template from database
     */
    private MessageTemplate loadTemplate(String templateId, String language) {
        log.debug("从数据库加载模板: templateId={}, language={}", templateId, language);

        MessageTemplate template = templateMapper.findByTemplateIdAndLanguage(templateId, language);

        // Fallback to default language if not found
        if (template == null && !"zh-CN".equals(language)) {
            log.warn("未找到{}语言的模板，回退到中文: templateId={}", language, templateId);
            template = templateMapper.findByTemplateIdAndLanguage(templateId, "zh-CN");
        }

        return template;
    }

    /**
     * Render string with variable substitution
     *
     * Supports: ${variable} format
     * Example: "Hello ${username}" with params={username: "John"} -> "Hello John"
     */
    private String renderString(String template, Map<String, Object> params) {
        if (!StringUtils.hasText(template)) {
            return "";
        }

        if (params == null || params.isEmpty()) {
            return template;
        }

        String result = template;

        // Replace ${variable} with actual values
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String placeholder = "${" + entry.getKey() + "}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }

        return result;
    }

    /**
     * Clear template cache (for admin operations)
     */
    public void clearCache() {
        templateCache.invalidateAll();
        log.info("模板缓存已清空");
    }

    /**
     * Clear specific template cache
     */
    public void clearCache(String templateId, String language) {
        String cacheKey = templateId + ":" + language;
        templateCache.invalidate(cacheKey);
        log.info("模板缓存已清除: {}", cacheKey);
    }
}
