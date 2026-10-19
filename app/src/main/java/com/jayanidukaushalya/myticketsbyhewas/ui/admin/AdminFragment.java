package com.jayanidukaushalya.myticketsbyhewas.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Ticket;
import com.jayanidukaushalya.myticketsbyhewas.databinding.FragmentAdminBinding;
import com.jayanidukaushalya.myticketsbyhewas.viewmodel.AdminViewModel;

public class AdminFragment extends Fragment {

    private FragmentAdminBinding binding;
    private AdminViewModel viewModel;
    private boolean didNavigateToEvents = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);
        observeViewModel();
        binding.buttonAdminSignIn.setOnClickListener(v -> signIn());
        binding.buttonValidate.setOnClickListener(v -> validateTicket());
        binding.buttonScanQr.setOnClickListener(v -> onScanQrClicked());

        binding.editTicketId.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                validateTicket();
                return true;
            }
            return false;
        });
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(getViewLifecycleOwner(), isLoading -> {
            binding.progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            binding.buttonAdminSignIn.setEnabled(!isLoading);
            binding.buttonValidate.setEnabled(!isLoading);
            binding.buttonScanQr.setEnabled(!isLoading);
        });

        viewModel.getIsAuthenticated().observe(getViewLifecycleOwner(), isAuthenticated -> {
            // After login, navigate to the admin events list.
            if (Boolean.TRUE.equals(isAuthenticated) && !didNavigateToEvents) {
                didNavigateToEvents = true;
                NavController nav = Navigation.findNavController(requireView());
                nav.navigate(R.id.action_admin_to_admin_events);
                return;
            }

            // When unauthenticated, show the Better Auth login section.
            boolean authed = Boolean.TRUE.equals(isAuthenticated);
            binding.layoutLogin.setVisibility(authed ? View.GONE : View.VISIBLE);
            binding.layoutTicketCheck.setVisibility(View.GONE);

            binding.cardResult.setVisibility(View.GONE);
            binding.textAwaiting.setVisibility(View.GONE);
            binding.textLoginError.setVisibility(View.GONE);
        });

        viewModel.getValidatedTicket().observe(getViewLifecycleOwner(), ticket -> {
            if (ticket != null) showValidationResult(ticket);
        });
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error != null) showValidationError(error);
        });
    }

    private void validateTicket() {
        String ticketId = binding.editTicketId.getText() != null
                ? binding.editTicketId.getText().toString()
                : "";
        viewModel.validateTicket(ticketId);
    }

    private void signIn() {
        String email = binding.editAdminEmail.getText() != null ? binding.editAdminEmail.getText().toString() : "";
        String password = binding.editAdminPassword.getText() != null ? binding.editAdminPassword.getText().toString() : "";
        viewModel.signIn(email, password);
    }

    private void showValidationResult(Ticket ticket) {
        binding.textAwaiting.setVisibility(View.GONE);
        binding.cardResult.setVisibility(View.VISIBLE);
        binding.textLoginError.setVisibility(View.GONE);
        if (ticket.isValid()) {
            binding.textResultStatus.setText(getString(R.string.label_ticket_status_valid));
            binding.textResultStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.ticket_valid)
            );
            binding.cardResult.setCardBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.tertiary_container)
            );
        } else if (ticket.isUsed()) {
            binding.textResultStatus.setText(getString(R.string.label_ticket_status_used));
            binding.textResultStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.ticket_used)
            );
            binding.cardResult.setCardBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.surface_variant)
            );
        } else {
            binding.textResultStatus.setText(getString(R.string.label_ticket_status_expired));
            binding.textResultStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.ticket_expired)
            );
            binding.cardResult.setCardBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.error_container)
            );
        }
        binding.textResultEvent.setText(ticket.getEventTitle());
        binding.textResultHolder.setText(ticket.getEventDate());
    }

    private void showValidationError(String error) {
        // If user is not authenticated, display errors on the login section instead.
        boolean showingLogin = binding.layoutLogin.getVisibility() == View.VISIBLE;
        if (showingLogin) {
            binding.cardResult.setVisibility(View.GONE);
            binding.textAwaiting.setVisibility(View.GONE);
            binding.textLoginError.setText(error);
            binding.textLoginError.setVisibility(View.VISIBLE);
            return;
        }

        binding.textAwaiting.setVisibility(View.GONE);
        binding.cardResult.setVisibility(View.VISIBLE);
        binding.textLoginError.setVisibility(View.GONE);
        binding.textResultStatus.setText(getString(R.string.label_scanner_not_found));
        binding.textResultStatus.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.error)
        );
        binding.textResultEvent.setText(error);
        binding.textResultHolder.setText("");
        binding.cardResult.setCardBackgroundColor(
                ContextCompat.getColor(requireContext(), R.color.error_container)
        );
    }

    private void onScanQrClicked() {
        // QR scanner integration will be added later
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
