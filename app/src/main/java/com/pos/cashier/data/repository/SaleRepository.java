package com.pos.cashier.data.repository;

import com.pos.cashier.data.model.ApiResponse;
import com.pos.cashier.data.model.ItemResponse;
import com.pos.cashier.data.model.SaleRequest;
import com.pos.cashier.data.model.SaleResponse;
import com.pos.cashier.network.ApiService;

import retrofit2.Response;

/**
 * All calls use Call.execute() — must be called from a background thread.
 */
public class SaleRepository {

    private final ApiService api;

    public SaleRepository(ApiService api) {
        this.api = api;
    }

    public Result<ItemResponse> getItemByBarcode(String barcode) {
        try {
            Response<ApiResponse<ItemResponse>> response =
                    api.getItemByBarcode(barcode).execute();

            if (response.isSuccessful()
                    && response.body() != null
                    && response.body().isSuccess()
                    && response.body().getData() != null) {
                return Result.success(response.body().getData());
            }

            String msg = (response.body() != null) ? response.body().getMessage() : "Item not found";
            return Result.error(msg);

        } catch (Exception e) {
            return Result.error("Network error: " + e.getMessage());
        }
    }

    public Result<SaleResponse> processSale(SaleRequest request) {
        try {
            Response<ApiResponse<SaleResponse>> response =
                    api.processSale(request).execute();

            if (response.isSuccessful()
                    && response.body() != null
                    && response.body().isSuccess()
                    && response.body().getData() != null) {
                return Result.success(response.body().getData());
            }

            String msg = (response.body() != null) ? response.body().getMessage() : "Sale failed";
            return Result.error(msg);

        } catch (Exception e) {
            return Result.error("Network error: " + e.getMessage());
        }
    }
}
