package com.example.quan_ly_chi_tieu.ui;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import com.example.quan_ly_chi_tieu.R;
import com.example.quan_ly_chi_tieu.data.BankNotification;
import com.example.quan_ly_chi_tieu.data.Category;
import com.example.quan_ly_chi_tieu.data.Wallet;
import com.example.quan_ly_chi_tieu.domain.Money;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class BankNotificationDialogHelper {

    public static boolean isPermissionGranted(Context context) {
        Set<String> packages = NotificationManagerCompat.getEnabledListenerPackages(context);
        return packages.contains(context.getPackageName());
    }

    public static void openPermissionSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        context.startActivity(intent);
    }

    public static void showNotificationsDialog(
            @NonNull Context context,
            @NonNull ExpenseViewModel vm,
            @NonNull List<BankNotification> notifications,
            @NonNull List<Wallet> wallets,
            @NonNull List<Category> categories
    ) {
        if (notifications.isEmpty()) {
            Toast.makeText(context, "Không có thông báo ngân hàng mới.", Toast.LENGTH_SHORT).show();
            return;
        }

        BankNotification item = notifications.get(0); // Process notifications one by one or list them
        LinearLayout form = Ui.form(context);

        TextView header = new TextView(context);
        header.setText("Ngân hàng: " + item.bankName + " (" + (item.type.equals("INCOME") ? "Cộng tiền +" : "Trừ tiền −") + ")");
        header.setTextSize(16);
        header.setTypeface(null, android.graphics.Typeface.BOLD);
        header.setTextColor(Ui.tone(context, item.type.equals("INCOME") ? Ui.INCOME : Ui.EXPENSE));
        form.addView(header);

        TextView amountText = new TextView(context);
        amountText.setText("Số tiền: " + Money.format(item.amount));
        amountText.setTextSize(18);
        amountText.setTypeface(null, android.graphics.Typeface.BOLD);
        form.addView(amountText);

        if (item.balance != null) {
            TextView balText = new TextView(context);
            balText.setText("Số dư còn lại: " + Money.format(item.balance));
            balText.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.muted));
            form.addView(balText);
        }

        TextView timeText = new TextView(context);
        timeText.setText("Thời gian: " + Instant.ofEpochMilli(item.timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        timeText.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.muted));
        form.addView(timeText);

        // Select Wallet
        Spinner walletSpinner = Ui.choice(context, form, "Chọn túi tiền áp dụng", getWalletNames(wallets));
        if (item.walletId != null) {
            for (int i = 0; i < wallets.size(); i++) {
                if (wallets.get(i).id == item.walletId) {
                    walletSpinner.setSelection(i);
                    break;
                }
            }
        }

        // Filter Categories by notification type
        List<Category> filteredCats = new ArrayList<>();
        for (Category c : categories) {
            if (c.type.equals(item.type)) {
                filteredCats.add(c);
            }
        }
        Spinner categorySpinner = Ui.choice(context, form, "Chọn danh mục", getCategoryNames(filteredCats));

        // Note field (allows user to edit or name the transaction)
        EditText noteField = Ui.field(context, form, "Tên/Nội dung chi tiêu", item.note, false);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle("Ghi nhận thông báo " + item.bankName)
                .setView(form)
                .setNegativeButton("Bỏ qua", (dialog, which) -> vm.deleteNotification(item.id))
                .setPositiveButton("Thêm vào giao dịch", null);

        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(-1).setOnClickListener(v -> {
            if (wallets.isEmpty()) {
                Ui.error(context, new IllegalArgumentException("Hãy tạo túi tiền trước."));
                return;
            }
            if (filteredCats.isEmpty()) {
                Ui.error(context, new IllegalArgumentException("Hãy tạo danh mục phù hợp trước."));
                return;
            }

            int wPos = walletSpinner.getSelectedItemPosition();
            int cPos = categorySpinner.getSelectedItemPosition();

            if (wPos < 0 || wPos >= wallets.size()) return;
            if (cPos < 0 || cPos >= filteredCats.size()) return;

            long wId = wallets.get(wPos).id;
            long cId = filteredCats.get(cPos).id;
            String note = noteField.getText().toString().trim();

            vm.processNotification(item.id, wId, cId, note);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static String[] getWalletNames(List<Wallet> wallets) {
        String[] res = new String[wallets.size()];
        for (int i = 0; i < res.length; i++) res[i] = wallets.get(i).name + " (" + Money.format(wallets.get(i).balance) + ")";
        return res;
    }

    private static String[] getCategoryNames(List<Category> categories) {
        String[] res = new String[categories.size()];
        for (int i = 0; i < res.length; i++) res[i] = categories.get(i).name;
        return res;
    }
}
