package com.example.quan_ly_chi_tieu.service;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.BankParser;
import java.util.List;
import java.util.concurrent.Executors;

public class BankNotificationService extends NotificationListenerService {
    private static final String TAG = "BankNotificationSvc";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();

        // 1. Filter by banking app package name immediately (Battery & Privacy Optimization)
        if (!BankParser.isBankPackage(pkg)) {
            return;
        }

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        CharSequence titleSeq = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textSeq = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence bigTextSeq = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);

        String title = titleSeq != null ? titleSeq.toString() : "";
        String text = bigTextSeq != null ? bigTextSeq.toString() : (textSeq != null ? textSeq.toString() : "");

        // 2. Parse using Regex
        BankParser.Result parsed = BankParser.parse(pkg, title, text);
        if (parsed == null) {
            return;
        }

        Log.d(TAG, "Parsed notification from " + parsed.bankName + ": " + parsed.type + " " + parsed.amount + "đ. Note: " + parsed.note);

        // 3. Save directly to Room/SQLite on a background thread
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                AppDatabase db = AppDatabase.get(getApplicationContext());
                ExpenseDao dao = db.dao();

                // Find matching wallet (e.g. Wallet named "VCB", "MB Bank", "MoMo" or matching bankName)
                List<Wallet> wallets = dao.getWalletsSync();
                Long matchedWalletId = null;
                Wallet matchedWallet = null;

                if (wallets != null) {
                    for (Wallet w : wallets) {
                        if (w.name != null && (w.name.equalsIgnoreCase(parsed.bankName)
                                || w.name.toLowerCase().contains(parsed.bankName.toLowerCase())
                                || parsed.bankName.toLowerCase().contains(w.name.toLowerCase()))) {
                            matchedWalletId = w.id;
                            matchedWallet = w;
                            break;
                        }
                    }
                }

                // If balance was extracted from notification and a matched wallet exists, update balance
                if (matchedWallet != null && parsed.amount > 0 && parsed.balance != null && parsed.balance >= 0) {
                    try {
                        dao.setBalance(matchedWallet.id, parsed.balance);
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to update wallet balance from notification", e);
                    }
                }

                // Create BankNotification entity and save to DB
                BankNotification item = new BankNotification();
                item.packageName = pkg;
                item.bankName = parsed.bankName;
                item.type = parsed.type;
                item.amount = parsed.amount;
                item.balance = parsed.balance;
                item.note = parsed.note;
                item.rawContent = (title + " - " + text).trim();
                item.timestamp = System.currentTimeMillis();
                item.walletId = matchedWalletId;
                item.isProcessed = false;

                dao.insertBankNotification(item);
            } catch (Exception e) {
                Log.e(TAG, "Error saving bank notification", e);
            }
        });
    }
}
