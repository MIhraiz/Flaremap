# Flaremap desktop: ProGuard rules added to Compose's defaults for the release build (ADR 0002).

# ProGuard 7.8.0 fails on PersonEditorProcessor.finishSave, whose `emit(if (refused) refusal(...) else ...)` pushes
# `this` for the private `emit` helper before a branch and keeps it in a local across the suspending `refusal` on one
# path only. `emit` does not use `this`, so method/marking/static makes it static, and the optimizer then cannot take
# that `this` back out of finishSave ("Can't remove complex pattern of entries from stack"). Keeping `emit` as it is
# leaves the call as compiled; the method may still be removed if unused and renamed (S840).
-keepclassmembers,allowshrinking,allowobfuscation class com.raddware.flaremap.feature.people.impl.editor.PersonEditorProcessor {
    private java.lang.Object emit(kotlinx.coroutines.flow.FlowCollector, com.raddware.flaremap.feature.people.impl.editor.PersonEditorPartial, kotlin.coroutines.Continuation);
}
