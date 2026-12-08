package me.magnum.melonds.ui.inputsetup.ui

import android.view.KeyEvent
import android.view.MotionEvent

/** Display names only: persisted Android key and axis identifiers are unchanged. */
internal object KoreanControllerLabels {
    fun key(code: Int): String {
        val name = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
        return when (name) {
            "BUTTON_START" -> "START"
            "BUTTON_SELECT" -> "SELECT"
            "BUTTON_MODE" -> "모드 버튼"
            "BUTTON_THUMBL" -> "왼쪽 스틱 누르기"
            "BUTTON_THUMBR" -> "오른쪽 스틱 누르기"
            "DPAD_UP" -> "방향 패드 위"
            "DPAD_DOWN" -> "방향 패드 아래"
            "DPAD_LEFT" -> "방향 패드 왼쪽"
            "DPAD_RIGHT" -> "방향 패드 오른쪽"
            "DPAD_CENTER" -> "방향 패드 가운데"
            "BACK" -> "뒤로"
            "MENU" -> "메뉴"
            "HOME" -> "홈"
            "ENTER" -> "입력 키"
            "SPACE" -> "스페이스 키"
            "ESCAPE" -> "취소 키"
            "DEL" -> "지우기 키"
            "VOLUME_UP" -> "음량 높이기"
            "VOLUME_DOWN" -> "음량 낮추기"
            "VOLUME_MUTE" -> "음소거"
            else -> if (name.startsWith("BUTTON_")) "버튼 ${name.removePrefix("BUTTON_")}" else name.replace('_', ' ')
        }
    }

    fun axis(code: Int): String {
        val name = MotionEvent.axisToString(code).removePrefix("AXIS_")
        return when (name) {
            "X", "Y", "Z" -> "${name}축"
            "RX", "RY", "RZ" -> "회전 ${name.last()}축"
            "HAT_X" -> "방향 패드 가로축"
            "HAT_Y" -> "방향 패드 세로축"
            "LTRIGGER" -> "왼쪽 트리거"
            "RTRIGGER" -> "오른쪽 트리거"
            "BRAKE" -> "브레이크 페달"
            "GAS" -> "가속 페달"
            "RUDDER" -> "방향타"
            "WHEEL" -> "휠"
            "THROTTLE" -> "가속 조절"
            else -> if (name.startsWith("GENERIC_")) "일반 축 ${name.removePrefix("GENERIC_")}" else name.replace('_', ' ')
        }
    }
}
