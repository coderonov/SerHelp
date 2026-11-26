package com.coderonov.serhelp;

import android.animation.ObjectAnimator;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class ProcessAdapter extends RecyclerView.Adapter<ProcessAdapter.VH> {

    public static class ProcessItem {
        public final String pid;
        public final String name;
        public final String cpuLabel;
        public final String memLabel;
        public final int cpuPercent;
        public final float cpuSort;
        public final float memSort;

        public ProcessItem(String pid, String name, String cpuLabel, String memLabel,
                           int cpuPercent, float cpuSort, float memSort) {
            this.pid = pid;
            this.name = name;
            this.cpuLabel = cpuLabel;
            this.memLabel = memLabel;
            this.cpuPercent = cpuPercent;
            this.cpuSort = cpuSort;
            this.memSort = memSort;
        }
    }

    private final List<ProcessItem> items = new ArrayList<>();
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator();

    public void updateList(List<ProcessItem> newItems) {
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return items.size(); }
            @Override public int getNewListSize() { return newItems.size(); }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return items.get(oldPos).pid.equals(newItems.get(newPos).pid);
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                ProcessItem o = items.get(oldPos);
                ProcessItem n = newItems.get(newPos);
                return o.name.equals(n.name)
                        && o.cpuLabel.equals(n.cpuLabel)
                        && o.memLabel.equals(n.memLabel)
                        && o.cpuPercent == n.cpuPercent;
            }
        });
        items.clear();
        items.addAll(newItems);
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_process, parent, false);
        v.setBackgroundResource(R.drawable.bg_glass_stat);
        int padH = Math.round(12 * parent.getResources().getDisplayMetrics().density);
        int padV = Math.round(10 * parent.getResources().getDisplayMetrics().density);
        v.setPadding(padH, padV, padH, padV);
        RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(6 * parent.getResources().getDisplayMetrics().density);
        v.setLayoutParams(lp);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ProcessItem item = items.get(position);
        h.tvName.setText(item.name);
        h.tvPid.setText("PID " + item.pid);
        h.tvCpu.setText("CPU " + item.cpuLabel);
        h.tvMem.setText("RAM " + item.memLabel);

        int color = item.cpuPercent >= 70 ? 0xFFFB7185 : (item.cpuPercent >= 30 ? 0xFFFBBF24 : 0xFF4ADE80);
        h.tvCpu.setTextColor(color);
        h.bar.setProgressTintList(ColorStateList.valueOf(color));

        int cur = h.bar.getProgress();
        if (cur != item.cpuPercent) {
            ObjectAnimator anim = ObjectAnimator.ofInt(h.bar, "progress", cur, item.cpuPercent);
            anim.setDuration(350);
            anim.setInterpolator(DECEL);
            anim.start();
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvPid, tvCpu, tvMem;
        final ProgressBar bar;

        VH(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvProcName);
            tvPid = v.findViewById(R.id.tvProcPid);
            tvCpu = v.findViewById(R.id.tvProcCpu);
            tvMem = v.findViewById(R.id.tvProcMem);
            bar = v.findViewById(R.id.progressProcCpu);
        }
    }
}
