package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.SubcomposeAsyncImage
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_media_download_completed
import studio.acmenra.control.core.ui.generated.resources.events_media_download_failed
import studio.acmenra.control.core.ui.generated.resources.events_media_download_photo
import studio.acmenra.control.core.ui.generated.resources.events_media_download_started
import studio.acmenra.control.core.ui.generated.resources.events_media_download_video
import studio.acmenra.control.core.ui.generated.resources.events_media_fullscreen_enter
import studio.acmenra.control.core.ui.generated.resources.events_media_fullscreen_exit
import studio.acmenra.control.core.ui.generated.resources.events_media_pause
import studio.acmenra.control.core.ui.generated.resources.events_media_play
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_desc
import studio.acmenra.control.core.ui.generated.resources.events_media_preview_error
import studio.acmenra.control.core.ui.generated.resources.events_media_retry
import studio.acmenra.control.core.ui.generated.resources.events_media_video_error
import studio.acmenra.control.core.ui.generated.resources.events_viewer_close
import studio.acmenra.control.core.ui.generated.resources.events_viewer_copy_id
import studio.acmenra.control.core.ui.generated.resources.events_viewer_copy_id_failed
import studio.acmenra.control.core.ui.generated.resources.events_viewer_erroneous_badge
import studio.acmenra.control.core.ui.generated.resources.events_viewer_id_copied
import studio.acmenra.control.core.ui.generated.resources.events_viewer_mark_erroneous
import studio.acmenra.control.core.ui.generated.resources.events_viewer_mark_erroneous_cancel
import studio.acmenra.control.core.ui.generated.resources.events_viewer_mark_erroneous_confirm
import studio.acmenra.control.core.ui.generated.resources.events_viewer_mark_erroneous_title
import studio.acmenra.control.core.ui.generated.resources.events_viewer_mark_erroneous_warning
import studio.acmenra.control.core.ui.generated.resources.events_viewer_placeholder
import studio.acmenra.control.core.ui.generated.resources.ic_broken_image
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_close_fullscreen
import studio.acmenra.control.core.ui.generated.resources.ic_content_copy
import studio.acmenra.control.core.ui.generated.resources.ic_download
import studio.acmenra.control.core.ui.generated.resources.ic_error
import studio.acmenra.control.core.ui.generated.resources.ic_fullscreen
import studio.acmenra.control.core.ui.generated.resources.ic_pause
import studio.acmenra.control.core.ui.generated.resources.ic_play
import studio.acmenra.control.core.ui.generated.resources.ic_refresh
import studio.acmenra.control.core.ui.generated.resources.ic_videocam
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.notice.NoticeController
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.events.domain.model.Event
import studio.acmenra.control.feature.events.presentation.ErroneousConfirmationTarget

