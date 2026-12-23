# KEY2 런처 · KEY2 툴킷

BlackBerry KEY2(LineageOS 22 / Android 15)의 **물리 키보드**와 **키보드 터치패드**를 제대로 쓰기 위한 앱 두 개입니다. 폰 언어가 한국어면 한국어로, 아니면 영어로 나옵니다. ([English](README.en.md))

- **KEY2 런처**: 키보드로 다루는 홈 화면입니다. 실사 날씨가 홈 화면 뒤에서 움직입니다.
- **KEY2 툴킷**: 한/영 전환과 표시, Speed 키 단축키, 명령창, 앱별 키와 PC 키 레이어, 텍스트 확장, 터치패드 마우스, 프라이버시 셰이드를 제공합니다.

> 개인 프로젝트이며 BlackBerry Limited, TCL과는 관계가 없습니다. 'BlackBerry'와 'KEY2'는 각 소유자의 상표입니다.
> 아직 개발 중이라 기능과 화면이 자주 바뀝니다.

실제 KEY2 화면입니다.

**KEY2 런처**

<p>
<img src="docs/images/home.png" width="180" alt="홈 화면">
<img src="docs/images/shortcuts.png" width="180" alt="앱 바로가기">
<img src="docs/images/edit-mode.png" width="180" alt="홈 편집 모드">
<img src="docs/images/productivity.png" width="180" alt="생산성 탭의 월 달력">
</p>

**실사 날씨** ('날씨 보기' 화면)

<p>
<img src="docs/images/weather-viewer.png" width="180" alt="지금 날씨: 구름 조금">
<img src="docs/images/weather-wiper.png" width="180" alt="비 올 때 와이퍼">
<img src="docs/images/weather-rain.png" width="180" alt="유리창의 빗방울">
<img src="docs/images/weather-snow.png" width="180" alt="눈">
<img src="docs/images/weather-night.png" width="180" alt="맑은 밤">
</p>

**설정과 KEY2 툴킷**

<p>
<img src="docs/images/settings.png" width="180" alt="런처 설정과 미리보기">
<img src="docs/images/toolkit.png" width="180" alt="툴킷 첫 화면">
<img src="docs/images/toolkit-tutorial.png" width="180" alt="툴킷 튜토리얼: 터치패드">
<img src="docs/images/touchpad.png" width="180" alt="터치패드 설정과 사용법 그림">
<img src="docs/images/lang-key.png" width="180" alt="한/영 전환 키">
</p>

## KEY2 런처

**키보드로 쓰는 홈 화면**
- 홈 화면에서 글자를 치면 바로 앱을 찾습니다. 초성 검색이 되고(`ㅋㅋㅇ` → 카카오톡), Enter를 누르면 첫 결과가 열립니다.
- 글자 단축키: 글자 키를 짧게 또는 길게 눌러 지정한 앱을 엽니다(26글자 × 2 = 52개). 자주 쓰는 앱으로 추천도 해 줍니다.
- 앱 서랍: 가나다순 정렬, 자주 쓰는 앱, 오른쪽 ㄱ~ㅎ · A~Z 색인이 있습니다. 검색창에서는 계산, 설정 화면, 웹 검색과 연락처(켰을 때만)도 찾습니다.
- 방향키(툴킷 PC 키 레이어의 Sym + W A S D)로 홈 아이콘 사이를 옮겨 다니고 Enter로 엽니다.

