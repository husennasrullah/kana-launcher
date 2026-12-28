package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.parent.data.remote.dto.*
import com.kidslaunch.shared.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

data class FamilyPage(
    val devices: List<FamilyDevice> = emptyList(),
    val device: FamilyDevice? = null,
    val detail: FamilyDetail? = null,
    val rules: List<ScreenTimeRuleDto> = emptyList(),
    val apps: List<WhitelistedAppDto> = emptyList(),
    val usage: List<UsageDayDto> = emptyList(),
    val board: MissionBoard? = null,
    val commands: List<RemoteCommandDto> = emptyList(),
)

sealed interface FamilyAction {
    data class Invite(val role: String): FamilyAction
    data class Preview(val code: String): FamilyAction
    data class Claim(val code: String): FamilyAction
    data class Confirm(val id: String): FamilyAction
    data class Cancel(val id: String): FamilyAction
    data class Remove(val id: String): FamilyAction
    data class Role(val id: String, val role: String): FamilyAction
    data class Rule(val day: Int, val rule: UpsertRuleRequest): FamilyAction
    data class Toggle(val id: String, val enabled: Boolean): FamilyAction
    data class Command(val type: CommandType): FamilyAction
    data class Mission(val input: NewMission): FamilyAction
    data class Decision(val item: MissionItem, val approve: Boolean): FamilyAction
}

class FamilyRepository @Inject constructor(private val api: ApiService) {
    suspend fun load(id: String?) = apiCall {
        val devices = api.familyDevices().requireData()
        val device = devices.find { it.id == id }
        if (id == null || device == null) return@apiCall FamilyPage(devices)
        val detail = api.family(id).requireData()
        if (detail.role == "OWNER") return@apiCall FamilyPage(devices, device, detail)
        coroutineScope {
            val rules = async { api.getRules(id).requireData() }
            val apps = async { api.getApps(id).requireData() }
            val today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Jakarta"))
            val usage = async { api.getUsage(id, today.minusDays(6).toString(), today.toString()).requireData().days }
            val board = async { api.missions(id).requireData() }
            val commands = async { api.getCommands(id).requireData() }
            FamilyPage(devices, device, detail, rules.await(), apps.await(), usage.await(), board.await(), commands.await())
        }
    }

    suspend fun send(id: String?, action: FamilyAction) = apiCall<FamilyReply?> {
        if (action is FamilyAction.Preview) return@apiCall api.previewInvite(mapOf("code" to action.code)).requireData()
        if (action is FamilyAction.Claim) return@apiCall api.claimInvite(mapOf("code" to action.code)).requireData()
        val hp = requireNotNull(id)
        when (action) {
            is FamilyAction.Invite -> return@apiCall api.invite(hp, mapOf("role" to action.role)).requireData()
            is FamilyAction.Confirm -> api.confirmInvite(hp, action.id).requireData()
            is FamilyAction.Cancel -> api.cancelInvite(hp, action.id).requireData()
            is FamilyAction.Remove -> api.revoke(hp, action.id).requireData()
            is FamilyAction.Role -> api.changeRole(hp, action.id, mapOf("role" to action.role)).requireData()
            is FamilyAction.Rule -> api.upsertRule(hp, action.day, action.rule).requireData()
            is FamilyAction.Toggle -> api.updateApp(hp, action.id, UpdateAppRequest(isEnabled = action.enabled)).requireData()
            is FamilyAction.Command -> api.sendCommand(hp, CreateCommandRequest(action.type)).requireData()
            is FamilyAction.Mission -> api.createMission(hp, action.input).requireData()
            is FamilyAction.Decision -> api.decideMission(hp, action.item.id, MissionDecision(
                action.item.revision, if (action.approve) "APPROVE" else "RETRY")).requireData()
            else -> error("Permintaan tidak dikenal")
        }
        null
    }
}
