package com.jayanidukaushalya.myticketsbyhewas.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.jayanidukaushalya.myticketsbyhewas.BuildConfig;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiListData;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.AdminSignInRequest;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Event;
import com.jayanidukaushalya.myticketsbyhewas.data.model.EventStats;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Ticket;
import com.jayanidukaushalya.myticketsbyhewas.data.remote.RetrofitClient;
import com.jayanidukaushalya.myticketsbyhewas.data.repository.TicketRepository;
import com.jayanidukaushalya.myticketsbyhewas.data.service.AndroidAdminTokenStorage;
import com.jayanidukaushalya.myticketsbyhewas.data.service.TokenStorage;
import com.jayanidukaushalya.myticketsbyhewas.data.service.TokenStorage.TokenStorageException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AdminViewModel extends AndroidViewModel {

    private final TicketRepository ticketRepository;
    private final RetrofitClient retrofitClient;
    private TokenStorage adminTokenStorage;

    private final MutableLiveData<Ticket> validatedTicket = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isAuthenticated = new MutableLiveData<>(false);

    private final MutableLiveData<List<Event>> adminEvents = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isAdminEventsLoading = new MutableLiveData<>(false);
    private int adminEventsPage = 1;
    private static final int ADMIN_EVENTS_PAGE_LIMIT = 8;
    private boolean isAdminEventsLastPage = false;

    private final MutableLiveData<EventStats> currentEventStats = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isStatsLoading = new MutableLiveData<>(false);
    private String selectedEventId = null;

    public AdminViewModel(@NonNull Application application) {
        super(application);
        ticketRepository = new TicketRepository(application);
        retrofitClient = RetrofitClient.getInstance();
        try {
            adminTokenStorage = new AndroidAdminTokenStorage(application.getApplicationContext());
        } catch (TokenStorageException e) {
            // If secure token storage fails to initialize, treat admin as unauthenticated.
            adminTokenStorage = null;
            isAuthenticated.setValue(false);
        }

        // Load existing token (if any) so the admin screen can show authenticated UI immediately.
        if (adminTokenStorage != null) {
            try {
                String token = adminTokenStorage.getToken();
                isAuthenticated.setValue(token != null && !token.isEmpty());
            } catch (TokenStorageException e) {
                isAuthenticated.setValue(false);
            }
        }
    }

    public LiveData<Boolean> getIsAuthenticated() {
        return isAuthenticated;
    }

    public LiveData<List<Event>> getAdminEvents() {
        return adminEvents;
    }

    public LiveData<Boolean> getIsAdminEventsLoading() {
        return isAdminEventsLoading;
    }

    public boolean isAdminEventsLastPage() {
        return isAdminEventsLastPage;
    }

    public LiveData<EventStats> getCurrentEventStats() {
        return currentEventStats;
    }

    public LiveData<Boolean> getIsStatsLoading() {
        return isStatsLoading;
    }

    public void selectEvent(String eventId) {
        selectedEventId = eventId;
        currentEventStats.setValue(null);
        loadEventStats(eventId);
    }

    public void refreshEventStats() {
        if (selectedEventId != null) {
            loadEventStats(selectedEventId);
        }
    }

    private void loadEventStats(String eventId) {
        if (adminTokenStorage == null) return;

        String token;
        try {
            token = adminTokenStorage.getToken();
        } catch (TokenStorageException e) {
            return;
        }
        if (token == null || token.isEmpty()) return;

        isStatsLoading.setValue(true);
        retrofitClient.getApiService()
                .getEventStats(eventId, "Bearer " + token)
                .enqueue(new Callback<ApiResponse<EventStats>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<EventStats>> call,
                                           Response<ApiResponse<EventStats>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            currentEventStats.postValue(response.body().getData());
                        }
                        isStatsLoading.postValue(false);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<EventStats>> call, Throwable t) {
                        isStatsLoading.postValue(false);
                    }
                });
    }

    public void signIn(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            errorMessage.setValue("Email and password are required.");
            isAuthenticated.setValue(false);
            return;
        }

        isLoading.setValue(true);
        errorMessage.setValue(null);

        if (adminTokenStorage == null) {
            errorMessage.setValue("Secure token storage is unavailable.");
            isAuthenticated.setValue(false);
            return;
        }

        AdminSignInRequest payload = new AdminSignInRequest(email.trim(), password);
        String origin = BuildConfig.API_BASE_URL;
        // API_BASE_URL ends with "/api/" (e.g. http://10.0.2.2:3000/api/). Better Auth expects Origin without path.
        origin = origin.replace("/api/", "/").replace("/api", "");
        if (origin.endsWith("/")) origin = origin.substring(0, origin.length() - 1);

        String referer = origin + "/";
        retrofitClient.getApiService().signInAdminEmail(payload, origin, referer)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        try {
                            if (response.isSuccessful()) {
                                // Better Auth bearer plugin returns token in `set-auth-token` header.
                                String token = response.headers().get("set-auth-token");
                                if (token == null || token.isEmpty()) {
                                    errorMessage.postValue("Login succeeded but token header was missing.");
                                    isAuthenticated.postValue(false);
                                } else {
                                    adminTokenStorage.saveToken(token);
                                    isAuthenticated.postValue(true);
                                }
                            } else {
                                String msg = "Admin login failed. Code: " + response.code();
                                ResponseBody errBody = response.errorBody();
                                if (errBody != null) {
                                    try {
                                        String err = errBody.string();
                                        if (err != null && !err.isEmpty()) {
                                            msg = err;
                                        }
                                    } catch (IOException ignored) {
                                        // Keep default msg.
                                    }
                                }
                                errorMessage.postValue(msg);
                                isAuthenticated.postValue(false);
                            }
                        } catch (TokenStorageException e) {
                            errorMessage.postValue(e.getMessage());
                            isAuthenticated.postValue(false);
                        } finally {
                            isLoading.postValue(false);
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                        errorMessage.postValue(t.getMessage());
                        isAuthenticated.postValue(false);
                        isLoading.postValue(false);
                    }
                });
    }

    public void loadAdminActiveEvents() {
        adminEventsPage = 1;
        isAdminEventsLastPage = false;
        adminEvents.setValue(new ArrayList<>());
        loadAdminActiveEventsPage(true);
    }

    public void loadNextAdminActiveEventsPage() {
        if (Boolean.TRUE.equals(isAdminEventsLoading.getValue()) || isAdminEventsLastPage) {
            return;
        }
        adminEventsPage += 1;
        loadAdminActiveEventsPage(false);
    }

    private void loadAdminActiveEventsPage(boolean clearOnFirstPage) {
        isAdminEventsLoading.setValue(true);
        errorMessage.setValue(null);

        retrofitClient.getApiService()
                .getEvents(
                        null,
                        adminEventsPage,
                        ADMIN_EVENTS_PAGE_LIMIT,
                        null,
                        null,
                        null,
                        null,
                        "createdAt",
                        "desc"
                )
                .enqueue(new Callback<ApiResponse<ApiListData<Event>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ApiListData<Event>>> call,
                                           Response<ApiResponse<ApiListData<Event>>> response) {
                        try {
                            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                ApiListData<Event> data = response.body().getData();
                                List<Event> incoming = data != null ? data.getResults() : null;
                                if (incoming == null) incoming = new ArrayList<>();

                                List<Event> current = adminEvents.getValue();
                                if (current == null || clearOnFirstPage) current = new ArrayList<>();

                                current.addAll(incoming);
                                adminEvents.postValue(current);

                                int total = data != null ? data.getTotal() : current.size();
                                isAdminEventsLastPage = current.size() >= total || incoming.size() < ADMIN_EVENTS_PAGE_LIMIT;
                            } else {
                                if (!clearOnFirstPage) {
                                    // Roll back page increment if "load more" failed.
                                    adminEventsPage = Math.max(1, adminEventsPage - 1);
                                }
                                errorMessage.postValue("Failed to load events. Code: " + response.code());
                            }
                        } finally {
                            isAdminEventsLoading.postValue(false);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ApiListData<Event>>> call, Throwable t) {
                        if (!clearOnFirstPage) {
                            adminEventsPage = Math.max(1, adminEventsPage - 1);
                        }
                        errorMessage.postValue(t.getMessage());
                        isAdminEventsLoading.postValue(false);
                    }
                });
    }

    public void validateTicket(String ticketId) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            errorMessage.setValue("Please enter a ticket ID.");
            return;
        }

        isLoading.setValue(true);
        errorMessage.setValue(null);
        validatedTicket.setValue(null);

        if (adminTokenStorage == null) {
            errorMessage.setValue("Secure token storage is unavailable.");
            isLoading.setValue(false);
            isAuthenticated.setValue(false);
            return;
        }

        String token;
        try {
            token = adminTokenStorage.getToken();
        } catch (TokenStorageException e) {
            errorMessage.setValue(e.getMessage());
            isLoading.setValue(false);
            isAuthenticated.setValue(false);
            return;
        }

        if (token == null || token.isEmpty()) {
            errorMessage.setValue("Admin must be logged in to validate tickets.");
            isLoading.setValue(false);
            isAuthenticated.setValue(false);
            return;
        }

        ticketRepository.validateTicket(
                ticketId.trim(),
                token,
                validatedTicket,
                errorMessage,
                () -> {
                    isLoading.postValue(false);
                    // Refresh the stats card after each scan so counts stay current.
                    refreshEventStats();
                },
                () -> {
                    // Session expired/invalid -> clear token and show login screen again.
                    try {
                        adminTokenStorage.clearToken();
                    } catch (TokenStorageException ignored) {
                    }
                    isAuthenticated.postValue(false);
                    validatedTicket.postValue(null);
                }
        );
    }

    public void clearResult() {
        validatedTicket.setValue(null);
        errorMessage.setValue(null);
    }

    public void signOut() {
        if (adminTokenStorage == null) {
            isAuthenticated.setValue(false);
            validatedTicket.setValue(null);
            errorMessage.setValue(null);
            return;
        }
        try {
            adminTokenStorage.clearToken();
        } catch (TokenStorageException ignored) {
        }
        isAuthenticated.setValue(false);
        validatedTicket.setValue(null);
        adminEvents.setValue(null);
        errorMessage.setValue(null);
    }

    public LiveData<Ticket> getValidatedTicket() {
        return validatedTicket;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }
}
