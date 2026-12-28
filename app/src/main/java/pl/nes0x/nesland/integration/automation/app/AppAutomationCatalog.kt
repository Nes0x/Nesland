package pl.nes0x.nesland.integration.automation.app

/** Single host-owned allowlist for App Action, App State and App Event. */
object AppAutomationCatalog {
    val entries: List<AppAutomationSetting> by lazy {
        (islandLayoutOptions() + islandContentOptions() + appInterfaceOptions() +
            islandVibrationOptions() + islandSourceOptions() + islandOverviewOptions()).also { list ->
            check(list.map { it.id }.distinct().size == list.size)
        }
    }

    private val byId by lazy { entries.associateBy { it.id } }
    private val byPreference by lazy {
        entries.flatMap { entry -> entry.preferenceKeys.map { it to entry } }
            .groupBy({ it.first }, { it.second })
    }

    fun find(id: String): AppAutomationSetting? = byId[id]

    fun changedByPreference(key: String): List<AppAutomationSetting> =
        byPreference[key.substringBefore('@')].orEmpty()
}