@Composable
fun EventViewer(
    event: Event?,
    canAcknowledge: Boolean,
    isMarkingErroneous: Boolean,
    isConfirmationOpen: Boolean,
    onCopyId: (String) -> Unit,
    onRequestMarkErroneous: (String) -> Unit,
    onConfirmMarkErroneous: (String, Long) -> Unit,
    onCancelMarkErroneous: () -> Unit,
    onCloseCompact: (() -> Unit)? = null,
    onOpenVideo: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    timeZone: TimeZone? = null,
    confirmationTarget: ErroneousConfirmationTarget? = null,
    isCompact: Boolean = false,
) {
    if (event == null) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(AmberDimens.CardPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_videocam),
                    contentDescription = null,
                    modifier = Modifier.size(AmberDimens.ListIconCircle),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
                Spacer(modifier = Modifier.height(AmberDimens.GapMedium))
                Text(
                    text = stringResource(Res.string.events_viewer_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val noticeController = koinInject<NoticeController>()
    val clipboardCopier = rememberClipboardCopier()
    val mediaDownloader =
        rememberEventMediaDownloader(
            onDownloadStarted = {
                noticeController.show(Notice.info(title = Res.string.events_media_download_started))
            },
            onDownloadCompleted = {
                noticeController.show(Notice.success(title = Res.string.events_media_download_completed))
            },
            onDownloadFailed = {
                noticeController.show(Notice.error(title = Res.string.events_media_download_failed))
            },
        )

    val isValidVideo = !event.videoUrl.isNullOrBlank() && MediaUrlValidator.isValidMediaUrl(event.videoUrl)
    val isValidPreview = MediaUrlValidator.isValidMediaUrl(event.previewUrl)

    val controller =
        rememberEventMediaPlayerController(
            selectedEventId = event.id,
            videoUrl = if (isValidVideo) event.videoUrl else null,
            isDetailSurfaceVisible = true,
        )

    // Modal pause: opening confirmation dialog pauses media in all states; does not auto-resume
    LaunchedEffect(isConfirmationOpen) {
        if (isConfirmationOpen) {
            controller.pause()
        }
    }

    var isPhotoLightboxOpen by remember(event.id) { mutableStateOf(false) }
    val isFullscreen = controller.isFullscreen || isPhotoLightboxOpen

    val platformFullscreenRequester = rememberPlatformFullscreenRequester()
    PlatformFullscreenSyncEffect(
        isFullscreen = controller.isFullscreen,
        preferLandscape = true,
        onExitRequestedBySystem = {
            controller.setFullscreen(false)
        },
    )

    // Shortcut bridge
    val shortcutBridge =
        remember(controller, isValidVideo, isValidPreview, event.id) {
            EventViewerShortcutBridge(
                controller = controller,
                hasValidVideo = isValidVideo,
                hasFullscreenMedia = isValidVideo || isValidPreview,
                isFullscreen = { isFullscreen },
                toggleFullscreen = {
                    if (isValidVideo) {
                        val target = !controller.isFullscreen
                        if (target) {
                            controller.setFullscreen(true)
                            platformFullscreenRequester.enterFullscreen { controller.setFullscreen(false) }
                        } else {
                            platformFullscreenRequester.exitFullscreen()
                            controller.setFullscreen(false)
                        }
                    } else if (isValidPreview) {
                        isPhotoLightboxOpen = !isPhotoLightboxOpen
                    }
                },
                exitFullscreen = {
                    if (controller.isFullscreen) {
                        platformFullscreenRequester.exitFullscreen()
                        controller.setFullscreen(false)
                    }
                    isPhotoLightboxOpen = false
                },
            )
        }
    RegisterEventViewerShortcutBridge(shortcutBridge)

    val copyIdAction: () -> Unit = {
        clipboardCopier(event.id) { success ->
            if (success) {
                noticeController.show(Notice.success(title = Res.string.events_viewer_id_copied))
            } else {
                noticeController.show(Notice.error(title = Res.string.events_viewer_copy_id_failed))
            }
        }
        onCopyId(event.id)
    }

    val metadataText =
        remember(event.occurredAt, timeZone, event.locationName, event.deviceName) {
            EventViewerMetaFormatter.formatViewerMetadata(
                occurredAt = event.occurredAt,
                businessTimeZone = timeZone,
                locationName = event.locationName,
                deviceName = event.deviceName,
            )
        }

    val iconButtonSize =
        if (isCompact) {
            AmberDimens.EventViewerIconButtonCompact
        } else {
            AmberDimens.EventViewerIconButtonDesktop
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(AmberDimens.CardPadding),
    ) {
        // Header
        if (isCompact) {
            // Compact Header: Row 1 = Title + Close, Row 2 = ID + Badge / Mark Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = event.eventTypeName,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onCloseCompact != null) {
                    IconButton(
                        onClick = onCloseCompact,
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.events_viewer_close),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AmberDimens.GapSmall))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ID: ${event.id}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                    IconButton(
                        onClick = copyIdAction,
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_content_copy),
                            contentDescription = stringResource(Res.string.events_viewer_copy_id),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (event.isErroneous) {
                    ErroneousBadge()
                } else if (canAcknowledge) {
                    OutlinedIconButton(
                        onClick = { onRequestMarkErroneous(event.id) },
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_error),
                            contentDescription = stringResource(Res.string.events_viewer_mark_erroneous),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        } else {
            // Desktop Header: Title (headlineMedium, 28sp), ID + Copy on left, Erroneous badge or ! on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.eventTypeName,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = AmberDimens.GapSmall),
                    ) {
                        Text(
                            text = "ID: ${event.id}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                        IconButton(
                            onClick = copyIdAction,
                            modifier = Modifier.size(iconButtonSize),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_content_copy),
                                contentDescription = stringResource(Res.string.events_viewer_copy_id),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (event.isErroneous) {
                    ErroneousBadge()
                } else if (canAcknowledge) {
                    OutlinedIconButton(
                        onClick = { onRequestMarkErroneous(event.id) },
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_error),
                            contentDescription = stringResource(Res.string.events_viewer_mark_erroneous),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(AmberDimens.GapMedium))

        // Media area (weight(1f) on desktop, bounded height on compact)
        val mediaModifier =
            if (isCompact) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(
                        min = AmberDimens.EventViewerMediaCompactMinHeight,
                        max = AmberDimens.EventViewerMediaCompactMaxHeight,
                    )
            } else {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            }

        Box(
            modifier =
                mediaModifier
                    .clip(RoundedCornerShape(AmberCorners.Large))
                    .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (isValidVideo) {
                EventVideoSurface(
                    controller = controller,
                    modifier = Modifier.fillMaxSize(),
                    previewUrl = if (isValidPreview) event.previewUrl else null,
                    overlay = {
                        EventMediaOverlay(
                            controller = controller,
                            metadataText = metadataText,
                            isCompact = isCompact,
                            onDownloadClick = {
                                mediaDownloader(event.videoUrl, "event_${event.id}.mp4", true)
                            },
                            onFullscreenClick = {
                                val target = !controller.isFullscreen
                                if (target) {
                                    controller.setFullscreen(true)
                                    platformFullscreenRequester.enterFullscreen { controller.setFullscreen(false) }
                                } else {
                                    platformFullscreenRequester.exitFullscreen()
                                    controller.setFullscreen(false)
                                }
                            },
                        )
                    },
                )
            } else {
                // Photo only: SubcomposeAsyncImage with externalImageLoader
                val imageLoader = rememberExternalMediaImageLoader()
                SubcomposeAsyncImage(
                    model = event.previewUrl,
                    imageLoader = imageLoader,
                    contentDescription = stringResource(Res.string.events_media_preview_desc),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(AmberDimens.ListIcon),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    error = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_broken_image),
                                    contentDescription = stringResource(Res.string.events_media_preview_error),
                                    modifier = Modifier.size(AmberDimens.ListIconCircle),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.height(AmberDimens.GapSmall))
                                Text(
                                    text = stringResource(Res.string.events_media_preview_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                )

                // Upper scrim: metadata & download photo
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                                ),
                            ).padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.GapSmall),
                ) {
                    Text(
                        text = metadataText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )

                    IconButton(
                        onClick = {
                            mediaDownloader(event.previewUrl, "event_${event.id}.jpg", false)
                        },
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_download),
                            contentDescription = stringResource(Res.string.events_media_download_photo),
                            tint = Color.White,
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }

                // Bottom scrim: fullscreen lightbox button
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                                ),
                            ).padding(AmberDimens.GapMedium),
                ) {
                    FilledTonalIconButton(
                        onClick = { isPhotoLightboxOpen = true },
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_fullscreen),
                            contentDescription = stringResource(Res.string.events_media_fullscreen_enter),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
            }
        }

        // On Compact, add navigation bars padding to the bottom
        if (isCompact) {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }

    // Photo Fullscreen Lightbox
    if (isPhotoLightboxOpen) {
        Dialog(
            onDismissRequest = { isPhotoLightboxOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black),
            ) {
                ZoomableMediaContainer(
                    zoomEnabled = true,
                    contentAspectRatio = null,
                    resetKey = event.id,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val imageLoader = rememberExternalMediaImageLoader()
                    SubcomposeAsyncImage(
                        model = event.previewUrl,
                        imageLoader = imageLoader,
                        contentDescription = stringResource(Res.string.events_media_preview_desc),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top Controls in Lightbox
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                                ),
                            ).padding(AmberDimens.GapMedium),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { isPhotoLightboxOpen = false },
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.events_viewer_close),
                            tint = Color.White,
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }

                    Row {
                        IconButton(
                            onClick = {
                                mediaDownloader(event.previewUrl, "event_${event.id}.jpg", false)
                            },
                            modifier = Modifier.size(iconButtonSize),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_download),
                                contentDescription = stringResource(Res.string.events_media_download_photo),
                                tint = Color.White,
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }
                }
            }
        }
    }

    // Mark Erroneous Confirmation Dialog
    if (isConfirmationOpen) {
        val targetId = confirmationTarget?.eventId ?: event.id
        val targetVersion = confirmationTarget?.expectedClassificationVersion ?: event.classificationVersion
        AlertDialog(
            onDismissRequest = {
                if (!isMarkingErroneous) onCancelMarkErroneous()
            },
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            title = {
                Text(
                    text = stringResource(Res.string.events_viewer_mark_erroneous_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.events_viewer_mark_erroneous_warning),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmMarkErroneous(targetId, targetVersion)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    enabled = !isMarkingErroneous,
                ) {
                    if (isMarkingErroneous) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AmberDimens.ListIcon),
                            color = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        Text(text = stringResource(Res.string.events_viewer_mark_erroneous_confirm))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelMarkErroneous,
                    enabled = !isMarkingErroneous,
                ) {
                    Text(text = stringResource(Res.string.events_viewer_mark_erroneous_cancel))
                }
            },
        )
    }
}

