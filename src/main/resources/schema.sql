-- HKD Notification Service Database Schema

-- Message Templates Table
CREATE TABLE IF NOT EXISTS message_templates (
    id BIGSERIAL PRIMARY KEY,
    template_id VARCHAR(100) NOT NULL,
    template_name VARCHAR(200) NOT NULL,
    language VARCHAR(20) NOT NULL DEFAULT 'zh-CN',
    channel VARCHAR(50) NOT NULL,
    subject VARCHAR(500),
    content TEXT NOT NULL,
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_template_id_language UNIQUE (template_id, language)
);

CREATE INDEX idx_template_id ON message_templates(template_id);
CREATE INDEX idx_status ON message_templates(status);

COMMENT ON TABLE message_templates IS 'Message templates for multi-language notifications';
COMMENT ON COLUMN message_templates.template_id IS 'Template ID (e.g., WELCOME_EMAIL, LOGIN_OTP)';
COMMENT ON COLUMN message_templates.language IS 'Language code (zh-CN, en-US)';
COMMENT ON COLUMN message_templates.channel IS 'Notification channel (EMAIL, SMS, PUSH, WEBSOCKET, INAPP)';
COMMENT ON COLUMN message_templates.subject IS 'Email subject (for email channel)';
COMMENT ON COLUMN message_templates.content IS 'Message content with ${variable} placeholders';

-- Notification Logs Table
CREATE TABLE IF NOT EXISTS notification_logs (
    id BIGSERIAL PRIMARY KEY,
    log_id VARCHAR(50) NOT NULL UNIQUE,
    user_id VARCHAR(50) NOT NULL,
    channel VARCHAR(50) NOT NULL,
    receiver VARCHAR(200) NOT NULL,
    template_id VARCHAR(100),
    subject VARCHAR(500),
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message TEXT,
    retry_count INT NOT NULL DEFAULT 0,
    sent_time TIMESTAMP,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_log_user_id ON notification_logs(user_id);
CREATE INDEX idx_log_status ON notification_logs(status);
CREATE INDEX idx_log_create_time ON notification_logs(create_time);
CREATE INDEX idx_log_channel ON notification_logs(channel);

COMMENT ON TABLE notification_logs IS 'Notification sending logs for audit and debugging';
COMMENT ON COLUMN notification_logs.log_id IS 'Unique log ID (UUID)';
COMMENT ON COLUMN notification_logs.status IS 'Status: PENDING, SUCCESS, FAILED';

-- Insert sample templates
INSERT INTO message_templates (template_id, template_name, language, channel, subject, content, description) VALUES
('WELCOME_EMAIL', 'Welcome Email', 'zh-CN', 'EMAIL', '欢迎加入HKD交易所',
 '<h1>欢迎，${username}！</h1><p>感谢您注册HKD交易所。</p><p>您的用户ID: ${userId}</p>',
 'Welcome email for new users'),

('WELCOME_EMAIL', 'Welcome Email', 'en-US', 'EMAIL', 'Welcome to HKD Exchange',
 '<h1>Welcome, ${username}!</h1><p>Thank you for registering at HKD Exchange.</p><p>Your User ID: ${userId}</p>',
 'Welcome email for new users (English)'),

('LOGIN_OTP', 'Login OTP', 'zh-CN', 'SMS', NULL,
 '您的登录验证码是: ${code}，有效期5分钟。【HKD交易所】',
 'Login OTP for SMS'),

('LOGIN_OTP', 'Login OTP', 'en-US', 'SMS', NULL,
 'Your login verification code is: ${code}, valid for 5 minutes. [HKD Exchange]',
 'Login OTP for SMS (English)'),

('DEPOSIT_SUCCESS', 'Deposit Success', 'zh-CN', 'WEBSOCKET', '充值成功',
 '您的充值已成功到账。金额: ${amount} ${currency}',
 'Deposit success notification'),

('WITHDRAW_SUCCESS', 'Withdraw Success', 'zh-CN', 'EMAIL', '提现成功通知',
 '<h2>提现成功</h2><p>您的提现请求已处理完成。</p><p>金额: ${amount} ${currency}</p><p>地址: ${address}</p>',
 'Withdraw success notification')

ON CONFLICT (template_id, language) DO NOTHING;
