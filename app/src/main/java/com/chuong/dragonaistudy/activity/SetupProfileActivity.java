package com.chuong.dragonaistudy.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import com.chuong.dragonaistudy.R;
import com.chuong.dragonaistudy.data.DatabaseHelper;
import com.chuong.dragonaistudy.data.UserPreferences;
import com.chuong.dragonaistudy.model.User;
import com.chuong.dragonaistudy.network.UserService;
import com.chuong.dragonaistudy.utils.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class SetupProfileActivity extends BaseActivity {

    private TextInputEditText etName;
    private Spinner spinnerLevel;
    private ChipGroup chipGroupSubjects;
    private RadioGroup rgStyle;
    private MaterialButton btnComplete, btnSkip;

    private String googleId, email, initialName;
    private DatabaseHelper db;
    private UserPreferences prefs;
    private UserService userService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup_profile);

        Intent intent = getIntent();
        googleId = intent.getStringExtra("google_id");
        email = intent.getStringExtra("email");
        initialName = intent.getStringExtra("name");

        initViews();
        setupSpinner();
        setupChips();

        if (initialName != null) {
            etName.setText(initialName);
        }
        rgStyle.check(R.id.rbStyleDetailed);

        db = new DatabaseHelper(this);
        prefs = new UserPreferences(this);
        userService = new UserService();

        btnComplete.setOnClickListener(v -> saveAndFinish(false));
        btnSkip.setOnClickListener(v -> saveAndFinish(true));
    }

    private void initViews() {
        etName = findViewById(R.id.etName);
        spinnerLevel = findViewById(R.id.spinnerLevel);
        chipGroupSubjects = findViewById(R.id.chipGroupSubjects);
        rgStyle = findViewById(R.id.rgStyle);
        btnComplete = findViewById(R.id.btnComplete);
        btnSkip = findViewById(R.id.btnSkip);
    }

    private void setupSpinner() {
        String[] levels = {"Lop 6", "Lop 7", "Lop 8", "Lop 9", "Lop 10", "Lop 11", "Lop 12", "Dai hoc"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, levels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLevel.setAdapter(adapter);
    }

    private void setupChips() {
        String[] subjects = {"Toan hoc", "Vat ly", "Hoa hoc", "Tieng Anh", "Ngu van", "Sinh hoc", "Lich su", "Dia ly", "Tin hoc"};
        for (String sub : subjects) {
            Chip chip = new Chip(this);
            chip.setText(sub);
            chip.setCheckable(true);
            chip.setChipBackgroundColorResource(android.R.color.transparent);
            chip.setChipStrokeColor(android.content.res.ColorStateList.valueOf(0xFF60A5FA));
            chip.setChipStrokeWidth(2f);
            chip.setTextColor(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(0x3360A5FA));
                } else {
                    chip.setChipBackgroundColorResource(android.R.color.transparent);
                }
            });
            chipGroupSubjects.addView(chip);
        }
    }

    private void saveAndFinish(boolean isSkip) {
        if (googleId == null || googleId.isEmpty()) {
            Toast.makeText(this, "Thieu thong tin dang nhap.", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String level = isSkip ? "Lop 12" : spinnerLevel.getSelectedItem().toString();

        List<String> selectedSubjects = new ArrayList<>();
        if (!isSkip) {
            for (int i = 0; i < chipGroupSubjects.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupSubjects.getChildAt(i);
                if (chip.isChecked()) {
                    selectedSubjects.add(chip.getText().toString());
                }
            }
        }

        String style = "Chi tiet";
        String aiMode = Constants.MODE_BALANCED;
        if (!isSkip) {
            int selectedStyleId = rgStyle.getCheckedRadioButtonId();
            if (selectedStyleId == R.id.rbStyleShort) {
                style = "Ngan gon";
                aiMode = Constants.MODE_FAST;
            } else if (selectedStyleId == R.id.rbStyleSteps) {
                style = "Tung buoc";
                aiMode = Constants.MODE_SMART;
            }
        }

        if (name.isEmpty()) {
            name = initialName != null ? initialName : getString(R.string.default_user_name);
        }

        User user = new User(googleId, email, name);
        user.setLevel(level);
        user.setStyle(style);
        user.setSubjects(selectedSubjects);

        db.saveUser(user);
        prefs.saveWithSubjects(level, style, String.join(", ", selectedSubjects));
        prefs.saveAiMode(aiMode);
        saveUserSession(user);

        setButtonsEnabled(false);
        userService.syncUserToFirestore(user, new UserService.UserCallback() {
            @Override
            public void onSuccess(User syncedUser) {
                Toast.makeText(SetupProfileActivity.this,
                        isSkip ? "Da dung cau hinh mac dinh." : "Thiet lap hoan tat.",
                        Toast.LENGTH_SHORT).show();
                startActivity(new Intent(SetupProfileActivity.this, LobbyActivity.class));
                finish();
            }

            @Override
            public void onError(String message) {
                setButtonsEnabled(true);
                Toast.makeText(SetupProfileActivity.this, "Loi dong bo: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveUserSession(User user) {
        getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).edit()
                .putString(Constants.KEY_USER_ID, user.getId())
                .putString(Constants.KEY_LEVEL, user.getLevel())
                .putString(Constants.KEY_STYLE, user.getStyle())
                .apply();
    }

    private void setButtonsEnabled(boolean enabled) {
        btnComplete.setEnabled(enabled);
        btnSkip.setEnabled(enabled);
    }
}
