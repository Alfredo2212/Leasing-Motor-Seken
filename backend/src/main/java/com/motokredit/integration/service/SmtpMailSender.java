package com.motokredit.integration.service;

import com.motokredit.integration.domain.IntegrationSettings;
import com.motokredit.integration.repo.IntegrationSettingsRepository;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Pengirim email memakai pengaturan SMTP di IntegrationSettings (bukan spring.mail.*). */
@Service
public class SmtpMailSender {

  private static final Logger log = LoggerFactory.getLogger(SmtpMailSender.class);

  private final IntegrationSettingsRepository settingsRepository;

  public SmtpMailSender(IntegrationSettingsRepository settingsRepository) {
    this.settingsRepository = settingsRepository;
  }

  public boolean sendHtml(String toEmail, String subject, String htmlBody) {
    if (toEmail == null || toEmail.isBlank()) {
      return false;
    }
    IntegrationSettings s =
        settingsRepository.findById(IntegrationSettings.SINGLETON_ID).orElse(null);
    if (s == null || blank(s.getSmtpHost()) || blank(s.getSmtpFromEmail())) {
      log.warn("SMTP belum dikonfigurasi; email tidak dikirim ke {}", toEmail);
      return false;
    }
    try {
      JavaMailSenderImpl sender = new JavaMailSenderImpl();
      sender.setHost(s.getSmtpHost().trim());
      sender.setPort(s.getSmtpPort() == null ? 587 : s.getSmtpPort());
      if (!blank(s.getSmtpUsername())) {
        sender.setUsername(s.getSmtpUsername().trim());
      }
      if (!blank(s.getSmtpPassword())) {
        sender.setPassword(s.getSmtpPassword());
      }
      Properties props = sender.getJavaMailProperties();
      props.put("mail.transport.protocol", "smtp");
      props.put("mail.smtp.auth", String.valueOf(!blank(s.getSmtpUsername())));
      props.put("mail.smtp.starttls.enable", String.valueOf(s.isSmtpUseTls()));
      props.put("mail.smtp.connectiontimeout", "10000");
      props.put("mail.smtp.timeout", "15000");

      MimeMessage message = sender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
      helper.setTo(toEmail.trim());
      helper.setSubject(subject == null ? "(tanpa subjek)" : subject);
      helper.setText(htmlBody == null ? "" : htmlBody, true);
      String from = s.getSmtpFromEmail().trim();
      if (!blank(s.getSmtpFromName())) {
        helper.setFrom(from, s.getSmtpFromName().trim());
      } else {
        helper.setFrom(from);
      }
      sender.send(message);
      return true;
    } catch (Exception ex) {
      log.warn("Gagal kirim email ke {}: {}", toEmail, ex.toString());
      return false;
    }
  }

  private static boolean blank(String v) {
    return v == null || v.isBlank();
  }
}
