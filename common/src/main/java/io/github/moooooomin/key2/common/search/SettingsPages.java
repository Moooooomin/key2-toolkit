package io.github.moooooomin.key2.common.search;

import android.content.Intent;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2.common.Tr;

/** Android's settings pages by name, for the command window and the app drawer's search. */
public final class SettingsPages {

    public static final class Page {
        public final String name, action;
        /** Other words people type for it. */
        private final String[] also;

        Page(String name, String action, String... also) {
            this.name = name;
            this.action = action;
            this.also = also;
        }

        boolean matches(String query) {
            if (HangulSearch.matches(name, query)) return true;
            for (String word : also) if (HangulSearch.matches(word, query)) return true;
            return false;
        }
    }

    private static final Page[] ALL = {
        new Page("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, "wifi", "와이파이", "무선"), new Page(Tr.t("블루투스"), Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth"),
        new Page(Tr.t("모바일 데이터 · 인터넷"), Settings.Panel.ACTION_INTERNET_CONNECTIVITY), new Page(Tr.t("디스플레이 · 밝기"), Settings.ACTION_DISPLAY_SETTINGS, "화면", "display"),
        new Page(Tr.t("소리 · 진동"), Settings.ACTION_SOUND_SETTINGS, "볼륨", "벨소리", "sound", "volume"), new Page(Tr.t("배터리"), Intent.ACTION_POWER_USAGE_SUMMARY, "battery"),
        new Page(Tr.t("앱"), Settings.ACTION_APPLICATION_SETTINGS), new Page(Tr.t("알림"), Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS),
        new Page(Tr.t("접근성"), Settings.ACTION_ACCESSIBILITY_SETTINGS), new Page(Tr.t("위치"), Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps"),
        new Page(Tr.t("저장공간"), Settings.ACTION_INTERNAL_STORAGE_SETTINGS), new Page(Tr.t("날짜 · 시간"), Settings.ACTION_DATE_SETTINGS),
        new Page(Tr.t("언어 · 키보드"), Settings.ACTION_INPUT_METHOD_SETTINGS), new Page(Tr.t("보안 · 화면 잠금"), Settings.ACTION_SECURITY_SETTINGS),
        new Page(Tr.t("개발자 옵션"), Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), new Page(Tr.t("휴대전화 정보"), Settings.ACTION_DEVICE_INFO_SETTINGS),
        new Page(Tr.t("설정"), Settings.ACTION_SETTINGS),
    };

    private SettingsPages() {
    }

    /** The first {@code max} pages whose name matches (initials work too: "ㅂㄹㅌㅅ"). */
    public static List<Page> find(String query, int max) {
        List<Page> out = new ArrayList<>();
        for (Page p : ALL) if (out.size() < max && p.matches(query)) out.add(p);
        return out;
    }
}
