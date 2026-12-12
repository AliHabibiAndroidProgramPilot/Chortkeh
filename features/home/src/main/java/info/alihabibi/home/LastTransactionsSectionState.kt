package info.alihabibi.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

@Stable
class LastTransactionsSectionState {

    var isDetailsSheetVisible by mutableStateOf(false)
        private set

    var selectedIndex by mutableIntStateOf(-1)
        private set

    fun openDialog(index: Int) {
        selectedIndex = index
        isDetailsSheetVisible = true
    }

    fun dismiss() {
        selectedIndex = -1
        isDetailsSheetVisible = false
    }

}