**홈 화면**
- 여러 페이지, 위젯(크기 조절, 위젯 스택), 폴더, 독, 아이콘 팩, 아이콘 모양을 지원합니다.
- 앱 아이콘을 길게 누르면 앱 바로가기가 뜹니다. 다른 앱의 '홈 화면에 추가' 요청도 받습니다.
- 빈 곳을 길게 누르면 편집 모드가 됩니다(페이지 추가·삭제, 기본 페이지, 배경화면, 테마, 위젯).
- 앱을 끌어다 '편집'에 놓으면 이름과 아이콘을 바꿀 수 있습니다.
- 제스처: 두 번 누르기, 위로 쓸기, 아래로 쓸기에 화면 끄기, 알림창, 최근 앱, 스크린샷 등을 지정합니다.
- 첫 페이지에서 오른쪽으로 쓸면 Google 피드(Discover)가 손가락을 따라 나옵니다. Google 앱이 피드를 붙여 주지 않으면 Google 앱을 엽니다.
- 키보드 터치패드로 홈 화면 다루기(툴킷 터치패드 '기본' 모드): 위로 쓸면 앱 서랍, 아래로 쓸면 알림창, 좌우로 쓸면 페이지와 Google 피드가 손가락을 따라 움직입니다.
- 시계 블록: 다음 알람과 다음 일정, 곧 비 소식(1~2시간 안에 비 올 확률이 높을 때), 새 버전이 나왔을 때 알림을 보여 줍니다. 누르면 시간별 · 일주일 예보가 나옵니다.
- 생산성 탭(오른쪽 가장자리): 알림(키보드 허브), 월 달력과 일정, 할 일, 즐겨찾는 연락처가 있습니다.
- 키보드 허브(생산성 탭 → 알림): 툴킷에서 '키보드 허브'를 켜면 알림을 한 목록으로 봅니다. J/K(↓/↑)로 고르고 Enter(O)로 열고, R로 그 자리에서 답장하고, D(Del)로 지웁니다. 길게 누르면 답장·지우기 메뉴가 뜹니다.
- 홈 위젯: KEY2 날씨(지금과 다음 몇 시간), KEY2 할 일(눌러서 완료), KEY2 허브(툴킷, 최근 알림). 다른 홈 앱에서도 쓸 수 있습니다.
- 충전 시계: 충전하는 동안 어두운 화면에 큰 시계와 배터리 상태를 보여 줍니다(Android 화면 보호기에서 고르기).
- 백업과 복원(위젯은 자리와 크기만), 숨긴 앱·보호 앱, Material 3 테마를 지원합니다.

**실사 날씨**
- AGSL 셰이더 하나로 하늘과 날씨를 그립니다.
  - 구름 · 해 · 달 · 별, 노을과 해 진 뒤의 푸른 하늘
  - 비와 유리창의 빗방울(비 올 때 와이퍼), 눈(유리에 입김을 불고 ^_^ 같은 그림을 그렸다가 사라짐), 안개, 번개
  - 미세먼지·황사가 심하면 뿌옇게 보입니다.
  - 비가 갠 뒤 해가 나면 무지개, 벚꽃 철(3월 말~4월 중순)에는 꽃잎이 날립니다.
