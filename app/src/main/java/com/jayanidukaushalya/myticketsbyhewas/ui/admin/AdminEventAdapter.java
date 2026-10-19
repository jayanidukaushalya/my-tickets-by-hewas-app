package com.jayanidukaushalya.myticketsbyhewas.ui.admin;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Event;
import com.jayanidukaushalya.myticketsbyhewas.databinding.ItemAdminEventCardBinding;
import com.jayanidukaushalya.myticketsbyhewas.ui.events.EventAdapter;
import com.jayanidukaushalya.myticketsbyhewas.ui.events.EventScheduleFormatter;

import java.util.ArrayList;
import java.util.List;

public class AdminEventAdapter extends RecyclerView.Adapter<AdminEventAdapter.AdminEventViewHolder> {

    private final List<Event> events = new ArrayList<>();
    private final EventAdapter.OnEventClickListener listener;

    public AdminEventAdapter(EventAdapter.OnEventClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Event> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminEventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminEventCardBinding binding = ItemAdminEventCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new AdminEventViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminEventViewHolder holder, int position) {
        holder.bind(events.get(position));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    class AdminEventViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminEventCardBinding binding;

        AdminEventViewHolder(ItemAdminEventCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Event event) {
            binding.textEventTitle.setText(event.getName());

            String category = event.getEventType();
            if (category == null || category.isEmpty()) category = event.getScheduleType();
            binding.chipCategory.setText(category != null ? category.replace("_", " ") : "");

            binding.textEventDate.setText(
                    EventScheduleFormatter.formatDateTimeDisplay(
                            event.getFirstDate(),
                            event.getLastDate(),
                            event.getFirstStartTime()));

            String venue = event.getVenueName();
            binding.textEventVenue.setText(venue != null ? venue : "");

            Glide.with(binding.imageEventBanner.getContext())
                    .load(event.getImage())
                    .placeholder(R.drawable.ic_event_placeholder)
                    .centerCrop()
                    .into(binding.imageEventBanner);

            binding.getRoot().setOnClickListener(v -> listener.onEventClick(event));
        }
    }
}
