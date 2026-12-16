package com.example.btl_nhom1;

import android.database.SQLException;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.btl_nhom1.database.DatabaseHelper;
import com.example.btl_nhom1.WalletStore.CategoryRow;
import com.example.btl_nhom1.WalletStore.WalletRow;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Chức năng 7 và 8 của thành viên 4. */
public class WalletFragment extends Fragment {
    private final NumberFormat money = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    private DatabaseHelper helper;
    private WalletStore store;
    private RadioGroup tabs, categoryTypes;
    private LinearLayout rows;
    private TextView total, caption, title, add, empty;
    private View transfer;
    private ScrollView scroll;
    private AlertDialog activeDialog;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle state) {
        return inflater.inflate(R.layout.fragment_wallet, parent, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        super.onViewCreated(view, state);
        view.findViewById(R.id.tv4Back).setOnClickListener(v -> requireActivity().finish());
        helper = new DatabaseHelper(requireContext());
        store = new WalletStore(helper.getWritableDatabase(), helper.getCurrentUserId());
        tabs = view.findViewById(R.id.tv4Tabs);
        categoryTypes = view.findViewById(R.id.tv4Types);
        rows = view.findViewById(R.id.tv4Rows);
        scroll = view.findViewById(R.id.tv4Scroll);
        caption = view.findViewById(R.id.tv4Caption);
        total = view.findViewById(R.id.tv4Total);
        title = view.findViewById(R.id.tv4Title);
        add = view.findViewById(R.id.tv4Add);
        empty = view.findViewById(R.id.tv4Empty);
        transfer = view.findViewById(R.id.tv4Transfer);
        tabs.setOnCheckedChangeListener((group, id) -> showFromTop());
        categoryTypes.setOnCheckedChangeListener((group, id) -> showFromTop());
        add.setOnClickListener(v -> {
            if (isWalletTab()) editWallet(null);
            else editCategory(null);
        });
        transfer.setOnClickListener(v -> transferDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (store != null) refresh();
    }

    private boolean isWalletTab() {
        return tabs.getCheckedRadioButtonId() == R.id.tv4WalletTab;
    }

    private String type() {
        return categoryTypes.getCheckedRadioButtonId() == R.id.tv4Income
                ? WalletStore.INCOME : WalletStore.EXPENSE;
    }

    private String format(double value) {
        return money.format(value) + " đ";
    }

    private void showFromTop() {
        refresh();
        scroll.scrollTo(0, 0);
    }

    private void refresh() {
        rows.removeAllViews();
        boolean wallets = isWalletTab();
        transfer.setVisibility(wallets ? View.VISIBLE : View.GONE);
        categoryTypes.setVisibility(wallets ? View.GONE : View.VISIBLE);
        add.setText(wallets ? "＋ Thêm ví" : "＋ Thêm danh mục");
        double sum = 0;
        if (wallets) {
            caption.setText("Tổng số dư các ví");
            title.setText("Ví của tôi");
            empty.setText("Bạn chưa có ví. Nhấn Thêm ví để tạo ví đầu tiên.");
            for (WalletRow w : store.wallets()) {
                sum += w.balance;
                View row = addRow(w.name, format(w.balance), "Ban đầu  " + format(w.opening),
                        R.drawable.ic_wallet, R.color.primary_dark);
                row.findViewById(R.id.tv4Edit).setOnClickListener(v -> editWallet(w));
                row.findViewById(R.id.tv4Delete).setVisibility(View.GONE);
            }
        } else {
            boolean income = WalletStore.INCOME.equals(type());
            caption.setText(income ? "Tổng thu từ trước đến nay" : "Tổng chi từ trước đến nay");
            title.setText(income ? "Khoản thu" : "Khoản chi");
            empty.setText("Nhóm này chưa có danh mục. Nhấn Thêm danh mục để bắt đầu.");
            for (CategoryRow c : store.categories(type())) {
                sum += c.total;
                View row = addRow(c.name, format(c.total), c.count + " giao dịch",
                        income ? R.drawable.tv4_income : R.drawable.tv4_expense,
                        income ? R.color.tv4_green : R.color.tv4_red);
                row.findViewById(R.id.tv4Edit).setOnClickListener(v -> editCategory(c));
                View delete = row.findViewById(R.id.tv4Delete);
                delete.setContentDescription("Xóa " + c.name);
                delete.setOnClickListener(v -> confirmDelete(c));
            }
        }
        total.setText(format(sum));
        empty.setVisibility(rows.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private View addRow(String name, String value, String subtitle, int icon, int color) {
        View row = getLayoutInflater().inflate(R.layout.item_wallet_entry, rows, false);
        TextView nameView = row.findViewById(R.id.tv4Name);
        TextView amount = row.findViewById(R.id.tv4Amount);
        TextView detail = row.findViewById(R.id.tv4Detail);
        ImageView image = row.findViewById(R.id.tv4Icon);
        image.setImageResource(icon);
        image.setColorFilter(ContextCompat.getColor(requireContext(), color));
        nameView.setText(name);
        amount.setText(value);
        amount.setTextColor(ContextCompat.getColor(requireContext(), color));
        detail.setText(subtitle);
        row.findViewById(R.id.tv4Edit).setContentDescription("Sửa " + name);
        rows.addView(row);
        return row;
    }

    private void editWallet(WalletRow wallet) {
        View form = getLayoutInflater().inflate(R.layout.dialog_wallet_edit, null);
        EditText name = form.findViewById(R.id.tv4InputName);
        EditText opening = form.findViewById(R.id.tv4InputMoney);
        if (wallet != null) {
            name.setText(wallet.name);
            opening.setText(String.valueOf(Math.round(wallet.opening)));
        }
        showForm(wallet == null ? "Thêm ví" : "Sửa ví", form, "Lưu", () -> {
            long value = WalletRules.parseMoney(opening.getText().toString());
            store.saveWallet(wallet == null ? 0 : wallet.id, name.getText().toString(), value);
        }, wallet == null ? "Đã thêm ví" : "Đã cập nhật ví");
    }

    private void editCategory(CategoryRow category) {
        View form = getLayoutInflater().inflate(R.layout.dialog_category_edit, null);
        EditText name = form.findViewById(R.id.tv4InputName);
        RadioGroup group = form.findViewById(R.id.tv4InputType);
        if (category != null) name.setText(category.name);
        String initial = category == null ? type() : category.type;
        group.check(WalletStore.INCOME.equals(initial) ? R.id.tv4ChooseIncome : R.id.tv4ChooseExpense);
        showForm(category == null ? "Thêm danh mục" : "Sửa danh mục", form, "Lưu", () -> {
            boolean income = group.getCheckedRadioButtonId() == R.id.tv4ChooseIncome;
            store.saveCategory(category == null ? 0 : category.id, name.getText().toString(),
                    income ? WalletStore.INCOME : WalletStore.EXPENSE);
            categoryTypes.check(income ? R.id.tv4Income : R.id.tv4Expense);
        }, category == null ? "Đã thêm danh mục" : "Đã cập nhật danh mục");
    }

    private void confirmDelete(CategoryRow category) {
        activeDialog = new AlertDialog.Builder(requireContext())
                .setTitle("Xóa danh mục?")
                .setMessage("Bạn có muốn xóa danh mục “" + category.name + "” không?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, which) -> {
                    try {
                        store.deleteCategory(category.id);
                        refresh();
                        message("Đã xóa danh mục");
                    } catch (IllegalArgumentException e) {
                        message(e.getMessage());
                    } catch (SQLException e) {
                        message("Không thể xóa danh mục. Vui lòng thử lại.");
                    }
                }).show();
    }

    private void transferDialog() {
        List<WalletRow> wallets = store.wallets();
        if (wallets.size() < 2) {
            message("Cần ít nhất hai ví để chuyển tiền.");
            return;
        }
        View form = getLayoutInflater().inflate(R.layout.dialog_wallet_transfer, null);
        Spinner from = form.findViewById(R.id.tv4From);
        Spinner to = form.findViewById(R.id.tv4To);
        EditText amount = form.findViewById(R.id.tv4InputMoney);
        List<String> options = new ArrayList<>();
        for (WalletRow w : wallets) options.add(w.name + "  ·  " + format(w.balance));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        from.setAdapter(adapter);
        to.setAdapter(adapter);
        to.setSelection(1);
        showForm("Chuyển giữa các ví", form, "Chuyển", () -> {
            int source = from.getSelectedItemPosition();
            int target = to.getSelectedItemPosition();
            if (source < 0 || target < 0) throw new IllegalArgumentException("Vui lòng chọn đủ hai ví.");
            store.transfer(wallets.get(source).id, wallets.get(target).id,
                    WalletRules.parseMoney(amount.getText().toString()));
        }, "Đã chuyển tiền giữa hai ví");
    }

    // Chỉ đóng biểu mẫu sau khi đã lưu thành công, không mất dữ liệu khi nhập sai.
    private void showForm(String heading, View form, String action, Runnable save, String success) {
        TextView error = form.findViewById(R.id.tv4Error);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(heading).setView(form)
                .setNegativeButton("Hủy", null).setPositiveButton(action, null).create();
        activeDialog = dialog;
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                save.run();
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage());
                error.setVisibility(View.VISIBLE);
                return;
            } catch (SQLException e) {
                error.setText("Không lưu được dữ liệu. Vui lòng thử lại.");
                error.setVisibility(View.VISIBLE);
                return;
            }
            dialog.dismiss();
            refresh();
            message(success);
        });
    }

    private void message(String text) {
        Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        if (activeDialog != null) activeDialog.dismiss();
        activeDialog = null;
        if (helper != null) helper.close();
        helper = null;
        store = null;
        tabs = categoryTypes = null;
        rows = null;
        scroll = null;
        total = caption = title = add = empty = null;
        transfer = null;
        super.onDestroyView();
    }
}
