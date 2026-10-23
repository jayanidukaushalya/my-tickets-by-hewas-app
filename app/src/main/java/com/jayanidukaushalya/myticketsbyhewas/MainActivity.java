package com.jayanidukaushalya.myticketsbyhewas;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.jayanidukaushalya.myticketsbyhewas.databinding.ActivityMainBinding;
import com.jayanidukaushalya.myticketsbyhewas.notification.NotificationHelper;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    @Nullable private NavController navController;
    @Nullable private ConnectivityManager connectivityManager;
    @Nullable private ConnectivityManager.NetworkCallback networkCallback;
    private boolean isOffline;
    private boolean isOfflineCapableDestination;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setupNavigation();
        setupNetworkMonitoring();

        NotificationHelper.createChannels(this);
        requestNotificationPermission();

        if (savedInstanceState == null) {
            openTicketFromNotification(getIntent());
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openTicketFromNotification(intent);
    }

    private void setupNavigation() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) return;
        navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            boolean isTopLevel = destination.getId() == R.id.nav_events
                    || destination.getId() == R.id.nav_profile
                    || destination.getId() == R.id.nav_admin;
            binding.bottomNavigation.setVisibility(isTopLevel ? View.VISIBLE : View.GONE);

            // Tickets are cached locally, so these screens stay usable offline.
            isOfflineCapableDestination = destination.getId() == R.id.nav_profile
                    || destination.getId() == R.id.nav_ticket_detail
                    || destination.getId() == R.id.nav_demo;
            updateOfflineAlert();
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void openTicketFromNotification(@Nullable Intent intent) {
        if (intent == null || navController == null) return;
        String ticketId = intent.getStringExtra(NotificationHelper.EXTRA_TICKET_ID);
        if (ticketId == null) return;
        intent.removeExtra(NotificationHelper.EXTRA_TICKET_ID);

        Bundle args = new Bundle();
        args.putString("ticketId", ticketId);
        navController.navigate(R.id.nav_ticket_detail, args);
    }

    private void setupNetworkMonitoring() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null) return;

        NetworkRequest networkRequest = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    isOffline = false;
                    updateOfflineAlert();
                });
            }

            @Override
            public void onLost(@NonNull Network network) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    isOffline = connectivityManager == null
                            || connectivityManager.getActiveNetwork() == null;
                    updateOfflineAlert();
                });
            }
        };
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback);

        isOffline = connectivityManager.getActiveNetwork() == null;
        updateOfflineAlert();
    }

    private void updateOfflineAlert() {
        if (binding == null) return;
        boolean show = isOffline && !isOfflineCapableDestination;
        binding.globalOfflineAlert.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }
        super.onDestroy();
        binding = null;
    }
}
