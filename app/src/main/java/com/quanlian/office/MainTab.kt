package com.quanlian.office

/**
 * 底部导航标签定义。
 * route 为 null 表示原生页面；非 null 表示承载云枢官方移动端 H5 的 WebView 页面，
 * 取值是附加在入口地址（{server}/mobile/）后的 hash 路由，空串表示入口默认页。
 */
enum class MainTab(val menuId: Int, val titleRes: Int, val route: String?) {
    HOME(R.id.nav_home, R.string.tab_home, ""),
    WORKBENCH(R.id.nav_workbench, R.string.tab_workbench, "#/apps"),
    TODO(R.id.nav_todo, R.string.tab_todo, "#/my-instances/workitems"),
    CONTACTS(R.id.nav_contacts, R.string.tab_contacts, null),
    PROFILE(R.id.nav_me, R.string.tab_me, null);

    val isWeb: Boolean get() = route != null

    companion object {
        fun fromMenuId(id: Int): MainTab? = entries.firstOrNull { it.menuId == id }
    }
}
