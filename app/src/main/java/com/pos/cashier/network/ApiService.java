package com.pos.cashier.network;

import com.pos.cashier.data.model.ApiResponse;
import com.pos.cashier.data.model.ItemResponse;
import com.pos.cashier.data.model.LoginRequest;
import com.pos.cashier.data.model.LoginResponse;
import com.pos.cashier.data.model.SaleRequest;
import com.pos.cashier.data.model.SaleResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface ApiService {

    @POST("api/v1/auth/login")
    Call<ApiResponse<LoginResponse>> login(@Body LoginRequest request);

    @GET("api/v1/items/barcode/{barcode}")
    Call<ApiResponse<ItemResponse>> getItemByBarcode(@Path("barcode") String barcode);

    @POST("api/v1/sales")
    Call<ApiResponse<SaleResponse>> processSale(@Body SaleRequest request);
}
