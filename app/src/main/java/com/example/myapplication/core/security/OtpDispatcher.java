package com.example.myapplication.core.security;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.myapplication.BuildConfig;
import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Sinh mã OTP thật (6 số, hiệu lực 120 giây trong SQLite) và gửi qua:
 * 1) Gmail SMTP nội bộ (cấu hình ẩn qua BuildConfig từ smtp.properties).
 * 2) Thông báo hệ thống Android (Notification) dự phòng khi gửi qua SĐT hoặc ngoại tuyến.
 */
public final class OtpDispatcher {

    private static final String TAG = "Lavo MiniOTP";
    private static final String CHANNEL_ID = "giathub_otp_channel";
    public static final int DEFAULT_TTL_SECONDS = 120;

    public static final class DispatchResult {
        public final String code;
        public final boolean emailSent;
        public final boolean notificationPosted;
        public final String statusMessage;

        DispatchResult(String code, boolean emailSent, boolean notificationPosted, String statusMessage) {
            this.code = code;
            this.emailSent = emailSent;
            this.notificationPosted = notificationPosted;
            this.statusMessage = statusMessage;
        }
    }

    public interface Callback {
        void onComplete(DispatchResult result);
    }

    private OtpDispatcher() {
    }

    private static String smtpEmail() {
        return BuildConfig.SMTP_EMAIL == null ? "" : BuildConfig.SMTP_EMAIL.trim();
    }

    private static String smtpAppPassword() {
        return BuildConfig.SMTP_APP_PASSWORD == null
                ? ""
                : BuildConfig.SMTP_APP_PASSWORD.replaceAll("\\s+", "");
    }

    public static boolean isSmtpConfigured() {
        return !smtpEmail().isEmpty() && !smtpAppPassword().isEmpty();
    }