@Composable
private fun ErroneousBadge() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(AmberCorners.Small),
    ) {
        Text(
            text = stringResource(Res.string.events_viewer_erroneous_badge),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.labelMedium,
            modifier =
                Modifier.padding(
                    horizontal = AmberDimens.EventViewerErroneousBadgePaddingH,
                    vertical = AmberDimens.EventViewerErroneousBadgePaddingV,
                ),
        )
    }
}

private enum class PlayerTimelineStage {
    PREVIEW_ONLY,
    LOADING,
    READY,
    ERROR,
}

private val EventMediaPlayerState.stage: PlayerTimelineStage
    get() =
        when (this) {
            is EventMediaPlayerState.PreviewOnly -> PlayerTimelineStage.PREVIEW_ONLY
            is EventMediaPlayerState.Loading -> PlayerTimelineStage.LOADING
            is EventMediaPlayerState.Ready -> PlayerTimelineStage.READY
            is EventMediaPlayerState.Error -> PlayerTimelineStage.ERROR
        }

@Composable
private fun EventMediaOverlay(
    controller: EventMediaPlayerController,
    metadataText: String,
    isCompact: Boolean,
    onDownloadClick: () -> Unit,
    onFullscreenClick: () -> Unit,
) {
    val state = controller.state.value
    val isFullscreen = controller.isFullscreen
    val iconButtonSize =
        if (isCompact) {
            AmberDimens.EventViewerIconButtonCompact
        } else {
            AmberDimens.EventViewerIconButtonDesktop
        }

    Box(modifier = Modifier.fillMaxSize()) {
        // Upper scrim: metadata & download video
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                        ),
                    ).padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.GapSmall),
        ) {
            Text(
                text = metadataText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            IconButton(
                onClick = onDownloadClick,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(iconButtonSize),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_download),
                    contentDescription = stringResource(Res.string.events_media_download_video),
                    tint = Color.White,
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            }
        }

        // Bottom controls overlay: Play/Pause, Timeline / Loading / Error, Fullscreen
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                        ),
                    ).padding(AmberDimens.GapMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                // Play / Pause
                val isPlaying = (state as? EventMediaPlayerState.Ready)?.isPlaying == true
                FilledIconButton(
                    onClick = { controller.togglePlayPause() },
                    modifier = Modifier.size(iconButtonSize),
                    colors =
                        IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play,
                            ),
                        contentDescription =
                            stringResource(
                                if (isPlaying) Res.string.events_media_pause else Res.string.events_media_play,
                            ),
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                }

                // Middle: Timeline / Loading / Error
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = state.stage,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "player-controls-timeline",
                    ) { stage ->
                        when (stage) {
                            PlayerTimelineStage.READY -> {
                                val readyState = controller.state.value as? EventMediaPlayerState.Ready
                                AmberVideoSlider(
                                    progressFraction = readyState?.progressFraction ?: 0f,
                                    durationMs = readyState?.durationMs ?: 0L,
                                    onSeekCommit = { controller.seekTo(it) },
                                )
                            }
                            PlayerTimelineStage.LOADING -> {
                                AmberLoadingTrack()
                            }
                            PlayerTimelineStage.ERROR -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.events_media_video_error),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                                    IconButton(
                                        onClick = { controller.retry() },
                                        modifier = Modifier.size(iconButtonSize),
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_refresh),
                                            contentDescription = stringResource(Res.string.events_media_retry),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(AmberDimens.ListIcon),
                                        )
                                    }
                                }
                            }
                            PlayerTimelineStage.PREVIEW_ONLY -> {
                                Spacer(modifier = Modifier.height(AmberDimens.EventViewerSliderTrackHeight))
                            }
                        }
                    }
                }

                // Fullscreen button
                FilledTonalIconButton(
                    onClick = onFullscreenClick,
                    modifier = Modifier.size(iconButtonSize),
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (isFullscreen) {
                                    Res.drawable.ic_close_fullscreen
                                } else {
                                    Res.drawable.ic_fullscreen
                                },
                            ),
                        contentDescription =
                            stringResource(
                                if (isFullscreen) {
                                    Res.string.events_media_fullscreen_exit
                                } else {
                                    Res.string.events_media_fullscreen_enter
                                },
                            ),
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                }
            }
        }
    }
}
