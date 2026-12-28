package com.kidslaunch.shared

data class MissionBoard(
    val enabled: Boolean,
    val date: String,
    val bonus: Int,
    val stars: Int,
    val items: List<MissionItem>,
    val templates: List<MissionTemplate>,
    val history: List<MissionItem>,
    val timeAvailable: Boolean,
)

data class MissionItem(
    val id: String, val title: String, val status: String, val revision: Int,
    val date: String, val minutes: Int, val bonus: Int, val missionId: String,
) {
    val canSubmit get() = status == "OPEN" || status == "RETRY"
    val key get() = "$id:$revision"
}

data class MissionTemplate(val id: String, val title: String, val days: List<Int>, val minutes: Int)
data class NewMission(val title: String, val days: List<Int>, val minutes: Int)
data class MissionDecision(val revision: Int, val action: String)
data class MissionSubmission(val revision: Int)
