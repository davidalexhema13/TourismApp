package com.turismomedellin.tourismapp.ui.model

data class RoutesRequest(
    val origin: RouteWaypoint,
    val destination: RouteWaypoint,
    val travelMode: String = "WALK",
    val routingPreference: String = "TRAFFIC_UNAWARE",
    val polylineQuality: String = "HIGH_QUALITY"
)

data class RouteWaypoint(
    val location: RouteLocation
)

data class RouteLocation(
    val latLng: RouteLatLng
)

data class RouteLatLng(
    val latitude: Double,
    val longitude: Double
)

data class RoutesResponse(
    val routes: List<RouteResult> = emptyList()
)

data class RouteResult(
    val polyline: EncodedPolyline
)

data class EncodedPolyline(
    val encodedPolyline: String
)