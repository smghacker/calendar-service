package com.acme.invites.mail;

import java.util.List;

public record EmailMessageBatch(String from,
                                String subject,
                                String textBody,
                                List<String> to,
                                byte[] icsBytes,
                                String icsFilename) {
}

