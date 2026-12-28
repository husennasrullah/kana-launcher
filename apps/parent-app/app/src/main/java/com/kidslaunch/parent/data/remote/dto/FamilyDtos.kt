package com.kidslaunch.parent.data.remote.dto

data class FamilyDevice(val id: String, val deviceName: String, val role: String, val ready: Boolean)
data class FamilyPerson(val name: String, val email: String?)
data class FamilyMember(val id: String, val role: String, val user: FamilyPerson)
data class FamilyInvite(val id: String, val role: String, val claimant: FamilyPerson?, val expiresAt: String)
data class FamilyActivity(val actor: FamilyPerson?, val action: String, val createdAt: String)
data class FamilyDetail(
    val role: String, val enabled: Boolean, val ready: Boolean,
    val members: List<FamilyMember>, val invites: List<FamilyInvite>, val activity: List<FamilyActivity>,
)
data class FamilyReply(val role: String?, val code: String?, val ok: Boolean)
