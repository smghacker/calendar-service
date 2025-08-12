package com.acme.invites.mail;

import java.util.List;
import java.util.UUID;

/**
 * Value object representing the contents of an email to be sent. Attachments
 * such as iCalendar files are represented by their byte array and a file
 * name; if the attachment is null the email will be sent without any
 * attachment.
 */
public record EmailMessage(
    String from,
    List<String> to,
    String subject,
    String textBody,
    byte[] icsBytes,
    String icsFilename,
    UUID meetingId) {
}