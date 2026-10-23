package com.jayanidukaushalya.myticketsbyhewas.data.repository;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.MutableLiveData;

import com.jayanidukaushalya.myticketsbyhewas.data.local.AppDatabase;
import com.jayanidukaushalya.myticketsbyhewas.data.local.TicketDao;
import com.jayanidukaushalya.myticketsbyhewas.data.local.TicketEntity;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiListData;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Ticket;
import com.jayanidukaushalya.myticketsbyhewas.data.remote.ApiErrors;
import com.jayanidukaushalya.myticketsbyhewas.data.remote.RetrofitClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketRepository {

    private final RetrofitClient retrofitClient;
    private final TicketDao ticketDao;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();

    public TicketRepository(Context context) {
        retrofitClient = RetrofitClient.getInstance();
        ticketDao = AppDatabase.getInstance(context).ticketDao();
    }

    public void syncAndLoadUserTickets(
            String userId,
            String authToken,
            MutableLiveData<List<Ticket>> ticketsData,
            MutableLiveData<String> errorData,
            @Nullable Runnable onComplete
    ) {
        ioExecutor.execute(() -> {
            List<TicketEntity> cached = ticketDao.getTicketsForUser(userId);
            List<Ticket> cachedTickets = new ArrayList<>();
            for (TicketEntity e : cached) {
                cachedTickets.add(e.toTicket());
            }
            if (!cachedTickets.isEmpty()) {
                ticketsData.postValue(cachedTickets);
            }
        });

        retrofitClient.getApiService()
                .getUserTickets("Bearer " + authToken)
                .enqueue(new Callback<ApiResponse<ApiListData<Ticket>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ApiListData<Ticket>>> call,
                            Response<ApiResponse<ApiListData<Ticket>>> response
                    ) {
                        ApiResponse<ApiListData<Ticket>> body = response.body();
                        if (response.isSuccessful() && body != null && body.isSuccess() && body.getData() != null) {
                            List<Ticket> fresh = body.getData().getResults();
                            if (fresh == null) fresh = Collections.emptyList();

                            final List<Ticket> finalFresh = fresh;
                            ioExecutor.execute(() -> {
                                ticketDao.deleteTicketsForUser(userId);
                                List<TicketEntity> entities = new ArrayList<>();
                                for (Ticket t : finalFresh) {
                                    TicketEntity entity = TicketEntity.fromTicket(t);
                                    if (entity.userId == null) entity.userId = userId;
                                    entities.add(entity);
                                }
                                if (!entities.isEmpty()) {
                                    ticketDao.upsertAll(entities);
                                }
                                ticketsData.postValue(finalFresh);
                                if (onComplete != null) onComplete.run();
                            });
                        } else {
                            String msg = (body != null && body.getError() != null)
                                    ? body.getError()
                                    : ApiErrors.read(response, "Sync failed (code " + response.code() + "). Showing cached data.");
                            errorData.postValue(msg);
                            if (onComplete != null) onComplete.run();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ApiListData<Ticket>>> call, Throwable throwable) {
                        errorData.postValue("Offline – showing your last synced tickets.");
                        if (onComplete != null) onComplete.run();
                    }
                });
    }

    public void getTicketById(
            String ticketId,
            MutableLiveData<Ticket> ticketData,
            @Nullable Runnable onMissing
    ) {
        ioExecutor.execute(() -> {
            TicketEntity entity = ticketDao.getTicketById(ticketId);
            if (entity != null) {
                ticketData.postValue(entity.toTicket());
            } else if (onMissing != null) {
                onMissing.run();
            }
        });
    }

    public void clearCacheForUser(String userId) {
        ioExecutor.execute(() -> ticketDao.deleteTicketsForUser(userId));
    }

    public void validateTicket(
            String ticketId,
            @Nullable String eventId,
            String authToken,
            MutableLiveData<Ticket> ticketData,
            MutableLiveData<String> errorData,
            @Nullable Runnable onComplete,
            @Nullable Runnable onUnauthorized
    ) {
        retrofitClient.getApiService()
                .validateTicket(ticketId, eventId, "Bearer " + authToken)
                .enqueue(new Callback<Ticket>() {
                    @Override
                    public void onResponse(Call<Ticket> call, Response<Ticket> response) {
                        try {
                            if (response.isSuccessful() && response.body() != null) {
                                Ticket t = response.body();
                                ticketData.postValue(t);

                                if (t.getId() != null) {
                                    ioExecutor.execute(() -> ticketDao.updateStatus(t.getId(), t.getStatus()));
                                }
                            } else {
                                int code = response.code();
                                if (code == 401 || code == 403) {
                                    errorData.postValue("Unauthorized - please sign in again.");
                                    if (onUnauthorized != null) onUnauthorized.run();
                                } else {
                                    errorData.postValue(ApiErrors.read(response,
                                            "Ticket validation failed. Code: " + code));
                                }
                            }
                        } finally {
                            if (onComplete != null) onComplete.run();
                        }
                    }

                    @Override
                    public void onFailure(Call<Ticket> call, Throwable throwable) {
                        try {
                            errorData.postValue(throwable.getMessage());
                        } finally {
                            if (onComplete != null) onComplete.run();
                        }
                    }
                });
    }
}
