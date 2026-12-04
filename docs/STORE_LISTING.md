# Play Store listing

The Korean listing, written to Play's limits. The app was 고양이 지켜줘 until 2026-12-03; by the owner's
decision it goes out as an update of the same app (same package) under a new name.

## 앱 이름 (30자)

`너 푸시업 잘해?: 개수로 겨루는 랭킹` (21자)

The owner asked for "너 푸시업 잘해?: 갯수로 경쟁하는" or the like; 개수 is the standard spelling. The
launcher label under the icon is `너 푸시업 잘해?` (`app_name`) — a subtitle is cut off on a home screen.

## 간단한 설명 (80자)

`폰을 세워 두면 카메라가 푸시업 개수를 세요. 한 번에, 10세트, 누적으로 랭킹 1등에 도전!`

## 자세한 설명 (4000자)

```
너 푸시업 잘해? 그럼 증명해 봐요.

폰을 바닥에 세워 두고 푸시업 하면 카메라가 한 개씩 세요. 세다 말고 손으로 적을 필요 없어요.
끝나면 바로 전체 몇 위인지 나와요.

■ 랭킹 세 가지
· 한 번에: 쉬지 않고 한 번에 몇 개
· 10세트 합계: 10세트 동안 모두 몇 개
· 누적: 지금까지 한 푸시업 전부

■ 하는 동안
· 1개마다 숫자가 튀고, 10개·20개·30개마다 화면이 터져요
· 랭킹에서 바로 위 사람까지 몇 개 남았는지 보여주고, 넘으면 "OO님 제쳤다!"
· 마지막 1개 후 10초가 지나면 세트가 저절로 끝나요. 폰까지 걸어갈 필요 없어요
· 10세트는 사이에 1분 쉬어요. 바로 시작할 수도 있어요

■ 트로피
랭킹에서 이름을 누르면 그 사람의 기록과 빙글빙글 도는 트로피가 나와요.
1등은 금빛 광선과 보석까지 달린 가장 화려한 트로피예요.

■ 개인정보
· 카메라 영상은 저장되지도, 어디로도 보내지지도 않아요. 동작 인식은 전부 폰 안에서 해요
· 회원가입 없어요. 랭킹에는 닉네임과 개수만 올라가요
· 광고 없어요

■ 이렇게 두면 잘 세요
· 폰을 머리 앞이나 옆으로 1m쯤 떨어뜨려 바닥에 세워 두세요
· 몸 전체가 화면에 들어오게, 밝은 곳에서
· 폰을 옆으로 눕혀서 찍어도 돼요
```

## Pictures

`docs/store-assets/icon-512.png` is written by `tools/pixel_icon.py` with the launcher icon. The
feature graphic and the six phone screenshots are drawn by `tools/store/render.sh` from
`tools/store/index.html`: each screen is copied from the app's composables in dp, with its colours,
strings and fonts. The first three screenshots and the feature graphic are built on a real photo,
"Girl doing push-ups from the side" by PTPioneer (Wikimedia Commons, CC BY 2.0,
https://creativecommons.org/licenses/by/2.0/), with the run screen composited over it; the credit is
printed on each of those pictures and must stay. The skeleton on it is what the app's own pose model
finds on that photo (`tools/store/side-pose.js`). Change a screen there when the app's screen changes.
`.github/workflows/listing.yml` uploads whatever is there when it changes on the install branch.
