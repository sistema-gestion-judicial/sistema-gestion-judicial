package mx.edu.utez.judicial.audiencias.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

public final class EmailSender {

    private static final String SMTP_HOST = System.getenv().getOrDefault("SMTP_HOST", "smtp.gmail.com");
    private static final String SMTP_PORT = System.getenv().getOrDefault("SMTP_PORT", "587");
    private static final String SMTP_USER = System.getenv("SMTP_USER");
    private static final String SMTP_PASS = System.getenv("SMTP_PASS");

    private EmailSender() {
    }

    public static void sendRecoveryCode(String toEmail, String fullName, String code) throws MessagingException {
        if (SMTP_USER == null || SMTP_USER.isBlank() || SMTP_PASS == null || SMTP_PASS.isBlank()) {
            throw new IllegalStateException("Faltan las variables de entorno SMTP_USER y SMTP_PASS en Tomcat.");
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", SMTP_HOST);
        props.put("mail.smtp.port", SMTP_PORT);

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(SMTP_USER, SMTP_PASS);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(SMTP_USER));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject("Código de verificación - Sistema de Gestión de Audiencias");
        message.setText(
            "Hola,\n\n" +
                "Hemos recibido una solicitud para restablecer la contraseña asociada a esta cuenta en el Sistema de Gestión de Audiencias.\n" +
                "Tu código de verificación de 6 dígitos es:\n\n" +
                "    " + code + "\n\n" +
                "Este código es válido durante 10 minutos.\n" +
                "Si no solicitaste este cambio, puedes ignorar este mensaje de forma segura."
        );

        Transport.send(message);
    }
}
