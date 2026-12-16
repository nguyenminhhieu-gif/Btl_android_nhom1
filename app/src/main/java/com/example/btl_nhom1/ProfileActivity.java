package com.example.btl_nhom1;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.btl_nhom1.database.DatabaseHelper;

public class ProfileActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private String currentUsername;
    private int currentUserId;

    private TextView tvProfileFullName, tvProfileUsername, tvProfileUserRole;
    private TextView tvUserWalletCount, tvUserTransactionCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        dbHelper = new DatabaseHelper(this);

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        currentUsername = prefs.getString("username", "admin");
        currentUserId = dbHelper.getUserIdByUsername(currentUsername);

        initViews();
        loadProfileData();
        setupListeners();
    }

    private void initViews() {
        tvProfileFullName = findViewById(R.id.tvProfileFullName);
        tvProfileUsername = findViewById(R.id.tvProfileUsername);
        tvProfileUserRole = findViewById(R.id.tvProfileUserRole);
        tvUserWalletCount = findViewById(R.id.tvUserWalletCount);
        tvUserTransactionCount = findViewById(R.id.tvUserTransactionCount);
    }

    private void loadProfileData() {
        String fullName = dbHelper.getUserFullName(currentUsername);
        tvProfileFullName.setText(fullName);
        tvProfileUsername.setText("@" + currentUsername);
        tvProfileUserRole.setText("Tài khoản cá nhân • Mã số #" + currentUserId);

        int walletCount = dbHelper.getUserWalletCount(currentUserId);
        int transCount = dbHelper.getUserTransactionCount(currentUserId);

        tvUserWalletCount.setText(walletCount + " ví");
        tvUserTransactionCount.setText(transCount + " giao dịch");
    }

    private void setupListeners() {
        findViewById(R.id.btnBackProfile).setOnClickListener(v -> finish());
        findViewById(R.id.btnEditFullName).setOnClickListener(v -> showEditFullNameDialog());
        findViewById(R.id.btnChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.btnLogoutProfile).setOnClickListener(v -> confirmLogout());
    }

    private void showEditFullNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đổi tên hiển thị");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_wallet_edit, null);
        builder.setView(view);

        TextView labelName = view.findViewById(R.id.tv4InputName);
        EditText etName = view.findViewById(R.id.tv4InputName);
        TextView tvLabelMoney = view.findViewById(R.id.tv4InputMoney);
        EditText etMoney = view.findViewById(R.id.tv4InputMoney);

        // Re-use input field
        etName.setHint("Nhập họ và tên mới...");
        etName.setText(dbHelper.getUserFullName(currentUsername));

        // Hide unnecessary fields from reused layout
        if (tvLabelMoney != null) tvLabelMoney.setVisibility(View.GONE);
        if (etMoney != null) etMoney.setVisibility(View.GONE);

        builder.setPositiveButton("Lưu", (dialog, which) -> {
            String newName = etName.getText().toString().trim();
            if (newName.isEmpty()) {
                Toast.makeText(this, "Tên hiển thị không được để trống!", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean success = dbHelper.updateUserFullName(currentUsername, newName);
            if (success) {
                Toast.makeText(this, "Đã cập nhật tên hiển thị thành công!", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                loadProfileData();
            } else {
                Toast.makeText(this, "Lỗi khi cập nhật tên!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Đổi mật khẩu tài khoản");

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_category_edit, null);
        builder.setView(view);

        EditText etOldPass = view.findViewById(R.id.tv4InputName);
        View radioGroup = view.findViewById(R.id.tv4InputType);
        if (radioGroup != null) radioGroup.setVisibility(View.GONE);

        etOldPass.setHint("Nhập mật khẩu hiện tại");
        etOldPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);

        EditText etNewPass = new EditText(this);
        etNewPass.setHint("Nhập mật khẩu mới");
        etNewPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etNewPass.setPadding(36, 24, 36, 24);
        etNewPass.setTextColor(android.graphics.Color.parseColor("#0F172A"));
        etNewPass.setBackgroundResource(R.drawable.bg_input_box);

        ((android.widget.LinearLayout) view.findViewById(R.id.tv4InputName).getParent()).addView(etNewPass);

        builder.setPositiveButton("Đổi mật khẩu", (dialog, which) -> {
            String oldPass = etOldPass.getText().toString().trim();
            String newPass = etNewPass.getText().toString().trim();

            if (oldPass.isEmpty() || newPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean success = dbHelper.updateUserPassword(currentUsername, oldPass, newPass);
            if (success) {
                Toast.makeText(this, "Đã đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Mật khẩu hiện tại không đúng!", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Hủy", null);
        builder.show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận đăng xuất")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản không?")
                .setPositiveButton("Đăng xuất", (dialog, which) -> {
                    SharedPreferences.Editor editor = getSharedPreferences("AppPrefs", MODE_PRIVATE).edit();
                    editor.putBoolean("is_logged_in", false);
                    editor.remove("username");
                    editor.apply();

                    Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}
