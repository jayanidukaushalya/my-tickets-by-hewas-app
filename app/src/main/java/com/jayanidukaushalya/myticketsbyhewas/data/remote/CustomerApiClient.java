package com.jayanidukaushalya.myticketsbyhewas.data.remote;

import com.jayanidukaushalya.myticketsbyhewas.data.model.Customer;

public interface CustomerApiClient {

    void getCustomerByUid(String token, CustomerCallback callback);

    void linkCustomerToFirebaseUid(String email, String firstName, String lastName, String token, CustomerCallback callback);

    void updateCustomerProfile(String token, String firstName, String lastName, String phone, CustomerCallback callback);

    interface CustomerCallback {
        void onSuccess(Customer customer);
        void onFailure(String errorMessage);
    }
}
