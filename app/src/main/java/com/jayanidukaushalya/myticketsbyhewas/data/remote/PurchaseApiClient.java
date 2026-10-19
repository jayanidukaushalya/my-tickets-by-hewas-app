package com.jayanidukaushalya.myticketsbyhewas.data.remote;

import com.jayanidukaushalya.myticketsbyhewas.data.model.Purchase;
import com.jayanidukaushalya.myticketsbyhewas.data.model.PurchaseResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ReservationResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ReserveTicketsRequest;

import java.util.List;

public interface PurchaseApiClient {

    void reserveTicketsBulk(List<ReserveTicketsRequest.Item> items, String email, String firstName, String lastName, String phone, String token, ReservationCallback callback);

    void confirmPurchase(String orderSessionId, String token, PurchaseCallback callback);

    void getPurchaseHistory(String token, PurchaseHistoryCallback callback);

    interface ReservationCallback {
        void onSuccess(ReservationResponse reservation);
        void onFailure(String errorMessage);
    }

    interface PurchaseCallback {
        void onSuccess(PurchaseResponse purchase);
        void onFailure(String errorMessage);
    }

    interface PurchaseHistoryCallback {
        void onSuccess(List<Purchase> purchases);
        void onFailure(String errorMessage);
    }
}
