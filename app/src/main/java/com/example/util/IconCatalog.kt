package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(
    val key: String,
    val labelFr: String,
    val icon: ImageVector
)

object IconCatalog {
    val all: List<IconOption> = listOf(
        IconOption("home", "Logement", Icons.Rounded.Home),
        IconOption("restaurant", "Alimentation", Icons.Rounded.Restaurant),
        IconOption("car", "Transport", Icons.Rounded.DirectionsCar),
        IconOption("health", "Santé", Icons.Rounded.LocalHospital),
        IconOption("shopping", "Achats", Icons.Rounded.ShoppingBag),
        IconOption("bolt", "Factures", Icons.Rounded.Bolt),
        IconOption("phone", "Télécom", Icons.Rounded.PhoneAndroid),
        IconOption("school", "Éducation", Icons.Rounded.School),
        IconOption("work", "Salaire", Icons.Rounded.Work),
        IconOption("business", "Business", Icons.Rounded.Storefront),
        IconOption("savings", "Épargne", Icons.Rounded.Savings),
        IconOption("bank", "Banque", Icons.Rounded.AccountBalance),
        IconOption("cash", "Espèces", Icons.Rounded.Payments),
        IconOption("wallet", "Portefeuille", Icons.Rounded.AccountBalanceWallet),
        IconOption("flight", "Voyage", Icons.Rounded.Flight),
        IconOption("gift", "Cadeau", Icons.Rounded.CardGiftcard),
        IconOption("sports", "Loisirs", Icons.Rounded.FitnessCenter),
        IconOption("tag", "Autre", Icons.Rounded.Tag)
    )

    private val byKey: Map<String, ImageVector> = all.associate { it.key to it.icon }

    fun iconFor(key: String?): ImageVector = byKey[key] ?: Icons.Rounded.Tag
}
