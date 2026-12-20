package com.quanlian.office.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.quanlian.office.R

/** P2 原生导航路由（Demo 阶段，未通过接口验证的业务不进入正式导航）。 */
object NativeRoutes {
    const val WORKSPACE = "workspace"
    const val MESSAGE = "message"
    const val TODO = "todo"
    const val APPS = "apps"
    const val PROFILE = "profile"
}

data class NativeTab(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
)

/** 底部导航目标：首页 / 消息 / 待办 / 应用 / 我的（与长期导航规划一致；消息/待办/应用当前为静态占位，不展示虚构数据）。 */
val NativeTabs: List<NativeTab> = listOf(
    NativeTab(NativeRoutes.WORKSPACE, R.string.nav_workspace, R.drawable.ic_nav_home, R.string.p2_hero_title),
    NativeTab(NativeRoutes.MESSAGE, R.string.nav_message, R.drawable.ic_nav_message, R.string.nav_message),
    NativeTab(NativeRoutes.TODO, R.string.nav_todo, R.drawable.ic_nav_todo, R.string.nav_todo),
    NativeTab(NativeRoutes.APPS, R.string.nav_apps, R.drawable.ic_nav_apps, R.string.nav_apps),
    NativeTab(NativeRoutes.PROFILE, R.string.nav_profile, R.drawable.ic_nav_profile, R.string.p2_profile_title),
)
