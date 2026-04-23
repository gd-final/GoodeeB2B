package com.goodee.b2b.sms;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class JavaMailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.baseUrl}")
    private String baseUrl;

    @Async
    public void sendVerifyMail(String to, String title, String verifyCode) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(title);
            String encodedVerifyCode = URLEncoder.encode(verifyCode, StandardCharsets.UTF_8);
            String verificationLink = baseUrl + "/auth/verify/email?code=" + encodedVerifyCode;

            String htmlContent = buildVerificationEmailTemplate(verificationLink, to);

            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("인증 링크 메일 전송 완료: To = {}", to);

        } catch (MessagingException e) {
            log.error("메일 구성 중 오류 발생", e);
        }
    }

    @Async
    public CompletableFuture<Boolean> sendCodeMail(String to, String title, String verifyCode) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(title);

            // 링크 대신 6자리 인증 코드를 직접 템플릿에 전달
            String htmlContent = buildVerificationCodeEmailTemplate(verifyCode, to);

            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("인증 코드 메일 전송 완료: To = {}, Code = {}", to, verifyCode);

            return CompletableFuture.completedFuture(true);

        } catch (MessagingException e) {
            log.error("메일 구성 중 오류 발생: To = {}", to, e);
            return CompletableFuture.failedFuture(e);
        }
    }

    private String buildVerificationEmailTemplate(String verificationLink, String to) {
        return """
                <!DOCTYPE html>
                <html lang="ko">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>이메일 인증</title>
                </head>
                <body style="margin:0; padding:0; background-color:#f4f6f8; font-family:Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; color:#222;">
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#f4f6f8; padding:40px 0;">
                        <tr>
                            <td align="center">
                                <table role="presentation" width="600" cellspacing="0" cellpadding="0"
                                       style="max-width:600px; width:100%%; background:#ffffff; border-radius:16px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                                    
                                    <!-- 헤더 -->
                                    <tr>
                                        <td style="background:linear-gradient(135deg, #1c3d5a, #295b86); padding:32px 40px; text-align:center;">
                                            <h1 style="margin:0; font-size:24px; color:#ffffff; font-weight:700;">
                                                Goodee B2B
                                            </h1>
                                            <p style="margin:10px 0 0; font-size:14px; color:#dbe7f3;">
                                                이메일 인증이 필요합니다
                                            </p>
                                        </td>
                                    </tr>

                                    <!-- 본문 -->
                                    <tr>
                                        <td style="padding:40px;">
                                            <h2 style="margin:0 0 16px; font-size:22px; color:#1c3d5a;">
                                                안녕하세요.
                                            </h2>
                                            <p style="margin:0 0 12px; font-size:15px; line-height:1.7; color:#444;">
                                                회원가입을 완료하려면 아래 버튼을 눌러 이메일 인증을 진행해주세요.
                                            </p>
                                            <p style="margin:0 0 28px; font-size:15px; line-height:1.7; color:#444;">
                                                인증 대상 이메일:
                                                <strong style="color:#1c3d5a;">%s</strong>
                                            </p>

                                            <!-- 버튼 -->
                                            <table role="presentation" cellspacing="0" cellpadding="0" style="margin:0 auto 28px;">
                                                <tr>
                                                    <td align="center">
                                                        <a href="%s"
                                                           target="_blank"
                                                           rel="noopener noreferrer"
                                                           style="
                                                                display:inline-block;
                                                                background-color:#1c3d5a;
                                                                color:#ffffff;
                                                                padding:14px 28px;
                                                                font-size:16px;
                                                                font-weight:700;
                                                                text-decoration:none;
                                                                border-radius:8px;
                                                           ">
                                                            이메일 인증하기
                                                        </a>
                                                    </td>
                                                </tr>
                                            </table>

                                            <div style="margin:24px 0; padding:16px; background:#f8fafc; border:1px solid #e5edf5; border-radius:10px;">
                                                <p style="margin:0 0 8px; font-size:14px; color:#555;">
                                                    버튼이 눌리지 않으면 아래 주소를 브라우저에 붙여넣어 주세요.
                                                </p>
                                                <p style="margin:0; word-break:break-all; font-size:13px; color:#295b86;">
                                                    <a href="%s" style="color:#295b86; text-decoration:none;">%s</a>
                                                </p>
                                            </div>

                                            <p style="margin:0 0 8px; font-size:14px; line-height:1.7; color:#666;">
                                                이 링크는 일정 시간이 지나면 만료되도록 처리하는 것을 권장합니다.
                                            </p>
                                            <p style="margin:0; font-size:14px; line-height:1.7; color:#666;">
                                                본인이 요청하지 않았다면 이 메일을 무시하셔도 됩니다.
                                            </p>
                                        </td>
                                    </tr>

                                    <!-- 푸터 -->
                                    <tr>
                                        <td style="padding:24px 40px; background:#f9fbfd; border-top:1px solid #eef2f6; text-align:center;">
                                            <p style="margin:0 0 6px; font-size:13px; color:#888;">
                                                © Goodee B2B. All rights reserved.
                                            </p>
                                            <p style="margin:0; font-size:12px; color:#aaa;">
                                                본 메일은 발신 전용입니다.
                                            </p>
                                        </td>
                                    </tr>
                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(to, verificationLink, verificationLink, verificationLink);
    }

    private String buildVerificationCodeEmailTemplate(String verificationCode, String to) {
        return """
            <!DOCTYPE html>
            <html lang="ko">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>이메일 인증 코드</title>
            </head>
            <body style="margin:0; padding:0; background-color:#f4f6f8; font-family:Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; color:#222;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#f4f6f8; padding:40px 0;">
                    <tr>
                        <td align="center">
                            <table role="presentation" width="600" cellspacing="0" cellpadding="0"
                                   style="max-width:600px; width:100%%; background:#ffffff; border-radius:16px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                                
                                <tr>
                                    <td style="background:linear-gradient(135deg, #1c3d5a, #295b86); padding:32px 40px; text-align:center;">
                                        <h1 style="margin:0; font-size:24px; color:#ffffff; font-weight:700;">
                                            Goodee B2B
                                        </h1>
                                        <p style="margin:10px 0 0; font-size:14px; color:#dbe7f3;">
                                            이메일 인증이 필요합니다
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:40px;">
                                        <h2 style="margin:0 0 16px; font-size:22px; color:#1c3d5a;">
                                            안녕하세요.
                                        </h2>
                                        <p style="margin:0 0 12px; font-size:15px; line-height:1.7; color:#444;">
                                            회원가입을 완료하려면 아래의 **인증 코드 4자리**를 입력창에 입력해주세요.
                                        </p>
                                        <p style="margin:0 0 32px; font-size:15px; line-height:1.7; color:#444;">
                                            인증 대상 이메일:
                                            <strong style="color:#1c3d5a;">%s</strong>
                                        </p>

                                        <table role="presentation" cellspacing="0" cellpadding="0" style="margin:0 auto 32px;">
                                            <tr>
                                                <td align="center" style="background-color:#f8fafc; border:2px dashed #cbd5e1; border-radius:12px; padding:24px 60px;">
                                                    <span style="font-size:42px; font-weight:800; color:#1c3d5a; letter-spacing:12px; font-family: 'Courier New', Courier, monospace;">
                                                        %s
                                                    </span>
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="margin:0 0 8px; font-size:14px; line-height:1.7; color:#666; text-align:center;">
                                            이 코드는 보안을 위해 **5분 이내**에 입력해 주셔야 합니다.
                                        </p>
                                        <p style="margin:0; font-size:14px; line-height:1.7; color:#666; text-align:center;">
                                            본인이 요청하지 않았다면 이 메일을 무시하셔도 됩니다.
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:24px 40px; background:#f9fbfd; border-top:1px solid #eef2f6; text-align:center;">
                                        <p style="margin:0 0 6px; font-size:13px; color:#888;">
                                            © Goodee B2B. All rights reserved.
                                        </p>
                                        <p style="margin:0; font-size:12px; color:#aaa;">
                                            본 메일은 발신 전용입니다.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """.formatted(to, verificationCode);
    }

    // 1대1문의 이메일 수신 기능(답변완료 메일)
    @Async
    public void sendEmailAnsweredMail(String to, String subject, Long inquiryId, String inquiryTitle){
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);

            String inquiryDetailLink = baseUrl + "/cs/qna/detail/" + inquiryId;
            String htmlContent = buildInquiryAnsweredTemplate(inquiryTitle, inquiryDetailLink);

            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
            log.info("메일 전송 완료: to = {}, inquiryId = {}", to, inquiryId);
        } catch (MessagingException e) {
            log.info("메일 전송 실패: to = {}, inquiryId = {}", to, inquiryId, e);
        }


    }

    private String buildInquiryAnsweredTemplate(String inquiryTitle, String inquiryDetailLink) {
        return """
    <!DOCTYPE html>
    <html lang="ko">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>문의 답변 완료</title>
    </head>
    <body style="margin:0; padding:0; background-color:#f4f6f8; font-family:Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; color:#222;">
        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#f4f6f8; padding:40px 0;">
            <tr>
                <td align="center">
                    <table role="presentation" width="600" cellspacing="0" cellpadding="0"
                           style="max-width:600px; width:100%%; background:#ffffff; border-radius:16px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">

                        <tr>
                            <td style="background:linear-gradient(135deg, #1c3d5a, #295b86); padding:32px 40px; text-align:center;">
                                <h1 style="margin:0; font-size:24px; color:#ffffff; font-weight:700;">
                                    Goodee B2B
                                </h1>
                                <p style="margin:10px 0 0; font-size:14px; color:#dbe7f3;">
                                    1:1 문의 답변 안내
                                </p>
                            </td>
                        </tr>

                        <tr>
                            <td style="padding:40px; text-align:center;">
                                <h2 style="margin:0 0 16px; font-size:26px; color:#1c3d5a;">
                                    %s에 대한 답변이 완료되었습니다
                                </h2>

                                <p style="margin:0 0 12px; font-size:15px; line-height:1.8; color:#444;">
                                    문의하신 내용에 대한 답변이 등록되었습니다.
                                </p>

                                <p style="margin:0 0 28px; font-size:16px; line-height:1.8; color:#1c3d5a; font-weight:700;">
                                    문의 제목: %s
                                </p>

                                <table role="presentation" cellspacing="0" cellpadding="0" style="margin:0 auto;">
                                    <tr>
                                        <td align="center">
                                            <a href="http://localhost:8080/cs/qna/list"
                                               target="_blank"
                                               rel="noopener noreferrer"
                                               style="
                                                    display:inline-block;
                                                    background-color:#1c3d5a;
                                                    color:#ffffff;
                                                    padding:14px 28px;
                                                    font-size:16px;
                                                    font-weight:700;
                                                    text-decoration:none;
                                                    border-radius:8px;
                                               ">
                                                바로가기
                                            </a>
                                        </td>
                                    </tr>
                                </table>

                                <p style="margin:28px 0 0; font-size:13px; color:#777; line-height:1.7;">
                                    본 메일은 발신 전용입니다.<br>
                                    문의는 사이트 내 1:1 문의 페이지에서 확인하실 수 있습니다.
                                </p>
                            </td>
                        </tr>

                        <tr>
                            <td style="padding:24px 40px; background:#f9fbfd; border-top:1px solid #eef2f6; text-align:center;">
                                <p style="margin:0; font-size:12px; color:#999;">
                                    © Goodee B2B. All rights reserved.
                                </p>
                            </td>
                        </tr>
                    </table>
                </td>
            </tr>
        </table>
    </body>
    </html>
    """.formatted(inquiryTitle,inquiryTitle,  inquiryDetailLink);
    }









    // === 회원가입 승인 메일 ===
    @Async
    public void sendApprovalMail(String to, String name) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject("[Goodee B2B] 회원가입이 승인되었습니다");

            String loginLink = baseUrl + "/auth/login";
            String htmlContent = buildApprovalMailTemplate(name, loginLink);

            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
            log.info("회원가입 승인 메일 전송 완료: To = {}", to);

        } catch (MessagingException e) {
            log.error("승인 메일 구성 중 오류: To = {}", to, e);
        }
    }

    // === 회원가입 반려 메일 ===
    @Async
    public void sendRejectMail(String to, String name, String reason) {
        MimeMessage mimeMessage = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject("[Goodee B2B] 회원가입 심사 결과 안내");

            String htmlContent = buildRejectMailTemplate(name, reason);

            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
            log.info("회원가입 반려 메일 전송 완료: To = {}", to);

        } catch (MessagingException e) {
            log.error("반려 메일 구성 중 오류: To = {}", to, e);
        }
    }


    private String buildApprovalMailTemplate(String name, String loginLink) {
        return """
            <!DOCTYPE html>
            <html lang="ko">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>회원가입 승인 안내</title>
            </head>
            <body style="margin:0; padding:0; background-color:#f4f6f8; font-family:Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; color:#222;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#f4f6f8; padding:40px 0;">
                    <tr>
                        <td align="center">
                            <table role="presentation" width="600" cellspacing="0" cellpadding="0"
                                   style="max-width:600px; width:100%%; background:#ffffff; border-radius:16px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">

                                <tr>
                                    <td style="background:linear-gradient(135deg, #1c3d5a, #295b86); padding:32px 40px; text-align:center;">
                                        <h1 style="margin:0; font-size:24px; color:#ffffff; font-weight:700;">
                                            Goodee B2B
                                        </h1>
                                        <p style="margin:10px 0 0; font-size:14px; color:#dbe7f3;">
                                            회원가입이 승인되었습니다
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:40px;">
                                        <h2 style="margin:0 0 16px; font-size:22px; color:#1c3d5a;">
                                            %s님, 환영합니다!
                                        </h2>
                                        <p style="margin:0 0 12px; font-size:15px; line-height:1.7; color:#444;">
                                            Goodee B2B 회원가입 심사가 완료되어 계정이 활성화되었습니다.
                                        </p>
                                        <p style="margin:0 0 28px; font-size:15px; line-height:1.7; color:#444;">
                                            아래 버튼을 눌러 로그인 후 서비스를 이용하실 수 있습니다.
                                        </p>

                                        <table role="presentation" cellspacing="0" cellpadding="0" style="margin:0 auto 28px;">
                                            <tr>
                                                <td align="center">
                                                    <a href="%s"
                                                       target="_blank"
                                                       rel="noopener noreferrer"
                                                       style="
                                                            display:inline-block;
                                                            background-color:#1c3d5a;
                                                            color:#ffffff;
                                                            padding:14px 28px;
                                                            font-size:16px;
                                                            font-weight:700;
                                                            text-decoration:none;
                                                            border-radius:8px;
                                                       ">
                                                        로그인 하러 가기
                                                    </a>
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="margin:0; font-size:14px; line-height:1.7; color:#666;">
                                            이용 중 궁금한 점이 있으시면 고객센터 1:1 문의를 이용해 주세요.
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:24px 40px; background:#f9fbfd; border-top:1px solid #eef2f6; text-align:center;">
                                        <p style="margin:0 0 6px; font-size:13px; color:#888;">
                                            © Goodee B2B. All rights reserved.
                                        </p>
                                        <p style="margin:0; font-size:12px; color:#aaa;">
                                            본 메일은 발신 전용입니다.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """.formatted(name, loginLink);
    }


    private String buildRejectMailTemplate(String name, String reason) {
        return """
            <!DOCTYPE html>
            <html lang="ko">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>회원가입 심사 결과</title>
            </head>
            <body style="margin:0; padding:0; background-color:#f4f6f8; font-family:Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif; color:#222;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#f4f6f8; padding:40px 0;">
                    <tr>
                        <td align="center">
                            <table role="presentation" width="600" cellspacing="0" cellpadding="0"
                                   style="max-width:600px; width:100%%; background:#ffffff; border-radius:16px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">

                                <tr>
                                    <td style="background:linear-gradient(135deg, #1c3d5a, #295b86); padding:32px 40px; text-align:center;">
                                        <h1 style="margin:0; font-size:24px; color:#ffffff; font-weight:700;">
                                            Goodee B2B
                                        </h1>
                                        <p style="margin:10px 0 0; font-size:14px; color:#dbe7f3;">
                                            회원가입 심사 결과 안내
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:40px;">
                                        <h2 style="margin:0 0 16px; font-size:22px; color:#1c3d5a;">
                                            %s님께 안내드립니다
                                        </h2>
                                        <p style="margin:0 0 20px; font-size:15px; line-height:1.7; color:#444;">
                                            Goodee B2B 회원가입 심사 결과, 아쉽게도 가입이 반려되었습니다.
                                            아래 사유를 확인해 주시고 재신청 시 참고 부탁드립니다.
                                        </p>

                                        <div style="margin:0 0 24px; padding:20px; background:#fff5f5; border:1px solid #fecaca; border-radius:10px;">
                                            <p style="margin:0 0 8px; font-size:13px; color:#991b1b; font-weight:700;">
                                                반려 사유
                                            </p>
                                            <p style="margin:0; font-size:14px; line-height:1.7; color:#7f1d1d; white-space:pre-wrap;">%s</p>
                                        </div>

                                        <p style="margin:0 0 8px; font-size:14px; line-height:1.7; color:#666;">
                                            사유와 관련하여 문의사항이 있으시면 고객센터로 연락 부탁드립니다.
                                        </p>
                                        <p style="margin:0; font-size:14px; line-height:1.7; color:#666;">
                                            정보 수정 후 재신청이 가능합니다.
                                        </p>
                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:24px 40px; background:#f9fbfd; border-top:1px solid #eef2f6; text-align:center;">
                                        <p style="margin:0 0 6px; font-size:13px; color:#888;">
                                            © Goodee B2B. All rights reserved.
                                        </p>
                                        <p style="margin:0; font-size:12px; color:#aaa;">
                                            본 메일은 발신 전용입니다.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """.formatted(name, reason);
    }



}