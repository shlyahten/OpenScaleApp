package com.openscaleapp.domain.repository

import com.openscaleapp.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

interface ProfileRepository {
    val userProfile: StateFlow<UserProfile>
    suspend fun saveProfile(profile: UserProfile)
}
