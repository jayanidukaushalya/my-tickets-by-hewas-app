package com.jayanidukaushalya.myticketsbyhewas.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Event;
import com.jayanidukaushalya.myticketsbyhewas.databinding.FragmentAdminEventsBinding;
import com.jayanidukaushalya.myticketsbyhewas.ui.events.EventAdapter;
import com.jayanidukaushalya.myticketsbyhewas.viewmodel.AdminViewModel;

import java.util.List;

public class AdminEventsFragment extends Fragment implements EventAdapter.OnEventClickListener {

    private FragmentAdminEventsBinding binding;
    private AdminViewModel adminViewModel;
    private AdminEventAdapter adapter;
    private LinearLayoutManager layoutManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminEventsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminViewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);

        setupRecyclerView();
        setupToolbar();
        observeViewModel();

        // Load events once we’re on this screen.
        adminViewModel.loadAdminActiveEvents();
    }

    private void setupRecyclerView() {
        adapter = new AdminEventAdapter(this);
        layoutManager = new LinearLayoutManager(requireContext());
        binding.recyclerEvents.setLayoutManager(layoutManager);
        binding.recyclerEvents.setAdapter(adapter);
        binding.recyclerEvents.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0) return;
                int total = layoutManager.getItemCount();
                int lastVisible = layoutManager.findLastVisibleItemPosition();
                if (!adminViewModel.isAdminEventsLastPage() && lastVisible >= total - 3) {
                    adminViewModel.loadNextAdminActiveEventsPage();
                }
            }
        });
    }

    private void setupToolbar() {
        binding.toolbar.setTitle(getString(R.string.title_admin_events));
        binding.toolbar.inflateMenu(R.menu.menu_admin_events);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                adminViewModel.signOut();
                NavController nav = Navigation.findNavController(requireView());
                nav.popBackStack(R.id.nav_admin, false);
                return true;
            }
            return false;
        });
    }

    private void observeViewModel() {
        adminViewModel.getIsAuthenticated().observe(getViewLifecycleOwner(), isAuthenticated -> {
            if (Boolean.TRUE.equals(isAuthenticated)) return;
            // Token cleared/expired -> go back to login.
            NavController nav = Navigation.findNavController(requireView());
            nav.popBackStack(R.id.nav_admin, false);
        });

        adminViewModel.getAdminEvents().observe(getViewLifecycleOwner(), events -> {
            if (events != null && !events.isEmpty()) {
                showList(events);
            } else {
                showEmpty();
            }
        });

        adminViewModel.getIsAdminEventsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean isLoading = Boolean.TRUE.equals(loading);
            binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            if (isLoading) {
                binding.layoutEmpty.setVisibility(View.GONE);
            }
        });

        adminViewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error == null) return;
            binding.textError.setText(error);
            binding.layoutError.setVisibility(View.VISIBLE);
            binding.recyclerEvents.setVisibility(View.GONE);
            binding.layoutEmpty.setVisibility(View.GONE);
            binding.progressBar.setVisibility(View.GONE);
        });
    }

    private void showList(List<Event> events) {
        binding.layoutError.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);
        adapter.submitList(events);
        binding.recyclerEvents.setVisibility(View.VISIBLE);
    }

    private void showEmpty() {
        binding.layoutError.setVisibility(View.GONE);
        binding.recyclerEvents.setVisibility(View.GONE);
        binding.progressBar.setVisibility(View.GONE);
        binding.layoutEmpty.setVisibility(View.VISIBLE);
    }

    @Override
    public void onEventClick(Event event) {
        if (event == null || event.getId() == null) return;
        Bundle args = new Bundle();
        args.putString("eventId", event.getId());
        args.putString("eventName", event.getName());
        Navigation.findNavController(requireView())
                .navigate(R.id.action_admin_events_to_scanner, args);
    }

    @Override
    public void onBuyClick(Event event) {
        // In admin mode, we don't “buy”; treat as same as click.
        onEventClick(event);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

