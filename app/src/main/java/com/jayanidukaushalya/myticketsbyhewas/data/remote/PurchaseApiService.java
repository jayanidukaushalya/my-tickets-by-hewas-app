package com.jayanidukaushalya.myticketsbyhewas.data.remote;

import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiListData;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ConfirmPurchaseRequest;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Purchase;
import com.jayanidukaushalya.myticketsbyhewas.data.model.PurchaseResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ReservationResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.ReserveTicketsRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface PurchaseApiService {

    @POST("tickets/purchase/reserve")
    Call<ApiResponse<ReservationResponse>> reserveTickets(
            @Header("Authorization") String authToken,
            @Body ReserveTicketsRequest request
    );

    @POST("tickets/purchase/confirm")
    Call<ApiResponse<PurchaseResponse>> confirmPurchase(
            @Header("Authorization") String authToken,
            @Body ConfirmPurchaseRequest request
    );

    @GET("tickets/purchase")
    Call<ApiResponse<ApiListData<Purchase>>> getPurchaseHistory(
            @Header("Authorization") String authToken
    );
}
