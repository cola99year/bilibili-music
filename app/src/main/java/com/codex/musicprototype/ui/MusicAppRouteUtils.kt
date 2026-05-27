package com.codex.musicprototype

/**
 * 判断当前路由是否为播放器路由。
 */
internal fun String?.isPlayerDestination(): Boolean = this?.startsWith("player") == true

/**
 * 判断当前路由是否为设置页路由。
 */
internal fun String?.isSettingsDestination(): Boolean = this?.startsWith("settings") == true

/**
 * 判断当前路由是否为歌单详情路由。
 */
internal fun String?.isPlaylistDestination(): Boolean = this?.startsWith("playlist") == true

/**
 * 判断转场期间是否需要保留底层页面静止不动。
 */
internal fun String?.shouldKeepUnderlyingScreenStill(): Boolean =
    isPlayerDestination() || isSettingsDestination() || isPlaylistDestination()

/**
 * 对负数下标执行安全取模。
 */
internal fun Int.floorMod(size: Int): Int = ((this % size) + size) % size
