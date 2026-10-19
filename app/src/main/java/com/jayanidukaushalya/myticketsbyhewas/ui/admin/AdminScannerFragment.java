package com.jayanidukaushalya.myticketsbyhewas.ui.admin;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.model.EventStats;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Ticket;
import com.jayanidukaushalya.myticketsbyhewas.databinding.FragmentAdminScannerBinding;
import com.jayanidukaushalya.myticketsbyhewas.viewmodel.AdminViewModel;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class AdminScannerFragment extends Fragment {

    private FragmentAdminScannerBinding binding;
    private AdminViewModel adminViewModel;
    private ExecutorService cameraExecutor;
    private BarcodeScanner barcodeScanner;

    /** Guards against firing multiple validation calls for the same frame burst. */
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            startCamera();
                        } else {
                            showPermissionDenied();
                        }
                    });

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminScannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminViewModel = new ViewModelProvider(requireActivity()).get(AdminViewModel.class);
        cameraExecutor = Executors.newSingleThreadExecutor();

        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        barcodeScanner = BarcodeScanning.getClient(options);

        Bundle args = getArguments();
        String eventId = args != null ? args.getString("eventId") : null;
        String eventName = args != null ? args.getString("eventName") : null;
        if (eventName != null && !eventName.isEmpty()) {
            binding.toolbar.setSubtitle(eventName);
        }
        if (eventId != null && !eventId.isEmpty()) {
            adminViewModel.selectEvent(eventId);
        }

        setupToolbar();
        setupButtons();
        observeViewModel();
        checkCameraPermission();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cameraExecutor.shutdown();
        barcodeScanner.close();
        binding = null;
    }

    // -------------------------------------------------------------------------
    // Setup helpers
    // -------------------------------------------------------------------------

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(requireView()).popBackStack());
    }

    private void setupButtons() {
        binding.buttonGrantPermission.setOnClickListener(v ->
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA));

        binding.buttonScanAgain.setOnClickListener(v -> resumeScanning());
        binding.buttonDismissError.setOnClickListener(v -> resumeScanning());
    }

    private void observeViewModel() {
        adminViewModel.getCurrentEventStats().observe(getViewLifecycleOwner(), this::updateStatsCard);
        adminViewModel.getIsStatsLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressStats.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));

        adminViewModel.getValidatedTicket().observe(getViewLifecycleOwner(), ticket -> {
            if (ticket == null) return;
            showScanResult(ticket);
        });

        adminViewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            if (error == null) return;
            showScanError(error);
        });

        adminViewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean validating = Boolean.TRUE.equals(loading);
            binding.layoutValidating.setVisibility(validating ? View.VISIBLE : View.GONE);
            if (validating) {
                // Hide previous result while a new scan is being validated.
                binding.cardScanResult.setVisibility(View.GONE);
                binding.cardScanError.setVisibility(View.GONE);
                binding.textHint.setVisibility(View.GONE);
            }
        });

        adminViewModel.getIsAuthenticated().observe(getViewLifecycleOwner(), isAuthenticated -> {
            if (Boolean.TRUE.equals(isAuthenticated)) return;
            Navigation.findNavController(requireView()).popBackStack(R.id.nav_admin, false);
        });
    }

    // -------------------------------------------------------------------------
    // Camera
    // -------------------------------------------------------------------------

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        binding.layoutPermission.setVisibility(View.GONE);

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(requireContext());

        future.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = future.get();
                bindCameraUseCases(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                showScanError("Camera could not be started: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void bindCameraUseCases(ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
            if (isProcessing.get()) {
                imageProxy.close();
                return;
            }

            @SuppressWarnings("UnsafeOptInUsageError")
            android.media.Image mediaImage = imageProxy.getImage();
            if (mediaImage == null) {
                imageProxy.close();
                return;
            }

            InputImage inputImage = InputImage.fromMediaImage(
                    mediaImage, imageProxy.getImageInfo().getRotationDegrees());

            barcodeScanner.process(inputImage)
                    .addOnSuccessListener(barcodes -> {
                        for (Barcode barcode : barcodes) {
                            String raw = barcode.getRawValue();
                            if (raw != null && !raw.isEmpty()) {
                                if (isProcessing.compareAndSet(false, true)) {
                                    requireActivity().runOnUiThread(
                                            () -> onQrCodeDetected(raw));
                                }
                                break;
                            }
                        }
                    })
                    .addOnCompleteListener(task -> imageProxy.close());
        });

        CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(getViewLifecycleOwner(), cameraSelector,
                preview, imageAnalysis);
    }

    private void showPermissionDenied() {
        binding.layoutPermission.setVisibility(View.VISIBLE);
    }

    // -------------------------------------------------------------------------
    // Scan logic
    // -------------------------------------------------------------------------

    private void onQrCodeDetected(String ticketId) {
        adminViewModel.clearResult();
        adminViewModel.validateTicket(ticketId);
    }

    private void resumeScanning() {
        isProcessing.set(false);
        adminViewModel.clearResult();
        binding.cardScanResult.setVisibility(View.GONE);
        binding.cardScanError.setVisibility(View.GONE);
        binding.layoutValidating.setVisibility(View.GONE);
        binding.textHint.setVisibility(View.VISIBLE);
    }

    // -------------------------------------------------------------------------
    // UI updates
    // -------------------------------------------------------------------------

    private void updateStatsCard(EventStats stats) {
        if (stats == null) {
            binding.textTotalSold.setText("—");
            binding.textTotalScanned.setText("—");
        } else {
            binding.textTotalSold.setText(String.valueOf(stats.getTotalSold()));
            binding.textTotalScanned.setText(String.valueOf(stats.getTotalScanned()));
        }
    }

    private void showScanResult(Ticket ticket) {
        binding.layoutValidating.setVisibility(View.GONE);
        binding.cardScanError.setVisibility(View.GONE);
        binding.textHint.setVisibility(View.GONE);

        String status = ticket.getStatus() != null ? ticket.getStatus() : "unknown";
        binding.chipStatus.setText(status);

        int chipColor;
        switch (status) {
            case "valid":
                chipColor = ContextCompat.getColor(requireContext(),
                        com.google.android.material.R.color.design_default_color_primary);
                break;
            case "used":
                chipColor = ContextCompat.getColor(requireContext(),
                        com.google.android.material.R.color.design_default_color_on_surface);
                break;
            default: // expired / unknown
                chipColor = ContextCompat.getColor(requireContext(),
                        com.google.android.material.R.color.design_default_color_error);
                break;
        }
        binding.chipStatus.setChipBackgroundColorResource(android.R.color.transparent);
        binding.chipStatus.setChipStrokeColorResource(android.R.color.transparent);
        binding.chipStatus.setTextColor(chipColor);

        binding.textTicketName.setText(ticket.getTicketName() != null
                ? ticket.getTicketName() : ticket.getId());
        binding.textEventTitle.setText(ticket.getEventTitle() != null
                ? ticket.getEventTitle() : "");
        binding.textEventDate.setText(ticket.getEventDate() != null
                ? ticket.getEventDate() : "");

        String purchasedLabel = ticket.getPurchaseDate() != null
                ? getString(R.string.label_purchased_on, ticket.getPurchaseDate()) : "";
        binding.textPurchaseDate.setText(purchasedLabel);

        binding.cardScanResult.setVisibility(View.VISIBLE);
    }

    private void showScanError(String message) {
        binding.layoutValidating.setVisibility(View.GONE);
        binding.cardScanResult.setVisibility(View.GONE);
        binding.textHint.setVisibility(View.GONE);
        binding.textScanError.setText(message);
        binding.cardScanError.setVisibility(View.VISIBLE);
    }
}
