package com.turismomedellin.tourismapp.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RoutesRetrofitClient {

    private const val BASE_URL = "https://maps.googleapis.com/"

    val directionsService: DirectionsService by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DirectionsService::class.java)

    }
}