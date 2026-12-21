package com.kidslaunch.parent.data.local

import com.kidslaunch.shared.security.KeystoreTokenCipher
import javax.inject.Inject
import javax.inject.Singleton

/** Alias tidak boleh diganti: token yang sudah tersimpan memakai kunci ini. */
@Singleton
class TokenCipher @Inject constructor() : KeystoreTokenCipher("parent_auth_tokens_v1")
