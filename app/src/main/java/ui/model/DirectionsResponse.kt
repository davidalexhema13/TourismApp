package com.turismomedellin.tourismapp.ui.model

data class DirectionsResponse(
    val status: String,
    val routes: List<Route>
)

data class Route(
    val overview_polyline: OverviewPolyline,
    val legs: List<Leg>
)

data class OverviewPolyline(
    val points: String
)

data class Leg(
    val distance: TextValue,
    val duration: TextValue
)

data class TextValue(
    val text: String,
    val value: Int
)