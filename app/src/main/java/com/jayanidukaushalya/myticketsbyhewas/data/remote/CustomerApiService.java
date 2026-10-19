package com.jayanidukaushalya.myticketsbyhewas.data.remote;

import com.jayanidukaushalya.myticketsbyhewas.data.model.ApiResponse;
import com.jayanidukaushalya.myticketsbyhewas.data.model.Customer;
import com.jayanidukaushalya.myticketsbyhewas.data.model.LinkCustomerRequest;
import com.jayanidukaushalya.myticketsbyhewas.data.model.UpdateCustomerRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.PUT;

public interface CustomerApiService {

    @GET("customers/me")
    Call<ApiResponse<Customer>> getCustomerByUid(@Header("Authorization") String authToken);

    @PATCH("customers/me")
    Call<ApiResponse<Customer>> updateCustomerProfile(
            @Header("Authorization") String authToken,
            @Body UpdateCustomerRequest request
    );

    @PUT("customers/link")
    Call<ApiResponse<Customer>> linkCustomerToFirebaseUid(
            @Header("Authorization") String authToken,
            @Body LinkCustomerRequest request
    );
}
