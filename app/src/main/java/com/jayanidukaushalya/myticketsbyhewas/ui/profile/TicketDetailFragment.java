package com.jayanidukaushalya.myticketsbyhewas.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;
import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Ticket;
import com.jayanidukaushalya.myticketsbyhewas.data.local.QrImageStore;
import com.jayanidukaushalya.myticketsbyhewas.util.TelephonyUtils;
import com.jayanidukaushalya.myticketsbyhewas.databinding.FragmentTicketDetailBinding;
import com.jayanidukaushalya.myticketsbyhewas.sensor.LightBrightnessController;
import com.jayanidukaushalya.myticketsbyhewas.viewmodel.ProfileViewModel;

public class TicketDetailFragment extends Fragment {

    private FragmentTicketDetailBinding binding;
    private ProfileViewModel viewModel;
    private LightBrightnessController brightnessController;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTicketDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Share the same ViewModel instance as ProfileFragment so the cache is warm.
        viewModel = new ViewModelProvider(requireActivity()).get(ProfileViewModel.class);
        brightnessController = new LightBrightnessController(requireActivity().getWindow());

        binding.toolbar.setNavigationOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        loadTicketData();
    }

    private void loadTicketData() {
        Bundle args = getArguments();
        if (args == null) return;

        String ticketId = args.getString("ticketId");

        // Fast path: ProfileFragment passes the full snapshot when navigating from the list.
        boolean hasSnapshot =
                args.getString("eventTitle") != null
                        && args.getString("eventDate") != null
                        && args.getString("purchaseDate") != null
                        && args.containsKey("qty")
                        && args.containsKey("price");

        if (hasSnapshot) {
            renderTicketUiFromArgs(args);
            return;
        }

        // Slow path (e.g. from Checkout where only ticketId is passed):
        // look up the ticket in the local Room cache via ProfileViewModel.
        if (ticketId == null || ticketId.isEmpty()) return;

        MutableLiveData<Ticket> ticketData = new MutableLiveData<>();
        ticketData.observe(getViewLifecycleOwner(), ticket -> {
            if (ticket != null) {
                renderTicketUiFromTicket(ticket);
            } else {
                Snackbar.make(binding.getRoot(),
                        "Ticket details not available offline. Please sync.",
                        Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.loadCachedTicket(ticketId, ticketData);
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    private void renderTicketUiFromArgs(Bundle args) {
        renderTicketUi(
                args.getString("ticketId"),
                args.getString("eventId"),
                args.getString("eventTitle"),
                args.getString("eventDate"),
                args.getString("purchaseDate"),
                args.getString("status"),
                args.getString("ticketName"),
                args.getString("eventLocation"),
                args.containsKey("price") ? args.getDouble("price") : 0.0,
                args.containsKey("qty") ? args.getInt("qty") : 0
        );
    }

    private void renderTicketUiFromTicket(Ticket ticket) {
        renderTicketUi(
                ticket.getId(),
                ticket.getEventId(),
                ticket.getEventTitle(),
                ticket.getEventDate(),
                ticket.getPurchaseDate(),
                ticket.getStatus(),
                ticket.getTicketName(),
                ticket.getEventLocation(),
                ticket.getPrice(),
                ticket.getQty()
        );
    }

    private void renderTicketUi(
            @Nullable String ticketId,
            @Nullable String eventId,
            @Nullable String eventTitle,
            @Nullable String eventDate,
            @Nullable String purchaseDate,
            @Nullable String status,
            @Nullable String ticketName,
            @Nullable String eventLocation,
            double price,
            int qty
    ) {
        binding.textEventTitle.setText(eventTitle != null ? eventTitle : "");
        if (eventDate != null && eventDate.contains(" | ")) {
            String[] parts = eventDate.split("\\s*\\|\\s*");
            if (parts.length >= 2) {
                // Keep only "Date | Time" and discard the rest (Location)
                binding.textEventDate.setText(parts[0] + " | " + parts[1]);
            } else {
                binding.textEventDate.setText(eventDate);
            }
        } else {
            binding.textEventDate.setText(eventDate != null ? eventDate : "");
        }
        binding.textPurchaseDate.setText(purchaseDate != null ? purchaseDate : "");
        binding.textTicketQty.setText(qty + " Tickets Purchased");
        binding.textTicketPrice.setText(getString(R.string.format_price, price * qty));

        if (ticketName != null && !ticketName.isEmpty()) {
            binding.textTicketName.setVisibility(View.VISIBLE);
            binding.textTicketName.setText(ticketName);
        } else {
            binding.textTicketName.setVisibility(View.GONE);
        }

        if (eventLocation != null && !eventLocation.isEmpty()) {
            binding.layoutLocation.setVisibility(View.VISIBLE);
            binding.textEventLocation.setText(eventLocation);
        } else {
            binding.layoutLocation.setVisibility(View.GONE);
        }

        // Generate QR from raw ticketId only.
        setQr(ticketId);

        applyStatusStyle(status != null ? status : Ticket.STATUS_EXPIRED);


        if (eventId != null && !eventId.isEmpty()) {
            binding.buttonViewEvent.setOnClickListener(v -> {
                Bundle navArgs = new Bundle();
                navArgs.putString("eventId", eventId);
                NavHostFragment.findNavController(this).navigate(R.id.nav_event_detail, navArgs);
            });
        } else {
            binding.buttonViewEvent.setOnClickListener(null);
        }

        setupTelephonyActions(ticketId, eventTitle, ticketName, qty);
    }

    private void setupTelephonyActions(@Nullable String ticketId, @Nullable String eventTitle,
                                       @Nullable String ticketName, int qty) {
        if (!TelephonyUtils.canUseTelephony(requireContext())) {
            binding.layoutTelephonyActions.setVisibility(View.GONE);
            return;
        }
        binding.layoutTelephonyActions.setVisibility(View.VISIBLE);

        binding.buttonCallSupport.setOnClickListener(v -> {
            if (!TelephonyUtils.dial(requireContext(), getString(R.string.support_phone_number))) {
                Snackbar.make(binding.getRoot(), R.string.error_no_dialer, Snackbar.LENGTH_SHORT).show();
            }
        });

        binding.buttonSmsTicket.setEnabled(ticketId != null && !ticketId.isEmpty());
        binding.buttonSmsTicket.setOnClickListener(v -> {
            String ticketLine = (ticketName != null && !ticketName.isEmpty())
                    ? qty + " × " + ticketName
                    : qty + " ticket(s)";
            String message = getString(R.string.sms_ticket_body,
                    eventTitle != null ? eventTitle : "",
                    ticketLine,
                    binding.textEventDate.getText(),
                    ticketId);
            if (!TelephonyUtils.composeSms(requireContext(), null, message)) {
                Snackbar.make(binding.getRoot(), R.string.error_no_sms_app, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    private void setQr(@Nullable String ticketId) {
        // Keep QR area as white square via the FrameLayout background.
        binding.imageQrCode.setImageDrawable(null);
        if (ticketId == null || ticketId.trim().isEmpty()) return;

        // Fixed size so the QR is crisp and scannable.
        QrImageStore.load(requireContext(), ticketId, 600, bitmap -> {
            if (binding != null && bitmap != null) {
                binding.imageQrCode.setImageBitmap(bitmap);
            }
        });
    }

    private void applyStatusStyle(String status) {
        if (Ticket.STATUS_VALID.equals(status)) {
            binding.textTicketStatus.setVisibility(View.GONE);
            return;
        }

        binding.textTicketStatus.setVisibility(View.VISIBLE);

        int backgroundRes;
        int textColorRes;
        String statusLabel;

        if (Ticket.STATUS_USED.equals(status)) {
            backgroundRes = R.drawable.bg_ticket_status_used;
            textColorRes = R.color.ticket_used;
            statusLabel = "Used";
        } else {
            backgroundRes = R.drawable.bg_ticket_status_expired;
            textColorRes = R.color.ticket_expired;
            statusLabel = "Expired";
        }

        binding.textTicketStatus.setBackground(
                ContextCompat.getDrawable(requireContext(), backgroundRes));
        binding.textTicketStatus.setTextColor(
                ContextCompat.getColor(requireContext(), textColorRes));
        binding.textTicketStatus.setText(statusLabel);
    }

    @Override
    public void onResume() {
        super.onResume();
        brightnessController.start();
    }

    @Override
    public void onPause() {
        super.onPause();
        brightnessController.stop();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
