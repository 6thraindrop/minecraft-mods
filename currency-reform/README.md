# Currency Reform

한국어 | [English](README.en.md)

에메랄드 대신 동전으로 거래하고, 한 번에 여러 번 거래하기

**마인크래프트:** 26.4~26.4.1 (Fabric)<br>
**환경:** 유니버설 (서버와 클라이언트 모두 필요)<br>
**내려받기:** [currency-reform-0.2.2.jar](fabric/26.4/currency-reform-0.2.2.jar)

주민이 에메랄드 대신 동전을 주고받습니다. 다른 모드가 더한 주민 거래도 동전으로 바뀝니다.

**넣기 전에 월드를 백업하세요.** 이미 있는 주민의 거래도 바뀌고, 모드를 빼면 동전과 지갑이 사라집니다.

## 동전

| 동전 | 값 |
|---|---|
| 동화 | 1 |
| 은화 | 동화 10개. 바닐라 거래 가격의 에메랄드 1개 |
| 금화 | 은화 10개 |

- 물건을 팔거나 에메랄드를 환전해서 얻습니다. 에메랄드 1개는 살 때와 팔 때 모두 동화 30개입니다.
- 구리 주괴 2개로 동화 1개, 금 블록 3개로 금화 1개를 만듭니다. 구조물 상자에서도 가끔 나옵니다.
- **지갑**은 가죽 4개와 실 1개로 만듭니다. 동전을 한 칸에 모으고, 거래할 때 저절로 씁니다.

## 대량 거래

| 조작 | 하는 일 |
|---|---|
| 거래 목록 Ctrl+클릭 | 한 번 거래 |
| 거래 목록 Shift+클릭 | 재료, 재고, 빈칸 중 하나가 떨어질 때까지 거래 |
| 거래 화면에서 Space | 고른 거래를 Shift+클릭한 것과 같음 |

## 게임 규칙

| 규칙 | 기본 | 하는 일 |
|---|---|---|
| `currency_reform:balanced_trades` | 켜짐 | 새로 맞춘 거래 값. 끄면 바닐라 값 |
| `currency_reform:restocks_per_day` | 2 | 하루 재입고 횟수. 20까지 |
| `currency_reform:demand_pricing` | 켜짐 | 많이 사면 값이 오름 |

## 다른 모드나 데이터팩에서 값 정하기

`data/<이름공간>/currency_reform/item_values/<이름>.json`에 적습니다. 값은 동화 기준입니다.

```json
{
	"values": {
		"mymod:tomato": {"sell": {"count": 12, "price": 5}, "buy": {"count": 6, "price": 10}}
	}
}
```

## 함께 쓰면 좋은 모드

- **[Grindset Villager](../grindset-villager/README.md):** 등록소와 자동 거래기가 동전을 씁니다. 옛 이름(Coin & Village Trade)의 1.0.0과는 함께 켜지지 않습니다.

## 설치

필요한 것:

- Minecraft Java Edition 26.4~26.4.1
- Fabric Loader 0.20.1 이상
- [Fabric API](https://modrinth.com/mod/fabric-api): 쓰는 마인크래프트 버전에 맞는 것

내려받은 파일을 `mods` 폴더에 넣습니다. 모드를 처음 깐다면 [설치하는 법](../README.md#설치하는-법)을 따라 하세요.

서버에서 쓰려면 서버와 접속하는 사람 모두 깔아야 합니다.

## 라이선스

이 저장소에는 오픈 소스 라이선스를 붙이지 않았습니다. 코드와 직접 만든 그림의 권리는 만든 사람에게 있습니다(All Rights Reserved).
