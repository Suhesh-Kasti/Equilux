package com.equilux.core.design.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private fun materialIcon(
    name: String,
    pathData: String,
): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f,
        ).apply {
            addGroup(name = name, translationY = 960f)
            addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                fill = SolidColor(Color.Black),
            )
            clearGroup()
        }.build()

object EqIcons {
    val Home: ImageVector by lazy { materialIcon("Home", P_HOME) }
    val HomeFilled: ImageVector by lazy { materialIcon("HomeFilled", P_HOME_FILLED) }
    val MoveSteps: ImageVector by lazy { materialIcon("MoveSteps", P_MOVE_STEPS) }
    val MoveStepsFilled: ImageVector by lazy { materialIcon("MoveStepsFilled", P_MOVE_STEPS_FILLED) }
    val Fuel: ImageVector by lazy { materialIcon("Fuel", P_FUEL) }
    val FuelFilled: ImageVector by lazy { materialIcon("FuelFilled", P_FUEL_FILLED) }
    val Train: ImageVector by lazy { materialIcon("Train", P_TRAIN) }
    val TrainFilled: ImageVector by lazy { materialIcon("TrainFilled", P_TRAIN_FILLED) }
    val Add: ImageVector by lazy { materialIcon("Add", P_ADD) }
    val Settings: ImageVector by lazy { materialIcon("Settings", P_SETTINGS) }
    val SettingsFilled: ImageVector by lazy { materialIcon("SettingsFilled", P_SETTINGS_FILLED) }
    val Person: ImageVector by lazy { materialIcon("Person", P_PERSON) }
    val PersonFilled: ImageVector by lazy { materialIcon("PersonFilled", P_PERSON_FILLED) }
    val Close: ImageVector by lazy { materialIcon("Close", P_CLOSE) }
    val Check: ImageVector by lazy { materialIcon("Check", P_CHECK) }
    val CheckCircle: ImageVector by lazy { materialIcon("CheckCircle", P_CHECK_CIRCLE) }
    val ArrowBack: ImageVector by lazy { materialIcon("ArrowBack", P_ARROW_BACK) }
    val ChevronRight: ImageVector by lazy { materialIcon("ChevronRight", P_CHEVRON_RIGHT) }
    val ChevronLeft: ImageVector by lazy { materialIcon("ChevronLeft", P_CHEVRON_LEFT) }
    val ExpandMore: ImageVector by lazy { materialIcon("ExpandMore", P_EXPAND_MORE) }
    val ExpandLess: ImageVector by lazy { materialIcon("ExpandLess", P_EXPAND_LESS) }
    val Search: ImageVector by lazy { materialIcon("Search", P_SEARCH) }
    val Tune: ImageVector by lazy { materialIcon("Tune", P_TUNE) }
    val Edit: ImageVector by lazy { materialIcon("Edit", P_EDIT) }
    val EditNote: ImageVector by lazy { materialIcon("EditNote", P_EDIT_NOTE) }
    val Delete: ImageVector by lazy { materialIcon("Delete", P_DELETE) }
    val MoreHoriz: ImageVector by lazy { materialIcon("MoreHoriz", P_MORE_HORIZ) }
    val Share: ImageVector by lazy { materialIcon("Share", P_SHARE) }
    val Refresh: ImageVector by lazy { materialIcon("Refresh", P_REFRESH) }
    val WaterDrop: ImageVector by lazy { materialIcon("WaterDrop", P_WATER_DROP) }
    val WaterDropFilled: ImageVector by lazy { materialIcon("WaterDropFilled", P_WATER_DROP_FILLED) }
    val QrCodeScanner: ImageVector by lazy { materialIcon("QrCodeScanner", P_QR_CODE_SCANNER) }
    val Palette: ImageVector by lazy { materialIcon("Palette", P_PALETTE) }
    val Animation: ImageVector by lazy { materialIcon("Animation", P_ANIMATION) }
    val DarkMode: ImageVector by lazy { materialIcon("DarkMode", P_DARK_MODE) }
    val LightMode: ImageVector by lazy { materialIcon("LightMode", P_LIGHT_MODE) }
    val Notifications: ImageVector by lazy { materialIcon("Notifications", P_NOTIFICATIONS) }
    val Lock: ImageVector by lazy { materialIcon("Lock", P_LOCK) }
    val Info: ImageVector by lazy { materialIcon("Info", P_INFO) }
    val AutoAwesome: ImageVector by lazy { materialIcon("AutoAwesome", P_AUTO_AWESOME) }
    val AutoAwesomeFilled: ImageVector by lazy { materialIcon("AutoAwesomeFilled", P_AUTO_AWESOME_FILLED) }
    val Favorite: ImageVector by lazy { materialIcon("Favorite", P_FAVORITE) }
    val FavoriteFilled: ImageVector by lazy { materialIcon("FavoriteFilled", P_FAVORITE_FILLED) }
    val CalendarMonth: ImageVector by lazy { materialIcon("CalendarMonth", P_CALENDAR_MONTH) }
    val CalendarMonthFilled: ImageVector by lazy { materialIcon("CalendarMonthFilled", P_CALENDAR_MONTH_FILLED) }
    val Fire: ImageVector by lazy { materialIcon("Fire", P_FIRE) }
    val FireFilled: ImageVector by lazy { materialIcon("FireFilled", P_FIRE_FILLED) }
    val StepsRun: ImageVector by lazy { materialIcon("StepsRun", P_STEPS_RUN) }
    val Sleep: ImageVector by lazy { materialIcon("Sleep", P_SLEEP) }
    val SleepFilled: ImageVector by lazy { materialIcon("SleepFilled", P_SLEEP_FILLED) }
    val LocalDrink: ImageVector by lazy { materialIcon("LocalDrink", P_LOCAL_DRINK) }
    val Bolt: ImageVector by lazy { materialIcon("Bolt", P_BOLT) }
    val Timer: ImageVector by lazy { materialIcon("Timer", P_TIMER) }
    val Flag: ImageVector by lazy { materialIcon("Flag", P_FLAG) }
    val CloudOff: ImageVector by lazy { materialIcon("CloudOff", P_CLOUD_OFF) }
    val CloudDone: ImageVector by lazy { materialIcon("CloudDone", P_CLOUD_DONE) }
    val Error: ImageVector by lazy { materialIcon("Error", P_ERROR) }
    val Warning: ImageVector by lazy { materialIcon("Warning", P_WARNING) }
    val Schedule: ImageVector by lazy { materialIcon("Schedule", P_SCHEDULE) }
    val EditCalendar: ImageVector by lazy { materialIcon("EditCalendar", P_EDIT_CALENDAR) }
    val History: ImageVector by lazy { materialIcon("History", P_HISTORY) }
    val Star: ImageVector by lazy { materialIcon("Star", P_STAR) }
    val Visibility: ImageVector by lazy { materialIcon("Visibility", P_VISIBILITY) }
    val VisibilityOff: ImageVector by lazy { materialIcon("VisibilityOff", P_VISIBILITY_OFF) }
    val Remove: ImageVector by lazy { materialIcon("Remove", P_REMOVE) }
    val AddCircle: ImageVector by lazy { materialIcon("AddCircle", P_ADD_CIRCLE) }
}
