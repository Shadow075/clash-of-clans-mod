package com.coctimers.app.data.parser

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CocExportRoot(
    val tag: String? = null,
    val timestamp: Long? = null,
    val buildings: List<CocExportItem> = emptyList(),
    val traps: List<CocExportItem> = emptyList(),
    val units: List<CocExportItem> = emptyList(),
    val heroes: List<CocExportItem> = emptyList(),
    val spells: List<CocExportItem> = emptyList(),
    val pets: List<CocExportItem> = emptyList(),
    @SerialName("siege_machines")
    val siegeMachines: List<CocExportItem> = emptyList(),
    val buildings2: List<CocExportItem> = emptyList(),
    val traps2: List<CocExportItem> = emptyList(),
    val units2: List<CocExportItem> = emptyList(),
    val heroes2: List<CocExportItem> = emptyList()
)

@Serializable
data class CocExportItem(
    val data: Int = 0,
    val lvl: Int? = null,
    val timer: Long? = null,
    val cnt: Int? = null,
    @SerialName("helper_recurrent")
    val helperRecurrent: Boolean? = null
)
