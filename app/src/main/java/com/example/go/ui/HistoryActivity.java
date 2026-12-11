package com.example.go.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.go.R;
import com.example.go.db.AppDb;
import com.example.go.db.Journey;
import com.google.android.material.textview.MaterialTextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private JourneyAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("足迹");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new JourneyAdapter();
        rv.setAdapter(adapter);

        MaterialTextView empty = findViewById(R.id.empty_view);
        List<Journey> all = AppDb.get(this).journeyDao().all();
        if (all.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
        } else {
            empty.setVisibility(View.GONE);
            adapter.submit(all);
        }
    }

    static class JourneyAdapter extends RecyclerView.Adapter<JourneyAdapter.Holder> {
        private final SimpleDateFormat fmt =
                new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        private List<Journey> data;

        void submit(List<Journey> data) {
            this.data = data;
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
            h.time.setText(fmt.format(new Date(j.time)));

        }

        @Override
        public int getItemCount() {
            return data == null ? 0 : data.size();
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView name, time;
            Holder(View v) {
                super(v);
                name = v.findViewById(R.id.j_name);
                time = v.findViewById(R.id.j_time);
            }
        }
    }
}
