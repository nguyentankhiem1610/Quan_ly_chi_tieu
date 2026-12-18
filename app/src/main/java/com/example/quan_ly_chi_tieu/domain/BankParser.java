package com.example.quan_ly_chi_tieu.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.*;
import java.util.regex.*;

public final class BankParser {
    public static final Map<String, String> KNOWN_BANKS = new HashMap<>();

    static {
        KNOWN_BANKS.put("com.vietcombank.phone", "VCB");
        KNOWN_BANKS.put("com.mbmobile", "MB Bank");
        KNOWN_BANKS.put("com.mservice.momopay", "MoMo");
        KNOWN_BANKS.put("vn.com.techcombank.bb.app", "Techcombank");
        KNOWN_BANKS.put("com.tpb.mb.gprsauto", "TPBank");
        KNOWN_BANKS.put("com.vnpay.bidv", "BIDV");
        KNOWN_BANKS.put("com.vnpay.vpbankonline", "VPBank");
        KNOWN_BANKS.put("vn.com.vpbank.cake", "Cake");
        KNOWN_BANKS.put("com.vnpay.agribank", "Agribank");
        KNOWN_BANKS.put("vn.com.vng.zalopay", "ZaloPay");
        KNOWN_BANKS.put("com.acb.mobilebanking", "ACB");
        KNOWN_BANKS.put("com.sacombank.mbanking", "Sacombank");
        KNOWN_BANKS.put("com.vietinbank.ipay", "VietinBank");
    }

    public static final class Result {
        @NonNull public final String bankName;
        @NonNull public final String type; // INCOME or EXPENSE
        public final long amount;
        @Nullable public final Long balance;
        @NonNull public final String note;

        public Result(@NonNull String bankName, @NonNull String type, long amount, @Nullable Long balance, @NonNull String note) {
            this.bankName = bankName;
            this.type = type;
            this.amount = amount;
            this.balance = balance;
            this.note = note;
        }
    }

    public static boolean isBankPackage(String packageName) {
        return packageName != null && KNOWN_BANKS.containsKey(packageName);
    }

    public static String getBankName(String packageName) {
        if (packageName == null) return "Ngân hàng";
        String name = KNOWN_BANKS.get(packageName);
        return name != null ? name : "Ngân hàng";
    }

    @Nullable
    public static Result parse(@NonNull String packageName, @Nullable String title, @Nullable String content) {
        String bankName = getBankName(packageName);
        String fullText = ((title != null ? title : "") + " " + (content != null ? content : "")).trim();
        if (fullText.isEmpty()) return null;

        // 1. Determine Type (+ / INCOME vs - / EXPENSE)
        String type = "EXPENSE";
        String lower = fullText.toLowerCase(Locale.ROOT);

        if (fullText.contains("+") || lower.contains("cộng") || lower.contains("nhận được") || lower.contains("nhan tu") || lower.contains("chuyển đến") || lower.contains("phát sinh có") || lower.contains("biến động có") || lower.contains("tăng")) {
            type = "INCOME";
        } else if (fullText.contains("-") || lower.contains("trừ") || lower.contains("giảm") || lower.contains("thanh toán") || lower.contains("chuyển đi") || lower.contains("phát sinh nợ") || lower.contains("biến động nợ")) {
            type = "EXPENSE";
        }

        // 2. Extract Amount
        Pattern amountPattern = Pattern.compile("(?:[+\\-]\\s*)?([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,})(?:\\s*(?:VND|vnd|đ|Đ|dong|đồng))?", Pattern.CASE_INSENSITIVE);
        Matcher amountMatcher = amountPattern.matcher(fullText);

        long amount = 0;
        if (amountMatcher.find()) {
            String rawNumber = amountMatcher.group(1);
            if (rawNumber != null) {
                try {
                    String clean = rawNumber.replaceAll("[.,]", "");
                    amount = Long.parseLong(clean);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (amount <= 0) {
            return null; // Could not parse a valid transaction amount
        }

        // 3. Extract Remaining Balance (Số dư) if present
        Long balance = null;
        Pattern balancePattern = Pattern.compile("(?:SD|So du|Số dư|balance)[\\s:]*([+\\-]?\\s*[0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,})", Pattern.CASE_INSENSITIVE);
        Matcher balanceMatcher = balancePattern.matcher(fullText);
        if (balanceMatcher.find()) {
            String rawBal = balanceMatcher.group(1);
            if (rawBal != null) {
                try {
                    String clean = rawBal.replaceAll("[^0-9]", "");
                    if (!clean.isEmpty()) balance = Long.parseLong(clean);
                } catch (NumberFormatException ignored) {}
            }
        }

        // 4. Extract Transaction Note/Content (Nội dung)
        String note = "";
        Pattern notePattern = Pattern.compile("(?:ND|Noi dung|Nội dung|Ref|Lời nhắn)[\\s:]*([^.\\n]+)", Pattern.CASE_INSENSITIVE);
        Matcher noteMatcher = notePattern.matcher(fullText);
        if (noteMatcher.find()) {
            String matched = noteMatcher.group(1);
            if (matched != null) note = matched.trim();
        }

        if (note.isEmpty()) {
            Pattern atPattern = Pattern.compile("tại\\s+([^.\\n]+)", Pattern.CASE_INSENSITIVE);
            Matcher atMatcher = atPattern.matcher(fullText);
            if (atMatcher.find()) {
                String matched = atMatcher.group(1);
                if (matched != null) note = "Thanh toán tại " + matched.trim();
            }
        }

        if (note.isEmpty()) {
            note = (title != null && !title.isEmpty()) ? title.trim() : (type.equals("INCOME") ? "Nhận tiền từ " + bankName : "Chi tiêu qua " + bankName);
        }

        return new Result(bankName, type, amount, balance, note);
    }
}
