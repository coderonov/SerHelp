package com.coderonov.serhelp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BaseActivity {

    private RecyclerView rv;
    private ServerAdapter adapter;
    private List<ServerModel> servers = new ArrayList<>();
    private View emptyState;
    private TextView tvCount;
    private SwipeRefreshLayout swipe;
    private Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rv = findViewById(R.id.rvServers);
        emptyState = findViewById(R.id.emptyState);
        tvCount = findViewById(R.id.tvServerCount);
        swipe = findViewById(R.id.swipeRefresh);
        FloatingActionButton fab = findViewById(R.id.fabAdd);

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ServerAdapter(servers, server -> {
            Intent i = new Intent(this, ServerDetailActivity.class);
            i.putExtra("server_id", server.getId());
            startActivity(i);
        });
        rv.setAdapter(adapter);

        fab.setOnClickListener(v -> startActivity(new Intent(this, AddEditServerActivity.class)));

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(RecyclerView r, int dx, int dy) {
                if (dy > 0) fab.hide(); else if (dy < 0) fab.show();
            }
        });

        swipe.setColorSchemeColors(0xFF3B82F6);
        swipe.setProgressBackgroundColorSchemeColor(0xFF0F1419);
        swipe.setOnRefreshListener(() -> {
            loadServers();
            checkAllServers();
        });

        loadServers();
        checkAllServers();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadServers();
        if (SettingsActivity.isAutoConnect(this)) {
            checkAllServers();
        }
    }

    private void loadServers() {
        servers = ServerStorage.load(this);
        adapter.updateList(servers);

        if (servers.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
            tvCount.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
            tvCount.setVisibility(View.VISIBLE);
            tvCount.setText(getString(R.string.servers_count, servers.size()));
        }
        swipe.setRefreshing(false);
    }

    private void checkAllServers() {
        for (int i = 0; i < servers.size(); i++) {
            ServerModel s = servers.get(i);
            s.setStatus(ServerModel.STATUS_CONNECTING);
            s.setStatusText(getString(R.string.checking));
        }
        adapter.notifyDataSetChanged();

        for (int i = 0; i < servers.size(); i++) {
            final ServerModel s = servers.get(i);
            final int idx = i;

            SshManager.quickCheck(s.getHost(), s.getPort(), s.getUsername(), s.getPassword(),
                    "uptime -p 2>/dev/null || echo online",
                    new SshManager.CommandCallback() {
                        @Override
                        public void onOutput(String output) {
                            handler.post(() -> {
                                s.setStatus(ServerModel.STATUS_ONLINE);
                                String up = output.trim();
                                if (up.startsWith("up ")) {
                                    s.setStatusText(up);
                                } else {
                                    s.setStatusText(getString(R.string.online));
                                }
                                adapter.notifyItemChanged(idx);
                            });
                        }

                        @Override
                        public void onError(String error) {
                            handler.post(() -> {
                                s.setStatus(ServerModel.STATUS_OFFLINE);
                                s.setStatusText(getString(R.string.unavailable));
                                adapter.notifyItemChanged(idx);
                            });
                        }
                    });
        }
    }
}