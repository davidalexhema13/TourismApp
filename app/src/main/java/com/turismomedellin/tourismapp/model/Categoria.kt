package com.turismomedellin.tourismapp.model

import com.google.gson.annotations.SerializedName

data class DirectionsResponse(
    val routes: List<RouteDir>,
    val status: String
)

data class RouteDir(
    val legs: List<LegDir>,
    @SerializedName("overview_polyline") val overviewPolyline: OverviewPolyline
)

data class LegDir(
    val distance: TextValue,
    val duration: TextValue,
    @SerializedName("start_address") val startAddress: String,
    @SerializedName("end_address") val endAddress: String
)

data class TextValue(
    val text: String,
    val value: Int
)

data class OverviewPolyline(
    val points: String
)