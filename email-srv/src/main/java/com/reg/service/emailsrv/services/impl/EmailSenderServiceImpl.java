package com.reg.service.emailsrv.services.impl;

import com.reg.service.emailsrv.dtos.UserRegisteredEvent;
import com.reg.service.emailsrv.services.EmailSenderService;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Slf4j
@Service
public class EmailSenderServiceImpl implements EmailSenderService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Autowired
    public EmailSenderServiceImpl(JavaMailSender mailSender,
                                  TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    @Override
    public void sendWelcomeEmail(UserRegisteredEvent event) {

        try {
            Context context = new Context();
            context.setVariable("fullName", event.fullName());
            String process = templateEngine.process("sample", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage);
            helper.setSubject("Hello World!");
            helper.setText(process, true);
            helper.setTo(event.email());

//            mailSender.send(mimeMessage);
            log.info("Sent to email [%s] about registration!".formatted(event.email()));
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }
}
