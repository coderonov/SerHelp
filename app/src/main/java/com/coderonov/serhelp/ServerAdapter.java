package com.coderonov.serhelp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ServerAdapter extends RecyclerView.Adapter<ServerAdapter.VH> {

    public interface OnItemClick { void onClick(ServerModel server); }

    private List<ServerModel> items;
    private OnItemClick listener;
    private int lastAnimatedPos = -1;

    public ServerAdapter(List<ServerModel> items, OnItemClick listener) {
        this.items = items;
        this.listener = listener;
    }

    public void updateList(List<ServerModel> newItems) {
        this.items = newItems;
        this.lastAnimatedPos = -1;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_server, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        ServerModel s = items.get(pos);
        h.tvName.setText(s.getName() != null && !s.getName().isEmpty() ? s.getName() : s.getHost());
        h.tvHost.setText(s.getUsername() + "@" + s.getHost() + ":" + s.getPort());

        if (s.getDescription() != null && !s.getDescription().isEmpty()) {
            h.tvDesc.setVisibility(View.VISIBLE);
            h.tvDesc.setText(s.getDescription());
        } else {
            h.tvDesc.setVisibility(View.GONE);
        }

        int status = s.getStatus();
        if (status == ServerModel.STATUS_ONLINE) {
            h.dot.setBackgroundResource(R.drawable.bg_status_online);
            h.cardRoot.setBackgroundResource(R.drawable.bg_glass_card_online);
            h.iconBg.setBackgroundResource(R.drawable.bg_icon_circle_online);
            h.tvStatus.setVisibility(View.VISIBLE);
            h.tvStatus.setText(s.getStatusText() != null && !s.getStatusText().isEmpty()
                    ? s.getStatusText() : h.itemView.getContext().getString(R.string.connected));
            h.tvStatus.setTextColor(0xFF4ADE80);
        } else if (status == ServerModel.STATUS_CONNECTING) {
            h.dot.setBackgroundResource(R.drawable.bg_status_connecting);
            h.cardRoot.setBackgroundResource(R.drawable.bg_glass_card);
            h.iconBg.setBackgroundResource(R.drawable.bg_icon_circle);
            h.tvStatus.setVisibility(View.VISIBLE);
            h.tvStatus.setText(R.string.connecting);
            h.tvStatus.setTextColor(0xFFFBBF24);
        } else if (status == ServerModel.STATUS_OFFLINE) {
            h.dot.setBackgroundResource(R.drawable.bg_status_offline);
            h.cardRoot.setBackgroundResource(R.drawable.bg_glass_card);
            h.iconBg.setBackgroundResource(R.drawable.bg_icon_circle);
            h.tvStatus.setVisibility(View.VISIBLE);
            h.tvStatus.setText(R.string.unavailable);
            h.tvStatus.setTextColor(0xFFFB7185);
        } else {
            h.dot.setBackgroundResource(R.drawable.bg_status_offline);
            h.cardRoot.setBackgroundResource(R.drawable.bg_glass_card);
            h.iconBg.setBackgroundResource(R.drawable.bg_icon_circle);
            h.tvStatus.setVisibility(View.GONE);
        }

        h.cardRoot.setOnClickListener(v -> listener.onClick(s));

        int adapterPos = h.getBindingAdapterPosition();
        if (adapterPos > lastAnimatedPos) {
            h.itemView.setAlpha(0f);
            h.itemView.setTranslationY(24f);
            h.itemView.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(260)
                    .setStartDelay(Math.min(adapterPos, 6) * 35L)
                    .start();
            lastAnimatedPos = adapterPos;
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        LinearLayout cardRoot;
        View dot, iconBg;
        TextView tvName, tvHost, tvStatus, tvDesc;
        VH(View v) {
            super(v);
            cardRoot = v.findViewById(R.id.cardRoot);
            dot = v.findViewById(R.id.viewStatusDot);
            iconBg = v.findViewById(R.id.viewIconBg);
            tvName = v.findViewById(R.id.tvServerName);
            tvHost = v.findViewById(R.id.tvServerHost);
            tvStatus = v.findViewById(R.id.tvServerStatus);
            tvDesc = v.findViewById(R.id.tvServerDesc);
        }
    }
}
