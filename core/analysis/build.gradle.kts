plugins {
    id("flaremap.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Pure computations over plain series, with `core:common`'s results; nothing else (P1 plan, decision 2).
            api(project(":core:common"))
        }
    }
}
