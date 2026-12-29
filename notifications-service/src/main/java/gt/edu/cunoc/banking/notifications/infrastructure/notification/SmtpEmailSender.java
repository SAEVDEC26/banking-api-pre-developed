package gt.edu.cunoc.banking.notifications.infrastructure.notification;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// Segundo adaptador del mismo puerto: envía por SMTP (banking.email.sender=smtp). NotificationListeners
// y los casos de uso no cambian. Si el servidor no responde, send lanza y la notificación queda FALLIDA.
@Component
@ConditionalOnProperty(name = "banking.email.sender", havingValue = "smtp")
class SmtpEmailSender implements IEmailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mailSender;
    private final String from;

    SmtpEmailSender(JavaMailSender mailSender, @Value("${banking.email.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
        log.info("Correo '{}' enviado a {}", subject, RecipientMask.mask(to));
    }
}
