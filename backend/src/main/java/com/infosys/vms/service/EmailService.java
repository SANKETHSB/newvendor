package com.infosys.vms.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:no-reply@vms.local}")
    private String fromAddress;

    @Async
    public void sendEmail(String to, String subject, String body) {
        if (!mailEnabled) {
            log.info("[Email DISABLED] To={} Subject={}", to, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {}", to);
        } catch (Exception ex) {
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
        }
    }

    public void sendVendorApprovalEmail(String to, String companyName, boolean approved, String comments) {
        String subject = approved ? "Vendor Registration Approved" : "Vendor Registration Rejected";
        String body = String.format("Dear %s,\n\nYour vendor registration has been %s.\n\nComments: %s\n\nRegards,\nVMS Team",
                companyName, approved ? "APPROVED" : "REJECTED", comments);
        sendEmail(to, subject, body);
    }

    public void sendRFQInvitationEmail(String to, String companyName, String rfqTitle, String rfqNumber) {
        String subject = "New RFQ Invitation: " + rfqNumber;
        String body = String.format("Dear %s,\n\nYou have been invited to participate in RFQ: %s (%s).\n\nPlease login to submit your quotation before the deadline.\n\nRegards,\nVMS Team",
                companyName, rfqTitle, rfqNumber);
        sendEmail(to, subject, body);
    }

    public void sendRFQUpdateEmail(String to, String companyName, String rfqTitle, String rfqNumber, Integer revisionNumber) {
        String subject = "RFQ Updated: " + rfqNumber;
        String body = String.format("Dear %s,\n\nRFQ: %s (%s) has been updated to Revision %d.\n\nPlease login to review the changes and update your quotation if necessary.\n\nRegards,\nVMS Team",
                companyName, rfqTitle, rfqNumber, revisionNumber);
        sendEmail(to, subject, body);
    }

    public void sendQuotationConfirmationEmail(String to, String companyName, String rfqTitle, String rfqNumber, boolean isUpdate) {
        String subject = isUpdate ? "Quotation Updated: " + rfqNumber : "Quotation Submitted: " + rfqNumber;
        String body = String.format("Dear %s,\n\nYour quotation for RFQ: %s (%s) has been %s successfully.\n\nYou can view and manage your quotation by logging into the VMS portal.\n\nRegards,\nVMS Team",
                companyName, rfqTitle, rfqNumber, isUpdate ? "updated" : "submitted");
        sendEmail(to, subject, body);
    }

    public void sendAwardNotificationEmail(String to, String companyName, String rfqTitle, boolean isWinner) {
        String subject = isWinner ? "Congratulations! RFQ Awarded" : "RFQ Award Notification";
        String body = isWinner
                ? String.format("Dear %s,\n\nCongratulations! You have been awarded RFQ: %s.\n\nA Purchase Order will follow soon.\n\nRegards,\nVMS Team", companyName, rfqTitle)
                : String.format("Dear %s,\n\nThank you for participating in RFQ: %s. The award has gone to another vendor.\n\nRegards,\nVMS Team", companyName, rfqTitle);
        sendEmail(to, subject, body);
    }

    public void sendPOEmail(String to, String companyName, String poNumber) {
        String subject = "Purchase Order Issued: " + poNumber;
        String body = String.format("Dear %s,\n\nA new Purchase Order (%s) has been issued. Please login to view and download.\n\nRegards,\nVMS Team",
                companyName, poNumber);
        sendEmail(to, subject, body);
    }

    public void sendPasswordResetEmail(String to, String otp) {
        String subject = "VMS Password Reset OTP";
        String body = String.format("Your OTP for password reset is: %s\n\nThis OTP is valid for 10 minutes.\n\nIf you did not request this, please ignore.", otp);
        sendEmail(to, subject, body);
    }

    public void sendEmailVerificationLink(String to, String verifyUrl) {
        String subject = "Verify your VMS account email";
        String body = String.format(
                "Welcome to VMS.%n%nPlease verify your email by opening the link below (valid for 24 hours):%n%s%n%n" +
                        "After verification, your registration will still require admin approval before you can log in.%n%n" +
                        "If you did not register, please ignore this message.",
                verifyUrl);
        sendEmail(to, subject, body);
    }

    public void sendDocumentExpiryWarning(String to, String companyName, String documentName, String expiryDate) {
        String subject = "Compliance Document Expiring Soon";
        String body = String.format("Dear %s,\n\nYour compliance document '%s' is expiring on %s. Please upload a renewed copy to avoid disruption.\n\nRegards,\nVMS Team",
                companyName, documentName, expiryDate);
        sendEmail(to, subject, body);
    }
}
