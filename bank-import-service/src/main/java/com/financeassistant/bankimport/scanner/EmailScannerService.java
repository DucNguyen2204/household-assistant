package com.financeassistant.bankimport.scanner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import jakarta.mail.BodyPart;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.search.SubjectTerm;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.financeassistant.bankimport.emailconfig.EmailConfig;

@Service
@RequiredArgsConstructor
public class EmailScannerService {

    private static final Logger log = LoggerFactory.getLogger(EmailScannerService.class);

    public List<byte[]> scanForPdfAttachments(EmailConfig config, String decryptedPassword) {
        List<byte[]> pdfs = new ArrayList<>();

        Properties props = new Properties();
        props.put("mail.imaps.host", config.getImapHost());
        props.put("mail.imaps.port", String.valueOf(config.getImapPort()));
        props.put("mail.imaps.ssl.enable", "true");

        Store store = null;
        Folder inbox = null;

        try {
            Session session = Session.getInstance(props);
            store = session.getStore("imaps");
            store.connect(config.getImapHost(), config.getEmailAddress(), decryptedPassword);

            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);

            Message[] messages = inbox.search(new SubjectTerm(config.getSubjectPattern()));
            log.info("Found {} messages matching pattern '{}' for config {}",
                    messages.length, config.getSubjectPattern(), config.getId());

            for (Message message : messages) {
                List<byte[]> attachments = extractPdfAttachments(message);
                pdfs.addAll(attachments);
            }

        } catch (Exception e) {
            log.error("Email scan failed for config {}: {}", config.getId(), e.getMessage());
            throw new RuntimeException("Email scan failed: " + e.getMessage(), e);
        } finally {
            closeQuietly(inbox, store);
        }

        return pdfs;
    }

    private List<byte[]> extractPdfAttachments(Message message) throws MessagingException, IOException {
        List<byte[]> pdfs = new ArrayList<>();

        if (!(message.getContent() instanceof Multipart multipart)) {
            return pdfs;
        }

        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            String contentType = part.getContentType().toLowerCase();
            String disposition = part.getDisposition();

            boolean isPdf = contentType.contains("pdf") || contentType.contains("octet-stream");
            boolean isAttachment = jakarta.mail.Part.ATTACHMENT.equalsIgnoreCase(disposition);

            if (isPdf && isAttachment) {
                try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    part.getInputStream().transferTo(out);
                    pdfs.add(out.toByteArray());
                    log.debug("Extracted PDF attachment: {} bytes", out.size());
                } catch (Exception e) {
                    log.warn("Failed to read PDF attachment: {}", e.getMessage());
                }
            }
        }

        return pdfs;
    }

    private void closeQuietly(Folder folder, Store store) {
        try {
            if (folder != null && folder.isOpen()) folder.close(false);
        } catch (Exception ignored) {}
        try {
            if (store != null && store.isConnected()) store.close();
        } catch (Exception ignored) {}
    }
}