    /**
     * Tạo OTP mới trong SQLite, bắn Notification trên máy, và gửi email thật qua Gmail SMTP nội bộ
     * khi đích đến là địa chỉ email.
     */
    public static void sendOtp(Context ctx, String target, String channel, String purpose,
                               int userId, Callback callback) {
        Context appCtx = ctx.getApplicationContext();
        String code = AppDatabaseHelper.getInstance(appCtx)
                .createOtp(target, channel, purpose, DEFAULT_TTL_SECONDS);

        Log.i(TAG, "OTP [" + purpose + "] -> " + target + " = " + code);

        if (userId > 0) {
            AppDatabaseHelper.getInstance(appCtx).notifyUser(
                    userId,
                    "Mã xác thực OTP: " + code,
                    "Mã OTP cho " + target + " có hiệu lực trong 2 phút. Không chia sẻ mã này."
            );
        }

        boolean notifOk = postSystemNotification(appCtx, target, code, purpose);

        String fromEmail = smtpEmail();
        String appPass = smtpAppPassword();
        boolean canSendEmail = target != null && target.contains("@")
                && !fromEmail.isEmpty() && !appPass.isEmpty();

        if (!canSendEmail) {
            String msg = notifOk
                    ? "Đã gửi mã OTP qua thông báo thiết bị (kiểm tra thanh thông báo Android)."
                    : "Đã tạo mã OTP. Vui lòng cấp quyền Thông báo hoặc kiểm tra hộp thư.";
            DispatchResult res = new DispatchResult(code, false, notifOk, msg);
            if (callback != null) callback.onComplete(res);
            return;
        }

        Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            String error = sendViaGmailSmtp(fromEmail, appPass, target.trim(), code, purpose);
            boolean sent = (error == null);
            if (!sent) {
                Log.w(TAG, "Không thể gửi OTP email: " + error);
            }
            String msg = sent
                    ? "Đã gửi mã OTP qua email tới " + target.trim() + "!"
                    : "Không gửi được email lúc này, đã gửi mã OTP qua thông báo thiết bị.";
            DispatchResult res = new DispatchResult(code, sent, notifOk, msg);
            if (callback != null) {
                mainHandler.post(() -> callback.onComplete(res));
            }
        }).start();
    }

    private static boolean postSystemNotification(Context ctx, String target, String code, String purpose) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        "Mã xác thực OTP Lavo Mini",
                        NotificationManager.IMPORTANCE_HIGH
                );
                ch.setDescription("Nhận mã OTP đăng nhập và khôi phục mật khẩu");
                nm.createNotificationChannel(ch);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            String title = "RESET_PASSWORD".equalsIgnoreCase(purpose)
                    ? "Lavo Mini · Mã khôi phục mật khẩu: " + code
                    : "Lavo Mini · Mã xác thực OTP: " + code;
            NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_washing_machine_lg)
                    .setContentTitle(title)
                    .setContentText("Gửi tới " + target + " · Hiệu lực 02:00. Không chia sẻ cho người khác.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);
            NotificationManagerCompat.from(ctx).notify(9021, b.build());
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "Không thể hiển thị notification OTP", t);
            return false;
        }
    }

    private static String sendViaGmailSmtp(String fromEmail, String appPassword,
                                           String toEmail, String code, String purpose) {
        SSLSocket socket = null;
        try {
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            socket = (SSLSocket) factory.createSocket("smtp.gmail.com", 465);
            socket.setSoTimeout(12000);

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

            expectCode(reader, "220");
            sendCmd(writer, reader, "EHLO localhost", "250");
            sendCmd(writer, reader, "AUTH LOGIN", "334");
            sendCmd(writer, reader, Base64.encodeToString(
                    fromEmail.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP), "334");
            sendCmd(writer, reader, Base64.encodeToString(
                    appPassword.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP), "235");
            sendCmd(writer, reader, "MAIL FROM:<" + fromEmail + ">", "250");
            sendCmd(writer, reader, "RCPT TO:<" + toEmail + ">", "250");
            sendCmd(writer, reader, "DATA", "354");

            String subject = "RESET_PASSWORD".equalsIgnoreCase(purpose)
                    ? "[Lavo Mini] Mã OTP đặt lại mật khẩu: " + code
                    : "[Lavo Mini] Mã xác thực OTP: " + code;
            String body = "Xin chào,\r\n\r\n"
                    + "Mã xác thực OTP của bạn trên ứng dụng Lavo Mini là: " + code + "\r\n"
                    + "Mã có hiệu lực trong 2 phút. Vui lòng không chia sẻ mã này cho bất kỳ ai.\r\n\r\n"
                    + "Trân trọng,\r\nLavo Mini Team";

            String encodedSubject = "=?UTF-8?B?" + Base64.encodeToString(
                    subject.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP) + "?=";

            writer.write("From: Lavo Mini <" + fromEmail + ">\r\n");
            writer.write("To: <" + toEmail + ">\r\n");
            writer.write("Subject: " + encodedSubject + "\r\n");
            writer.write("MIME-Version: 1.0\r\n");
            writer.write("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
            writer.write(body + "\r\n.\r\n");
            writer.flush();

            expectCode(reader, "250");
            sendCmd(writer, reader, "QUIT", "221");
            return null;
        } catch (Exception e) {
            return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    private static void sendCmd(BufferedWriter writer, BufferedReader reader,
                                String cmd, String expectedPrefix) throws IOException {
        writer.write(cmd + "\r\n");
        writer.flush();
        expectCode(reader, expectedPrefix);
    }

    private static void expectCode(BufferedReader reader, String expectedPrefix) throws IOException {
        String line;
        String lastLine = "";
        while ((line = reader.readLine()) != null) {
            lastLine = line;
            if (line.length() >= 4 && line.charAt(3) == ' ') {
                break;
            }
            if (line.length() < 4) break;
        }
        if (!lastLine.startsWith(expectedPrefix)) {
            throw new IOException(String.format(Locale.US, "SMTP %s != %s", lastLine, expectedPrefix));
        }
    }
}
