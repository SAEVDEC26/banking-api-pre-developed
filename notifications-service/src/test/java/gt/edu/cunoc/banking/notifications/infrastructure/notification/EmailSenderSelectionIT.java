package gt.edu.cunoc.banking.notifications.infrastructure.notification;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

// El adaptador de correo se elige con banking.email.sender, no con el perfil de ejecución.
class EmailSenderSelectionIT {

    private final ApplicationContextRunner application = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
        .withUserConfiguration(SmtpEmailSender.class, ConsoleEmailSender.class)
        .withPropertyValues("spring.mail.host=localhost", "banking.email.from=notificaciones@banking.example");

    @Test
    void smtpSendsThroughTheMailServer() {
        application.withPropertyValues("banking.email.sender=smtp").run(context ->
            assertThat(context).getBean(IEmailSender.class).isInstanceOf(SmtpEmailSender.class));
    }

    @Test
    void consoleOnlyWritesToTheLog() {
        application.withPropertyValues("banking.email.sender=console").run(context ->
            assertThat(context).getBean(IEmailSender.class).isInstanceOf(ConsoleEmailSender.class));
    }

    // Sin adaptador, la aplicación no arranca: no simula correos sin avisar.
    @Test
    void unknownValueRegistersNoSender() {
        application.withPropertyValues("banking.email.sender=otro").run(context ->
            assertThat(context).doesNotHaveBean(IEmailSender.class));
    }
}
