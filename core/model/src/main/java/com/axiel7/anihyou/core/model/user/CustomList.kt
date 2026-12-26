package com.axiel7.anihyou.core.model.user

import androidx.compose.runtime.Stable

@Stable
data class CustomList(
    val list: String?, // name from the api
    val changedLocally: Boolean = false, // locally changed and stores into localName
    val localOnly: Boolean = false, // local name only and stored in localName
    val localName: String? = null, // name which gets changed locally and stored in list
) {
    val name : String
        get() = localName ?: list ?: "" // normally shouldn't return "" but just in case
}
