package ir.porsa.app

import android.app.Application
import ir.porsa.app.data.assets.TestAssetsRepository
import ir.porsa.app.data.local.PorsaDatabaseRepository
import ir.porsa.app.data.local.UserPreferencesRepository

class PorsaApplication : Application() {
    lateinit var assetsRepository: TestAssetsRepository
        private set
    lateinit var databaseRepository: PorsaDatabaseRepository
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        assetsRepository = TestAssetsRepository(this)
        databaseRepository = PorsaDatabaseRepository(this)
        preferencesRepository = UserPreferencesRepository(this)
    }
}
