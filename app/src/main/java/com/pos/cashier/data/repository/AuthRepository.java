package com.pos.cashier.data.repository;

import com.pos.cashier.data.model.ApiResponse;
import com.pos.cashier.data.model.LoginRequest;
import com.pos.cashier.data.model.LoginResponse;
import com.pos.cashier.network.ApiService;
import com.pos.cashier.util.TokenManager;

import retrofit2.Response;

/**
 * Executes Retrofit calls synchronously via Call.execute().
 * Must be called from a background thread (handled by the ViewModel).
 */
public class AuthRepository {

    private final ApiService    api;
    private final TokenManager  tokenManager;

    public AuthRepository(ApiService api, TokenManager tokenManager) {
        this.api          = api;
        this.tokenManager = tokenManager;
    }

    public Result<LoginResponse> login(String username, String password) {
        try {
            Response<ApiResponse<LoginResponse>> response =
                    api.login(new LoginRequest(username, password)).execute();

            if (response.isSuccessful()
                    && response.body() != null
                    && response.body().isSuccess()
                    && response.body().getData() != null) {

                LoginResponse data = response.body().getData();
                tokenManager.setToken(data.getToken());
                tokenManager.setUsername(data.getUsername());
                return Result.success(data);
            }

            String msg = (response.body() != null) ? response.body().getMessage() : "Login failed";
            return Result.error(msg);

        } catch (Exception e) {
            return Result.error("Network error: " + e.getMessage());
        }
    }

    public void logout() {
        tokenManager.clear();
    }
}
