package com.acme.invites.mail;

import java.util.List;
import java.util.UUID;

public record EmailMessageBatch(String from,
                                String subject,
                                String textBody,
                                List<String> to,
                                byte[] icsBytes,
                                String icsFilename,
                                UUID meetingId) {
}

