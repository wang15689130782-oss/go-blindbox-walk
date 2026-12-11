package com.example.go.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.go.R;
import com.example.go.db.AppDb;
import com.example.go.db.Journey;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryFragment extends Fragment {

    private JourneyAdapter adapter;
    private MaterialTextView emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(v, (iv, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, 0);
            return insets;
        });

        RecyclerView rv = v.findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new JourneyAdapter();
        rv.setAdapter(adapter);

        emptyView = v.findViewById(R.id.empty_view);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) reload();
    }

    private void reload() {
        List<Journey> all = AppDb.get(requireContext()).journeyDao().all();
        if (all.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            adapter.submit(null);
        } else {
            emptyView.setVisibility(View.GONE);
            adapter.submit(all);
        }
    }

    class JourneyAdapter extends RecyclerView.Adapter<JourneyAdapter.Holder> {
        private final SimpleDateFormat fmt =
                new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        private List<Journey> data;
        private int expandedPos = -1;

        void submit(List<Journey> data) {
            this.data = data;
            expandedPos = -1;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_journey, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Journey j = data.get(position);
            h.name.setText(j.name);

            String type = "";
            if (j.type != null && !j.type.isEmpty()) {
                String[] parts = j.type.split(";");
                type = parts[parts.length - 1];
            }
            h.type.setText(type);
            h.time.setText(fmt.format(new Date(j.time)));
            h.status.setText(j.arrived ? "已到达" : "未到达");

            h.address.setText(j.address == null ? "" : j.address);
            h.distance.setText("距出发点 " + j.distanceM + " m");
            h.btnArrive.setVisibility(j.arrived ? View.GONE : View.VISIBLE);
            h.btnArrive.setOnClickListener(x -> {
                AppDb.get(requireContext()).journeyDao().markArrived(j.id);
                j.arrived = true;
                notifyItemChanged(position);
                Toast.makeText(getContext(), "已标记到达", Toast.LENGTH_SHORT).show();
            });

            boolean expanded = position == expandedPos;
            h.detail.setVisibility(expanded ? View.VISIBLE : View.GONE);
            h.itemView.setOnClickListener(x -> {
                int old = expandedPos;
                expandedPos = expanded ? -1 : position;
                if (old >= 0 && old != position) notifyItemChanged(old);
                notifyItemChanged(position);
            });
        }

        @Override
        public int getItemCount() {
            return data == null ? 0 : data.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final MaterialTextView name, type, time, status, address, distance;
            final MaterialButton btnArrive;
            final View detail;

            Holder(View v) {
                super(v);
                name = v.findViewById(R.id.j_name);
                type = v.findViewById(R.id.j_type);
                time = v.findViewById(R.id.j_time);
                status = v.findViewById(R.id.j_status);
                address = v.findViewById(R.id.j_address);
                distance = v.findViewById(R.id.j_distance);
                btnArrive = v.findViewById(R.id.j_btn_arrive);
                detail = v.findViewById(R.id.j_detail);
            }
        }
    }
}
