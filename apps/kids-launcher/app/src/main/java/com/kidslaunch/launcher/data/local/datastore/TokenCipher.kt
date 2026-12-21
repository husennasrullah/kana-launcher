package com.kidslaunch.launcher.data.local.datastore

import com.kidslaunch.shared.security.KeystoreTokenCipher
import javax.inject.Inject
import javax.inject.Singleton

/** Kunci Keystore untuk deviceToken. Alias tidak boleh diganti setelah rilis. */
@Singleton
class TokenCipher @Inject constructor() : KeystoreTokenCipher("child_device_token_v1")
