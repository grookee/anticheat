package me.grookee.focus

import me.grookee.focus.check.registry.CheckRegistry
import me.grookee.focus.command.FocusCommand
import me.grookee.focus.config.FocusConfiguration
import me.grookee.focus.config.displayName
import me.grookee.focus.data.PlayerDataManager
import me.grookee.focus.event.CombatListener
import me.grookee.focus.event.PlayerActionListener
import me.grookee.focus.event.PlayerConnectionListener
import me.grookee.focus.event.PlayerMovementListener
import me.grookee.focus.service.AlertService
import me.grookee.focus.service.violation.InMemoryViolationStore
import me.grookee.focus.service.violation.RedisViolationStore
import me.grookee.focus.service.violation.ViolationStore
import me.grookee.focus.task.AnalysisTask
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask

class FocusPlugin : JavaPlugin() {

    lateinit var configuration: FocusConfiguration
        private set

    lateinit var playerDataManager: PlayerDataManager
        private set

    lateinit var checkRegistry: CheckRegistry
        private set

    lateinit var alertService: AlertService
        private set

    lateinit var violationStore: ViolationStore
        private set

    private var analysisTask: BukkitTask? = null

    override fun onEnable() {
        if (!dataFolder.exists()) {
            dataFolder.mkdirs()
        }
        saveDefaultConfig()
        configuration = FocusConfiguration(config)
        initializeViolationStore()
        alertService = AlertService(this)
        playerDataManager = PlayerDataManager(this)
        checkRegistry = CheckRegistry(this).apply { registerDefaults() }

        registerListeners()
        registerCommands()

        startAnalysisTask()

        server.onlinePlayers.forEach { player ->
            val data = playerDataManager.get(player)
            checkRegistry.reset(data)
            data.reset()
        }

        logCheckSummary()
        logger.info("Focus has been enabled with ${checkRegistry.size} checks registered.")
    }

    override fun onDisable() {
        analysisTask?.cancel()
        analysisTask = null
        playerDataManager.online().forEach { data ->
            checkRegistry.reset(data)
            data.reset()
        }
        playerDataManager.clear()
        if (this::violationStore.isInitialized) {
            runCatching { violationStore.close() }
        }
    }

    fun reloadFocusConfiguration() {
        reloadConfig()
        configuration = FocusConfiguration(config)
        initializeViolationStore()
        restartAnalysisTask()
        alertService.reload()
        logCheckSummary()
    }

    private fun registerListeners() {
        val pluginManager = server.pluginManager
        pluginManager.registerEvents(PlayerConnectionListener(this), this)
        pluginManager.registerEvents(PlayerMovementListener(this), this)
        pluginManager.registerEvents(CombatListener(this), this)
        pluginManager.registerEvents(PlayerActionListener(this), this)
    }

    private fun registerCommands() {
        getCommand("focus")?.let { command ->
            val executor = FocusCommand(this)
            command.setExecutor(executor)
            command.tabCompleter = executor
        } ?: Bukkit.getLogger().warning("Focus command could not be registered.")
    }

    private fun initializeViolationStore() {
        val previousStore = if (this::violationStore.isInitialized) violationStore else null
        val newStore = if (configuration.redisSettings.enabled) {
            RedisViolationStore(configuration.redisSettings)
        } else {
            InMemoryViolationStore()
        }
        violationStore = newStore
        if (configuration.redisSettings.enabled) {
            logger.info("Using Redis violation store at ${configuration.redisSettings.host}:${configuration.redisSettings.port}")
        } else if (previousStore is RedisViolationStore) {
            logger.info("Reverted to in-memory violation store")
        } else if (previousStore == null) {
            logger.info("Using in-memory violation store")
        }
        if (previousStore != null && previousStore !== newStore) {
            playerDataManager.online().forEach { data ->
                val snapshot = previousStore.snapshot(data.uuid)
                if (snapshot.isNotEmpty()) {
                    newStore.reset(data.uuid)
                    snapshot.forEach { (check, total) ->
                        if (total > 0) {
                            newStore.increment(data.uuid, check, total)
                        }
                    }
                }
            }
            previousStore.close()
        }
    }

    private fun startAnalysisTask() {
        analysisTask?.cancel()
        analysisTask = AnalysisTask(this, configuration.performance.analysisPlayersPerTick)
            .runTaskTimer(this, 1L, configuration.performance.analysisIntervalTicks)
    }

    private fun restartAnalysisTask() {
        startAnalysisTask()
    }

    private fun logCheckSummary() {
        val counts = checkRegistry.countsByCategory()
        counts.forEach { (category, count) ->
            logger.info(" - ${category.displayName}: $count checks")
        }
    }
}
