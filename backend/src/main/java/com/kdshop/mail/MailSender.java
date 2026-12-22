// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.mail;

/** 发信抽象：SMTP 与 OutboxOnly 两种实现。 */
public interface MailSender {

    void send(String to, String subject, String html, String text);
}
