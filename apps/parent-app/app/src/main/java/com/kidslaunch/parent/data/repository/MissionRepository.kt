package com.kidslaunch.parent.data.repository

import com.kidslaunch.parent.data.remote.ApiService
import com.kidslaunch.shared.*
import javax.inject.Inject

class MissionRepository @Inject constructor(private val api: ApiService) {
    suspend fun load(device: String) = apiCall { api.missions(device).requireData() }
    suspend fun create(device: String, input: NewMission) = apiCall { api.createMission(device, input).requireData() }
    suspend fun stop(device: String, id: String) = apiCall { api.archiveMission(device, id).requireData() }
    suspend fun decide(device: String, item: MissionItem, approve: Boolean) = apiCall {
        val body = MissionDecision(item.revision, if (approve) "APPROVE" else "RETRY")
        api.decideMission(device, item.id, body).requireData()
    }
}
