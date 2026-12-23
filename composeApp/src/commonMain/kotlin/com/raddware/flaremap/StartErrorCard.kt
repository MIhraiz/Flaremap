package com.raddware.flaremap

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.raddware.flaremap.core.designsystem.AppBannerDismiss
import com.raddware.flaremap.core.designsystem.AppStatus
import com.raddware.flaremap.core.designsystem.AppStatusAction
import com.raddware.flaremap.core.designsystem.AppStatusCard
import com.raddware.flaremap.core.designsystem.AppStatusKind

/**
 * [notice] as the status card. [onTryAgain] makes the copy again, on the cards it can help; [onDismiss] is there on
 * the screen only, because in the question the card goes with the next try or with the question.
 */
@Composable
internal fun StartErrorCard(
    notice: StartErrorNotice,
    onTryAgain: (() -> Unit)?,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val texts = strings.shell.startError
    AppStatusCard(
        status = notice.status(texts),
        modifier = modifier,
        action = onTryAgain?.takeIf { notice.asksForCopyAgain }?.let { AppStatusAction(strings.ui.retry, it) },
        dismiss = onDismiss?.let { AppBannerDismiss(texts.dismiss, it) },
    )
}

private val StartErrorNotice.asksForCopyAgain: Boolean
    get() = this == StartErrorNotice.CopyNotWritten || this == StartErrorNotice.UnlockNotConfirmed

private fun StartErrorNotice.status(texts: ShellStrings.StartError): AppStatus {
    val fresh = texts.startFresh
    return when (this) {
        is StartErrorNotice.CopySaved -> AppStatus(AppStatusKind.Success, texts.copySaved, texts.copySavedLine(name))

        StartErrorNotice.CopyNotWritten -> failure(texts.copyNotWritten, texts.copyNotWrittenLine)

        StartErrorNotice.CopyNotRead -> failure(texts.copyNotRead, texts.copyNotReadLine)

        StartErrorNotice.UnlockNotConfirmed -> failure(texts.unlockNotConfirmed, texts.unlockNotConfirmedLine)

        StartErrorNotice.UpdateNotBuilt ->
            AppStatus(AppStatusKind.Info, texts.updateNotBuilt, texts.updateNotBuiltLine)

        StartErrorNotice.NothingDeleted -> failure(fresh.nothingDeleted, fresh.nothingDeletedLine)

        StartErrorNotice.DeleteBroke -> failure(fresh.deleteBroke, fresh.deleteBrokeLine)

        StartErrorNotice.DeleteUnfinished -> failure(fresh.unfinishedTitle, fresh.unfinishedText)
    }
}

private fun failure(title: String, line: String) = AppStatus(AppStatusKind.Failure, title, line)
