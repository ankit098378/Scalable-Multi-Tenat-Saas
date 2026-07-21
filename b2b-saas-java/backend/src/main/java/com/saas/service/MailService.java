package com.saas.service;

import com.saas.config.MailProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Email sending. When {@code app.mail.simulate=true} or no SMTP host is configured,
 * invitation links are logged (and returned to the caller) instead of being sent,
 * so the flow is fully testable in dev without an SMTP server.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final MailProperties properties;

    public void sendInvitation(String toEmail, String tenantName, String inviteUrl) {
        if (isSimulated()) {
            log.info("📧 [MAIL-SIMULATE] Invitation to '{}' for tenant '{}': {}", toEmail, tenantName, inviteUrl);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.getFrom());
            message.setTo(toEmail);
            message.setSubject("You're invited to join " + tenantName);
            message.setText("""
                Hello,

                You have been invited to join %s on Acme SaaS.

                Accept your invitation (expires in 7 days):
                %s
                """.formatted(tenantName, inviteUrl));
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender != null) {
                sender.send(message);
            }
        } catch (Exception e) {
            log.warn("Failed to send invitation email to {}: {}", toEmail, e.getMessage());
        }
    }

    public boolean isSimulated() {
        return properties.isSimulate() || mailSenderProvider.getIfAvailable() == null;
    }
}
