package com.openscaleapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openscaleapp.di.ApplicationScope
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.repository.ProfileRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_profile",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_PROFILE_PREFS,
                keysToMigrate = setOf(KEY_GENDER_NAME, KEY_HEIGHT_NAME, KEY_AGE_NAME)
            )
        )
    }
)

private const val LEGACY_PROFILE_PREFS = "chipsea_user_profile"
private const val KEY_GENDER_NAME = "gender"
private const val KEY_HEIGHT_NAME = "height_cm"
private const val KEY_AGE_NAME = "age_years"

@Singleton
class DataStoreProfileRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val applicationScope: CoroutineScope
) : ProfileRepository {

    private val dataStore = context.userProfileDataStore

    override val userProfile: StateFlow<UserProfile> = dataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val genderName = prefs[KEY_GENDER] ?: Gender.MALE.name
            val gender = runCatching { Gender.valueOf(genderName) }.getOrDefault(Gender.MALE)
            val height = prefs[KEY_HEIGHT] ?: 178f
            val age = prefs[KEY_AGE] ?: 31
            UserProfile(gender = gender, heightCm = height, ageYears = age)
        }
        .stateIn(
            scope = applicationScope,
            started = SharingStarted.Eagerly,
            initialValue = UserProfile()
        )

    override suspend fun saveProfile(profile: UserProfile) {
        dataStore.edit { prefs ->
            prefs[KEY_GENDER] = profile.gender.name
            prefs[KEY_HEIGHT] = profile.heightCm
            prefs[KEY_AGE] = profile.ageYears
        }
    }

    companion object {
        private val KEY_GENDER = stringPreferencesKey(KEY_GENDER_NAME)
        private val KEY_HEIGHT = floatPreferencesKey(KEY_HEIGHT_NAME)
        private val KEY_AGE = intPreferencesKey(KEY_AGE_NAME)
    }
}
