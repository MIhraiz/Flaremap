package com.raddware.flaremap.core.data

import com.raddware.flaremap.core.common.AppDirectories
import com.raddware.flaremap.core.common.AppDispatchers
import com.raddware.flaremap.core.data.illnesses.BuiltInTemplates
import com.raddware.flaremap.core.data.illnesses.JsonTemplateRepository
import com.raddware.flaremap.core.data.illnesses.TemplateRepository
import com.raddware.flaremap.core.data.meals.BuiltInStarterTags
import com.raddware.flaremap.core.data.meals.JsonStarterTagRepository
import com.raddware.flaremap.core.data.meals.StarterTagRepository
import com.raddware.flaremap.core.data.trackers.BuiltInTrackers
import com.raddware.flaremap.core.data.trackers.JsonTrackerDefinitionRepository
import com.raddware.flaremap.core.data.trackers.TrackerDefinitionRepository
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * The definitions of this module. `AppDirectories` is implemented in `:composeApp`, which lists this module from C15;
 * until then the graph is checked only by this module's test application, with a stand-in `AppDirectories`.
 */
@Module(includes = [DataDaoModule::class, DataLogDaoModule::class])
@ComponentScan
public class DataModule {
    @Single
    internal fun database(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
        appDatabase(directories, dispatchers)

    @Single
    internal fun starterTags(): StarterTagRepository = JsonStarterTagRepository(BuiltInStarterTags.JSON)

    @Single
    internal fun trackerDefinitions(): TrackerDefinitionRepository =
        JsonTrackerDefinitionRepository(BuiltInTrackers.JSON)

    @Single
    internal fun templateRepository(): TemplateRepository = JsonTemplateRepository(BuiltInTemplates.JSON)
}
