package com.coderonov.serhelp;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.List;

public class AddEditServerActivity extends BaseActivity {

    private TextInputEditText etName, etHost, etPort, etUsername, etPassword, etDescription;
    private String editId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_server);

        etName = findViewById(R.id.etName);
        etHost = findViewById(R.id.etHost);
        etPort = findViewById(R.id.etPort);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        etDescription = findViewById(R.id.etDescription);
        MaterialButton btnSave = findViewById(R.id.btnSave);
        ImageView btnBack = findViewById(R.id.btnBack);
        ImageView btnDelete = findViewById(R.id.btnDelete);
        TextView tvTitle = findViewById(R.id.tvTitle);

        btnBack.setOnClickListener(v -> finish());

        editId = getIntent().getStringExtra("server_id");
        if (editId != null) {
            tvTitle.setText(R.string.editing);
            btnDelete.setVisibility(android.view.View.VISIBLE);
            ServerModel s = ServerStorage.findById(this, editId);
            if (s != null) {
                etName.setText(s.getName());
                etHost.setText(s.getHost());
                etPort.setText(String.valueOf(s.getPort()));
                etUsername.setText(s.getUsername());
                etPassword.setText(s.getPassword());
                etDescription.setText(s.getDescription());
            }
            btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.confirm_delete)
                        .setMessage(R.string.confirm_delete_msg)
                        .setPositiveButton(R.string.delete, (d, w) -> {
                            ServerStorage.delete(this, editId);
                            finish();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        }

        btnSave.setOnClickListener(v -> saveServer());
    }

    private void saveServer() {
        String name = getText(etName);
        String host = getText(etHost);
        String portStr = getText(etPort);
        String user = getText(etUsername);
        String pass = getText(etPassword);
        String desc = getText(etDescription);

        if (host.isEmpty()) { etHost.setError(getString(R.string.required_field)); return; }
        if (user.isEmpty()) { etUsername.setError(getString(R.string.required_field)); return; }
        if (pass.isEmpty()) { etPassword.setError(getString(R.string.required_field)); return; }

        int port = 22;
        try { port = Integer.parseInt(portStr); } catch (Exception ignored) {}

        if (name.isEmpty()) name = host;

        if (editId != null) {
            ServerModel s = ServerStorage.findById(this, editId);
            if (s != null) {
                s.setName(name); s.setHost(host); s.setPort(port);
                s.setUsername(user); s.setPassword(pass); s.setDescription(desc);
                ServerStorage.update(this, s);
            }
        } else {
            ServerModel s = new ServerModel(name, host, port, user, pass, desc);
            List<ServerModel> list = ServerStorage.load(this);
            list.add(s);
            ServerStorage.save(this, list);
        }
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private String getText(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
