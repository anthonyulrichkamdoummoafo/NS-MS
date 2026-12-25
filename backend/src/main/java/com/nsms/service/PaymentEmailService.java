package com.nsms.service;

import com.nsms.domain.StudentGuardian;
import com.nsms.error.ApiException;
import com.nsms.repository.StudentGuardianRepository;
import com.nsms.web.dto.Dtos.ChargeLine;
import com.nsms.web.dto.Dtos.StudentAccountResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentEmailService {

    private static final Logger log = LoggerFactory.getLogger(PaymentEmailService.class);

    private final FeeService feeService;
    private final StudentGuardianRepository studentGuardianRepository;
    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public PaymentEmailService(
            FeeService feeService,
            StudentGuardianRepository studentGuardianRepository,
            JavaMailSender mailSender,
            @Value("${nsms.mail.enabled:false}") boolean enabled,
            @Value("${nsms.mail.from}") String from
    ) {
        this.feeService = feeService;
        this.studentGuardianRepository = studentGuardianRepository;
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    @Transactional(readOnly = true)
    public String notifyParents(Long studentId, Long yearId) {
        StudentAccountResponse account = feeService.account(studentId, yearId);
        List<StudentGuardian> guardians = studentGuardianRepository.findByStudentId(studentId);
        List<String> emails = guardians.stream()
                .map(g -> g.getParent().getEmail())
                .filter(e -> e != null && !e.isBlank())
                .distinct()
                .toList();
        if (emails.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No parent email on file for this student");
        }

        String body = buildBody(account);
        String subject = "NS-MS payment summary: " + account.studentName() + " (" + account.academicYearCode() + ")";

        if (!enabled) {
            log.info("Mail disabled. Would send to {}: {}\n{}", emails, subject, body);
            return "Email preview logged (mail disabled). Recipients: " + String.join(", ", emails);
        }

        for (String email : emails) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        }
        return "Payment summary emailed to " + String.join(", ", emails);
    }

    private String buildBody(StudentAccountResponse account) {
        String lines = account.lines().stream()
                .map(this::lineText)
                .collect(Collectors.joining("\n"));
        return """
                Dear Parent/Guardian,

                Payment summary for %s (ID %s) for academic year %s

                Total due: %s XAF
                Total paid: %s XAF
                Remaining balance: %s XAF

                Details:
                %s

                Thank you,
                NS-MS School Administration
                """.formatted(
                account.studentName(), account.studentNumber(), account.academicYearCode(),
                account.totalDue(), account.totalPaid(), account.totalBalance(),
                lines.isBlank() ? "(no charges)" : lines
        );
    }

    private String lineText(ChargeLine line) {
        return "- %s: due %s, paid %s, left %s".formatted(
                line.feeCategoryName(), line.amountDue(), line.amountPaid(), line.balance());
    }
}
