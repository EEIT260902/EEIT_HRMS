package com.eeit.hrms.common.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class AccountCredentialMailService {

    private static final Logger log = LoggerFactory.getLogger(AccountCredentialMailService.class);

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "@#$!";
    private static final String ALL_CHARS = UPPER + LOWER + DIGITS + SYMBOLS;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter FILE_TS_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String smtpUsername;
    private final String smtpPassword;
    private final String fromAddress;
    private final String loginUrl;
    private final String uploadDir;

    public AccountCredentialMailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpPassword,
            @Value("${app.mail.from:no-reply@eeit-hrms.local}") String fromAddress,
            @Value("${app.mail.login-url:http://localhost:8080/login}") String loginUrl,
            @Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.mailSenderProvider = mailSenderProvider;
        this.smtpUsername = smtpUsername != null ? smtpUsername.trim() : "";
        this.smtpPassword = smtpPassword != null ? smtpPassword.trim() : "";
        this.fromAddress = fromAddress != null && !fromAddress.isBlank() ? fromAddress.trim() : "no-reply@eeit-hrms.local";
        this.loginUrl = loginUrl != null && !loginUrl.isBlank() ? loginUrl.trim() : "http://localhost:8080/login";
        this.uploadDir = uploadDir != null && !uploadDir.isBlank() ? uploadDir.trim() : "./uploads";
    }

    public String generateRandomPassword() {
        List<Character> chars = new ArrayList<>(10);
        chars.add(UPPER.charAt(SECURE_RANDOM.nextInt(UPPER.length())));
        chars.add(LOWER.charAt(SECURE_RANDOM.nextInt(LOWER.length())));
        chars.add(DIGITS.charAt(SECURE_RANDOM.nextInt(DIGITS.length())));
        chars.add(SYMBOLS.charAt(SECURE_RANDOM.nextInt(SYMBOLS.length())));
        for (int i = 4; i < 10; i++) {
            chars.add(ALL_CHARS.charAt(SECURE_RANDOM.nextInt(ALL_CHARS.length())));
        }
        Collections.shuffle(chars, SECURE_RANDOM);
        StringBuilder sb = new StringBuilder(chars.size());
        for (char c : chars) {
            sb.append(c);
        }
        return sb.toString();
    }

    public void sendWelcomeCredentialsAfterCommit(String recipientEmail,
                                                  String fullName,
                                                  String employeeNo,
                                                  String username,
                                                  String rawPassword) {
        Runnable task = () -> dispatchWelcomeEmail(recipientEmail, fullName, employeeNo, username, rawPassword);
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private void dispatchWelcomeEmail(String recipientEmail,
                                      String fullName,
                                      String employeeNo,
                                      String username,
                                      String rawPassword) {
        String subject = "【EEIT HRMS】新進同仁系統帳號開通與初始登入密碼通知";
        String body = """
                %s 您好：

                歡迎加入公司！人力資源部已為您開通 EEIT HRMS 人力資源管理系統帳號，登入資訊如下：

                ・員工編號：%s
                ・登入帳號：%s
                ・隨機初始密碼：%s
                ・系統登入網址：%s

                【重要提醒】
                此密碼為系統隨機產生之一次性初始密碼。請於首次登入系統後，依畫面引導立即變更為您個人專屬密碼（亦可隨時點選右上角個人選單「變更登入密碼」進行修改）。

                此信件為系統自動發送，請勿直接回覆。
                """.formatted(fullName, employeeNo, username, rawPassword, loginUrl);

        boolean isLocalTestDomain = recipientEmail == null || recipientEmail.trim().toLowerCase().endsWith(".local");
        boolean smtpConfigured = !smtpUsername.isBlank() && !smtpPassword.isBlank();
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        boolean sentViaSmtp = false;
        if (smtpConfigured && mailSender != null && !isLocalTestDomain) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                String effectiveFrom = (!fromAddress.endsWith(".local")) ? fromAddress : smtpUsername;
                message.setFrom(effectiveFrom);
                message.setTo(recipientEmail.trim());
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                sentViaSmtp = true;
                log.info("已透過 SMTP 成功寄發新進員工初始密碼通知信至 {} (帳號: {})", recipientEmail, username);
            } catch (Exception ex) {
                log.warn("透過 SMTP 寄發初始密碼信至 {} 失敗 ({})，改寫入本機 mail-outbox 備查。", recipientEmail, ex.getMessage());
            }
        }

        writeLocalOutboxRecord(recipientEmail, username, subject, body, sentViaSmtp);
        if (!sentViaSmtp) {
            log.info("\n==================== [HRMS 帳號開通知信 (開發預覽)] ====================\n"
                    + "收件信箱: {}\n主旨: {}\n{}\n========================================================================",
                    recipientEmail, subject, body.trim());
        }
    }

    private void writeLocalOutboxRecord(String recipientEmail,
                                        String username,
                                        String subject,
                                        String body,
                                        boolean sentViaSmtp) {
        try {
            Path outboxDir = Paths.get(uploadDir, "mail-outbox");
            Files.createDirectories(outboxDir);
            String safeUser = (username != null ? username.replaceAll("[^A-Za-z0-9_-]", "_") : "account");
            String fileName = LocalDateTime.now().format(FILE_TS_FMT) + "_" + safeUser + ".txt";
            String content = "Delivery-Mode: " + (sentViaSmtp ? "SMTP" : "LOCAL_OUTBOX_PREVIEW") + "\r\n"
                    + "To: " + recipientEmail + "\r\n"
                    + "Subject: " + subject + "\r\n"
                    + "------------------------------------------------------------\r\n"
                    + body;
            Files.writeString(outboxDir.resolve(fileName), content, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.debug("寫入本機 mail-outbox 紀錄略過: {}", ex.getMessage());
        }
    }
}
