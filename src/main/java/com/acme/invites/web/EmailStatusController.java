package com.acme.invites.web;

import com.acme.invites.service.EmailStatusService;
import com.acme.invites.web.dto.RecipientStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/email-status")
public class EmailStatusController {

    private final EmailStatusService statusService;

    public EmailStatusController(EmailStatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping("/{meetingId}")
    public ResponseEntity<List<RecipientStatus>> getLatestStatus(
            @PathVariable String meetingId,
            @RequestParam(required = false) String status
    ) {
        return ResponseEntity.ok(statusService.getLatestStatuses(meetingId, status));
    }
}