- 표시 방식: 홈에 올 때 잠깐 보여 주기, 배경화면 위에 효과만, 하늘 전체 중에서 고르고 함께 켤 수도 있습니다.
- 라이브 배경화면으로 설정하면 잠금 화면에서도 날씨가 움직입니다.
- '날씨 보기'로 전체 화면에서 따로 볼 수 있습니다.
- KEY2의 GPU(Adreno 512)에 맞춰, 천천히 변하는 하늘은 가끔만 다시 그리고 빗줄기·물방울·와이퍼만 매 장면 그립니다.
- 날씨 데이터는 [Open-Meteo](https://open-meteo.com/)(CC BY 4.0)에서 받습니다. API 키는 필요 없습니다.

## KEY2 툴킷

처음 열면 기능마다 움직이는 그림과 켜는 방법을 보여 줍니다. 각 기능 화면도 맨 위에 그 기능의 움직이는 그림이 있고, 아직 꺼져 있으면 설정 → 접근성에서 켜는 길을 그림으로 따라가게 해 줍니다. 기능마다 접근성 서비스를 따로 켜므로, 쓰고 싶은 것만 켜면 됩니다.

| 기능 | 내용 |
|---|---|
| 한/영 표시 | 키보드가 떠 있을 때 상단바에 KR · EN을 표시합니다 |
| 한/영 전환 키 | Shift + Space 또는 고른 키로 키보드 언어를 바꿉니다. 진동(세기·방식)과 소리를 고를 수 있습니다 |
| Speed 키 단축키 | Speed 키를 누른 채 글자를 누르면 그 글자의 앱이 어디서든 열립니다. 글자는 런처와 함께 씁니다 |
| 명령창 | Speed + Space로 열어 앱 · 연락처 · 설정 · 계산 · 웹 검색을 칩니다 |
| 텍스트 확장 | `:웃음`처럼 정해 둔 말을 치고 띄어쓰면 지정한 글로 바뀝니다. `{날짜}` `{시간}` `{클립보드}` `{커서}`도 넣을 수 있습니다 |
| 터치패드 | Speed 키를 두 번 누르면 키보드가 마우스가 됩니다(아래 설명) |
| 런처 알림 점 | KEY2 런처 아이콘에 알림 점과 개수를 표시합니다. 알림 내용은 '키보드 허브'를 켰을 때만 읽습니다 |
| 키보드 허브 | 켜면(기본은 꺼짐) 알림 제목과 내용을 읽어 런처 생산성 탭의 '알림'에 보여 줍니다. 폰 메모리에만 두고 저장하거나 보내지 않습니다 |
| 앱별 키 | 입력 중이 아닐 때 Space 한 화면 아래, Shift+Space 위, T 맨 위, B 맨 아래. 앱마다 켜고 끄거나 키를 바꿉니다 |
| PC 키 레이어 | Sym을 누른 채 Q Esc, E Tab, W A S D 방향키, R/F Page Up/Down, T/G Home/End, X Delete, V 클립보드 기록. 앱별 설정, Shizuku 필요 |
| 키 매크로 | 글 넣기, 앱 열기, PC 키, Ctrl + 글자, 뒤로·홈, 기다리기를 순서대로 묶어 키 하나로 실행합니다. 아무 키나 누르면 멈춥니다 |
| 클립보드 기록 | 켜면(기본은 꺼짐) 최근에 복사한 글 30개를 Sym + V로 골라 붙여넣습니다. 폰 메모리에만 두고, 앱이 민감하다고 표시한 글은 뺍니다. Shizuku 필요 |
| 알림 잠깐 보기 | 켜면(기본은 꺼짐) 화면이 꺼져 있을 때 알림이 오면 시계와 앱 아이콘을 몇 초만 어둡게 보여 줍니다. 알림 내용은 보여 주지 않습니다 |
| 키 편의 기능 | Shift·Alt를 한 번 톡 누르면 다음 글자에 적용(두 번이면 고정), 잘 안 쓰는 키 바꾸기(Shizuku 필요) |
| Peek | 입력 중이 아닐 때 Speed 키만 누르고 있으면 최근 알림이 잠깐 뜹니다. 잠금화면에서는 앱 이름과 개수만 보입니다 |
| 프라이버시 셰이드 | 화면을 어둡게 가리고 띠 하나만 보이게 합니다. Speed + Sym(바꿀 수 있음) · 빠른 설정 타일 · 툴킷 아이콘 길게 누르기. 켜 두면 터치패드 한 손가락으로 띠를 옮기고 두 손가락으로 스크롤. 고른 앱에서 저절로 켜지게 할 수도 있습니다 |

**터치패드**
- 기본 모드: 키보드를 쓸면 폰이 원래 하던 대로 스크롤합니다.
- 커서 모드:
  - 한 손가락으로 쓸면 포인터가 움직이고, 톡 치면 누르기, 손가락을 대고 있다가 떼면 길게 누르기입니다.
  - 두 손가락으로 쓸면 스크롤합니다.
- 글자 입력 중: Speed 키를 누른 채 쓸면 글자 커서가 움직이고, Shift를 누른 채 쓸면 글자가 선택됩니다. 키보드 앱의 쓸기 동작은 그대로입니다.
- [Shizuku](https://shizuku.rikka.app/)가 켜져 있으면 가상 USB 마우스(uhid)를 만듭니다. 폰의 마우스 포인터와 바로 눌리는 클릭을 쓰고, 두 손가락 스크롤은 손가락을 따라 부드럽게 움직입니다.
- Shizuku가 없으면 화면 위 화살표 포인터로 동작하고, 두 손가락 스크롤은 되지 않습니다.

## 설치

1. [릴리스](https://github.com/Moooooomin/key2-toolkit/releases/latest)에서 두 APK(`KEY2-Launcher-…apk`, `KEY2-Toolkit-…apk`)를 받아 설치합니다. 둘 다 같은 키로 서명되어 서로 정보를 나눕니다.
2. **Play 프로텍트**는 스토어 밖에서 받은 앱 중 접근성·알림 접근을 쓰는 앱(툴킷)의 설치를 막을 수 있습니다. 그럴 때는 PC에서 설치하세요.
   ```
   adb install KEY2-Toolkit.apk
   ```
3. Android 13 이상에서는 스토어 밖에서 받은 앱의 접근성이 '제한된 설정'으로 막혀 있습니다. **앱 정보 → 오른쪽 위 ⋮ → 제한된 설정 허용** 후 접근성에서 켜세요(툴킷 튜토리얼이 안내합니다).
4. 런처를 기본 홈 앱으로 지정합니다. 앱 바로가기는 기본 홈 앱일 때만 보입니다.

**Shizuku (선택)**
- 툴킷의 가상 마우스, PC 키, 매크로의 키 입력, 클립보드 기록과 '한/영 전환 키' 권한 받기에 씁니다.
- Shizuku 앱에서 무선 디버깅이나 PC의 adb로 시작한 뒤, 툴킷이 요청하는 권한을 허용하세요.
- 재부팅하면 다시 시작해야 합니다.
- Shizuku 없이 '한/영 전환 키'를 쓰려면 PC에서 한 번 실행합니다.
  ```
  adb shell pm grant io.github.moooooomin.key2toolkit android.permission.WRITE_SECURE_SETTINGS
  ```

## 권한과 쓰는 이유

| 앱 | 권한 | 이유 |
|---|---|---|
| 런처 | 인터넷 | Open-Meteo에서 날씨·대기질 받기(위치는 약 1km 단위로 반올림). 하루 한 번 GitHub의 공개 릴리스 목록 확인(업데이트 알림) |
| 런처 | 대략적 위치 | '현재 위치 사용'을 켤 때만 |
| 런처 | 캘린더 · 연락처 읽기 | 생산성 탭과 시계의 다음 일정, 서랍의 연락처 검색(켰을 때만). 처음 볼 때 묻고, 화면에만 표시 |
| 런처 | 상태 표시줄 펼치기 | 아래로 쓸어 알림창 · 빠른 설정 열기 |
| 런처 | 생체 인증 | 보호한 앱을 열 때 |
| 툴킷 | 접근성 서비스(기능별) | 키 입력(단축키·한/영 키·앱별 키·PC 키), 키보드 창이 떠 있는지, 그 키를 누를 때 앞에 있는 앱과 스크롤할 곳, 텍스트 확장과 매크로의 글 넣기, 셰이드를 저절로 켤 앱을 골랐을 때 앞에 나온 앱, 터치패드 입력과 화면 누르기, 셰이드·Peek 표시 |
| 툴킷 | 알림 · 알림 접근 | 상단바 KR/EN 표시, 런처 알림 점(앱별 개수만), 키보드 허브(켰을 때만 알림 제목·내용, 메모리에만) |
| 툴킷 | 화면 켜짐 유지(wake lock) | 알림 잠깐 보기(켰을 때만): 화면을 켜기 전에 근접 센서를 잠깐 확인 |
| 툴킷 | 연락처 읽기 | 명령창에서 연락처 찾기(고를 때만) |
| 툴킷 | 보안 설정 쓰기 | 한/영 전환 키(키보드 언어 바꾸기). 설치 시 받지 않고 직접 허용할 때만 |
| 툴킷 | 진동 | 한/영 전환 알림(선택) |

툴킷에는 인터넷 권한이 없습니다. 두 앱 모두 분석·광고 코드가 없고, 입력한 글이나 화면 내용을 저장하거나 보내지 않습니다. 키보드 허브의 알림 내용도 폰 메모리에만 머뭅니다. 오류 기록은 각 앱 안에만 저장되고, '문제 기록 복사'를 눌러 직접 복사할 때만 밖으로 나갑니다.

## 빌드

- JDK 17과 Android SDK(compileSdk 35)가 필요합니다.
- 디버그 APK:
  ```
  ./gradlew assembleDebug
  ```
- 단위 테스트(Robolectric 화면 렌더는 `*/build/shots`에 PNG로 저장됩니다):
  ```
  ./gradlew testDebugUnitTest
  ```
- 릴리스 서명은 환경 변수 `KEY2_RELEASE_KEYSTORE`, `KEY2_RELEASE_STORE_PASSWORD`, `KEY2_RELEASE_KEY_ALIAS`, `KEY2_RELEASE_KEY_PASSWORD`로 받습니다(`signing.gradle`). 키 파일은 저장소에 넣지 않습니다. Windows에서는 `tools/build-release.ps1`이 비밀번호를 묻고 두 앱을 빌드한 뒤, 서명이 기존 릴리스와 같은지 확인합니다.

| 모듈 | 내용 |
|---|---|
| `common` | 두 앱이 함께 쓰는 코드: 초성 검색, 글자 단축키, 계산기, Material 3 설정 화면, 번역(`Tr`, `assets/i18n/en.tsv`) |
| `launcher` | KEY2 런처. 홈 화면이 멈추지 않도록 툴킷과 별도 앱 |
| `toolkit` | KEY2 툴킷(접근성 기능, Shizuku 쪽 가상 마우스 서비스) |

## 라이선스

[GPL-3.0](LICENSE)

사용한 라이브러리와 데이터는 다음과 같습니다.
- AndroidX · Material Components (Apache-2.0)
- Shizuku API (Apache-2.0)
- Open-Meteo 날씨 데이터 (CC BY 4.0)

## English

Two apps for the BlackBerry KEY2 on LineageOS (Android 15): a keyboard-first home screen with a
realistic animated weather backdrop (**KEY2 Launcher**), and keyboard tools (**KEY2 Toolkit**):
Korean/English switching and indicator, Speed key shortcuts, a command palette, text expansion,
and the keyboard touch pad as a mouse (a virtual USB mouse through Shizuku for a real pointer and
smooth two-finger scrolling). Personal project, not affiliated with BlackBerry Limited or TCL.
GPL-3.0.
