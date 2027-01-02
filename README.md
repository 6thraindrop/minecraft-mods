# 마인크래프트 모드 설명서

한국어 | [English](README.en.md)

직접 만든 마인크래프트 모드 19개의 설명서와 내려받기입니다. 모두 Minecraft Java Edition의 Fabric용입니다. 마음에 드는 것 하나만 깔아도 되고, 함께 깔면 기능이 이어집니다.

**차례**

1. [모드 고르기](#모드-고르기)
2. [설치하는 법](#설치하는-법)
3. [함께 깔면 이어지는 것](#함께-깔면-이어지는-것)
4. [문제가 생겼을 때](#문제가-생겼을-때)
5. [옛 파일에서 올릴 때](UPDATING.md)
6. [작물 기르는 법](shared/GROWING.md)
7. [소스 코드와 빌드](#소스-코드와-빌드)

## 모드 고르기

모드 이름을 누르면 그 모드의 설명서가, 번호를 누르면 내려받는 곳이 나옵니다.

환경은 멀티플레이에서 모드를 까는 곳입니다. 혼자 할 때는 모두 내 컴퓨터에만 깔면 됩니다.

- **유니버설:** 서버와 접속하는 사람 모두 깔아야 합니다.
- **클라이언트:** 쓰고 싶은 사람만 깔면 됩니다. 서버에는 없어도 됩니다.

### 농사와 요리

| 모드 | 하는 일 | 마인크래프트 | 환경 | 내려받기 |
|---|---|---|---|---|
| [Picky Climate](picky-climate/README.md) | 기후가 맞는 바이옴에서만 작물이 자라게 하기 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](picky-climate/fabric/26.3-26.4/picky-climate-0.1.8.jar)<br>[26.1~26.2용](picky-climate/fabric/26.1-26.2/picky-climate-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](picky-climate/fabric/1.21.5-1.21.11/picky-climate-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](picky-climate/fabric/1.21.2-1.21.4/picky-climate-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](picky-climate/fabric/1.20.5-1.21.1/picky-climate-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](picky-climate/fabric/1.20-1.20.4/picky-climate-0.1.8+1.20-1.20.4.jar) |
| [Orchardist](orchardist/README.md) | 베리, 과일나무, 견과나무 55종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](orchardist/fabric/26.3-26.4/orchardist-0.1.8.jar)<br>[26.1~26.2용](orchardist/fabric/26.1-26.2/orchardist-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](orchardist/fabric/1.21.5-1.21.11/orchardist-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](orchardist/fabric/1.21.2-1.21.4/orchardist-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](orchardist/fabric/1.20.5-1.21.1/orchardist-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](orchardist/fabric/1.20-1.20.4/orchardist-0.1.8+1.20-1.20.4.jar) |
| [Garden Patch](garden-patch/README.md) | 잎채소, 뿌리채소, 열매채소, 나물 49종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](garden-patch/fabric/26.3-26.4/garden-patch-0.1.8.jar)<br>[26.1~26.2용](garden-patch/fabric/26.1-26.2/garden-patch-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](garden-patch/fabric/1.21.5-1.21.11/garden-patch-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](garden-patch/fabric/1.21.2-1.21.4/garden-patch-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](garden-patch/fabric/1.20.5-1.21.1/garden-patch-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](garden-patch/fabric/1.20-1.20.4/garden-patch-0.1.8+1.20-1.20.4.jar) |
| [Gain Grains](gain-grains/README.md) | 곡물, 콩, 깨 11종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](gain-grains/fabric/26.3-26.4/gain-grains-0.1.8.jar)<br>[26.1~26.2용](gain-grains/fabric/26.1-26.2/gain-grains-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](gain-grains/fabric/1.21.5-1.21.11/gain-grains-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](gain-grains/fabric/1.21.2-1.21.4/gain-grains-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](gain-grains/fabric/1.20.5-1.21.1/gain-grains-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](gain-grains/fabric/1.20-1.20.4/gain-grains-0.1.8+1.20-1.20.4.jar) |
| [Spice Route](spice-route/README.md) | 허브, 향신료, 차와 커피 30종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](spice-route/fabric/26.3-26.4/spice-route-0.1.8.jar)<br>[26.1~26.2용](spice-route/fabric/26.1-26.2/spice-route-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](spice-route/fabric/1.21.5-1.21.11/spice-route-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](spice-route/fabric/1.21.2-1.21.4/spice-route-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](spice-route/fabric/1.20.5-1.21.1/spice-route-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](spice-route/fabric/1.20-1.20.4/spice-route-0.1.8+1.20-1.20.4.jar) |
| [Fungi Folk](fungi-folk/README.md) | 통나무와 배지에서 기르는 버섯 11종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](fungi-folk/fabric/26.3-26.4/fungi-folk-0.1.8.jar)<br>[26.1~26.2용](fungi-folk/fabric/26.1-26.2/fungi-folk-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](fungi-folk/fabric/1.21.5-1.21.11/fungi-folk-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](fungi-folk/fabric/1.21.2-1.21.4/fungi-folk-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](fungi-folk/fabric/1.20.5-1.21.1/fungi-folk-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](fungi-folk/fabric/1.20-1.20.4/fungi-folk-0.1.8+1.20-1.20.4.jar) |
| [Cash Crops](cash-crops/README.md) | 실, 염료, 설탕, 기름을 얻는 작물 8종 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](cash-crops/fabric/26.3-26.4/cash-crops-0.1.8.jar)<br>[26.1~26.2용](cash-crops/fabric/26.1-26.2/cash-crops-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](cash-crops/fabric/1.21.5-1.21.11/cash-crops-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](cash-crops/fabric/1.21.2-1.21.4/cash-crops-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](cash-crops/fabric/1.20.5-1.21.1/cash-crops-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](cash-crops/fabric/1.20-1.20.4/cash-crops-0.1.8+1.20-1.20.4.jar) |
| [Farming Season](farming-season/README.md) | 사계절과 열대의 우기·건기 | 26.3~26.4.1<br>26.1~26.2<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.8](farming-season/fabric/26.3-26.4/farming-season-0.1.8.jar)<br>[26.1~26.2용](farming-season/fabric/26.1-26.2/farming-season-0.1.8+26.1-26.2.jar)<br>[1.21.5~1.21.11용](farming-season/fabric/1.21.5-1.21.11/farming-season-0.1.8+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](farming-season/fabric/1.21.2-1.21.4/farming-season-0.1.8+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](farming-season/fabric/1.20.5-1.21.1/farming-season-0.1.8+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](farming-season/fabric/1.20-1.20.4/farming-season-0.1.8+1.20-1.20.4.jar) |
| [Aquaworks](aquaworks/README.md) | 펌프, 파이프, 스프링클러로 밭에 물 주기 | 26.1~26.4.1<br>1.21.6~1.21.11<br>1.21.2~1.21.5<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.4](aquaworks/fabric/26.1-26.4/aquaworks-0.1.4.jar)<br>[1.21.6~1.21.11용](aquaworks/fabric/1.21.6-1.21.11/aquaworks-0.1.4+1.21.6-1.21.11.jar)<br>[1.21.2~1.21.5용](aquaworks/fabric/1.21.2-1.21.5/aquaworks-0.1.4+1.21.2-1.21.5.jar)<br>[1.20.5~1.21.1용](aquaworks/fabric/1.20.5-1.21.1/aquaworks-0.1.4+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](aquaworks/fabric/1.20-1.20.4/aquaworks-0.1.4+1.20-1.20.4.jar) |
| [Tread Lightly](tread-lightly/README.md) | 경작지가 밟혀도 망가지지 않게 하기 | 26.1~26.4.1<br>1.21.11<br>1.20~1.21.10 | 유니버설 | [0.1.0](tread-lightly/fabric/26.1-26.4/tread-lightly-0.1.0.jar)<br>[1.21.11용](tread-lightly/fabric/1.21.11/tread-lightly-0.1.0+1.21.11.jar)<br>[1.20~1.21.10용](tread-lightly/fabric/1.20-1.21.10/tread-lightly-0.1.0+1.20-1.21.10.jar) |
| [Thousand Dishes](thousand-dishes/README.md) | 요리 도구 10가지로 만드는 세계 요리 1183가지 | 26.4~26.4.1<br>26.3<br>26.1~26.2<br>1.21.6~1.21.11<br>1.21.2~1.21.5<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.6](thousand-dishes/fabric/26.4/thousand-dishes-0.1.6.jar)<br>[26.3용](thousand-dishes/fabric/26.3/thousand-dishes-0.1.6+26.3.jar)<br>[26.1~26.2용](thousand-dishes/fabric/26.1-26.2/thousand-dishes-0.1.6+26.1-26.2.jar)<br>[1.21.6~1.21.11용](thousand-dishes/fabric/1.21.6-1.21.11/thousand-dishes-0.1.6+1.21.6-1.21.11.jar)<br>[1.21.2~1.21.5용](thousand-dishes/fabric/1.21.2-1.21.5/thousand-dishes-0.1.6+1.21.2-1.21.5.jar)<br>[1.20.5~1.21.1용](thousand-dishes/fabric/1.20.5-1.21.1/thousand-dishes-0.1.6+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](thousand-dishes/fabric/1.20-1.20.4/thousand-dishes-0.1.6+1.20-1.20.4.jar) |
| [Bountiful Seas](bountiful-seas/README.md) | 지형마다 다른 물고기와 해산물 78종, 해초 6종 | 26.4~26.4.1<br>26.3<br>26.1~26.2<br>1.21.6~1.21.11<br>1.21.2~1.21.5<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.4](bountiful-seas/fabric/26.4/bountiful-seas-0.1.4.jar)<br>[26.3용](bountiful-seas/fabric/26.3/bountiful-seas-0.1.4+26.3.jar)<br>[26.1~26.2용](bountiful-seas/fabric/26.1-26.2/bountiful-seas-0.1.4+26.1-26.2.jar)<br>[1.21.6~1.21.11용](bountiful-seas/fabric/1.21.6-1.21.11/bountiful-seas-0.1.4+1.21.6-1.21.11.jar)<br>[1.21.2~1.21.5용](bountiful-seas/fabric/1.21.2-1.21.5/bountiful-seas-0.1.4+1.21.2-1.21.5.jar)<br>[1.20.5~1.21.1용](bountiful-seas/fabric/1.20.5-1.21.1/bountiful-seas-0.1.4+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](bountiful-seas/fabric/1.20-1.20.4/bountiful-seas-0.1.4+1.20-1.20.4.jar) |

### 주민

| 모드 | 하는 일 | 마인크래프트 | 환경 | 내려받기 |
|---|---|---|---|---|
| [Currency Reform](currency-reform/README.md) | 에메랄드 대신 동전으로 거래하고, 한 번에 여러 번 거래하기 | 26.4~26.4.1<br>26.1~26.3<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.2.4](currency-reform/fabric/26.4/currency-reform-0.2.4.jar)<br>[26.1~26.3용](currency-reform/fabric/26.1-26.3/currency-reform-0.2.4+26.1-26.3.jar)<br>[1.21.5~1.21.11용](currency-reform/fabric/1.21.5-1.21.11/currency-reform-0.2.4+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](currency-reform/fabric/1.21.2-1.21.4/currency-reform-0.2.4+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](currency-reform/fabric/1.20.5-1.21.1/currency-reform-0.2.4+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](currency-reform/fabric/1.20-1.20.4/currency-reform-0.2.4+1.20-1.20.4.jar) |
| [Grindset Villager](grindset-villager/README.md) | 주민을 등록해 한곳에서 거래하고, 일을 맡기고, 렉을 줄이기 | 26.4~26.4.1<br>26.1~26.3<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.5](grindset-villager/fabric/26.4/grindset-villager-0.1.5.jar)<br>[26.1~26.3용](grindset-villager/fabric/26.1-26.3/grindset-villager-0.1.5+26.1-26.3.jar)<br>[1.21.5~1.21.11용](grindset-villager/fabric/1.21.5-1.21.11/grindset-villager-0.1.5+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](grindset-villager/fabric/1.21.2-1.21.4/grindset-villager-0.1.5+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](grindset-villager/fabric/1.20.5-1.21.1/grindset-villager-0.1.5+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](grindset-villager/fabric/1.20-1.20.4/grindset-villager-0.1.5+1.20-1.20.4.jar) |

### 건축

| 모드 | 하는 일 | 마인크래프트 | 환경 | 내려받기 |
|---|---|---|---|---|
| [Slabs!](slabs/README.md) | 반 블록을 가운데에도, 세로로도 놓고, 더 작은 미니로 꾸밉니다 | 26.4~26.4.1 | 유니버설 | [0.1.0](slabs/fabric/26.4/slabs-0.1.0.jar) |

### 회로와 편의

| 모드 | 하는 일 | 마인크래프트 | 환경 | 내려받기 |
|---|---|---|---|---|
| [Patina Circuits](patina-circuits/README.md) | 벽과 천장에 붙는 구리 전선과 한 칸짜리 논리 소자 | 26.4~26.4.1 | 유니버설 | [0.1.5](patina-circuits/fabric/26.4/patina-circuits-0.1.5.jar) |
| [Lightpath](lightpath/README.md) | 신호기 화면에서 다른 신호기로 순간이동 | 26.4~26.4.1<br>26.1~26.3<br>1.21.5~1.21.11<br>1.21.2~1.21.4<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.3](lightpath/fabric/26.4/lightpath-0.1.3.jar)<br>[26.1~26.3용](lightpath/fabric/26.1-26.3/lightpath-0.1.3+26.1-26.3.jar)<br>[1.21.5~1.21.11용](lightpath/fabric/1.21.5-1.21.11/lightpath-0.1.3+1.21.5-1.21.11.jar)<br>[1.21.2~1.21.4용](lightpath/fabric/1.21.2-1.21.4/lightpath-0.1.3+1.21.2-1.21.4.jar)<br>[1.20.5~1.21.1용](lightpath/fabric/1.20.5-1.21.1/lightpath-0.1.3+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](lightpath/fabric/1.20-1.20.4/lightpath-0.1.3+1.20-1.20.4.jar) |
| [Metabolism Boost](metabolism-boost/README.md) | 최대 체력이 늘면 배고픔 최대치도 늘리기 | 26.1~26.4.1<br>1.21.2~1.21.11<br>1.20.5~1.21.1<br>1.20~1.20.4 | 유니버설 | [0.1.5](metabolism-boost/fabric/26.1-26.4/metabolism-boost-0.1.5.jar)<br>[1.21.2~1.21.11용](metabolism-boost/fabric/1.21.2-1.21.11/metabolism-boost-0.1.5+1.21.2-1.21.11.jar)<br>[1.20.5~1.21.1용](metabolism-boost/fabric/1.20.5-1.21.1/metabolism-boost-0.1.5+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](metabolism-boost/fabric/1.20-1.20.4/metabolism-boost-0.1.5+1.20-1.20.4.jar) |
| [Too Many Hearts](too-many-hearts/README.md) | 체력과 배고픔을 숫자가 적힌 바로 보기 | 26.1~26.4.1<br>1.21.8~1.21.11<br>1.21.2~1.21.7<br>1.20.5~1.21.1<br>1.20~1.20.4 | 클라이언트 | [0.1.2](too-many-hearts/fabric/26.1-26.4/too-many-hearts-0.1.2.jar)<br>[1.21.8~1.21.11용](too-many-hearts/fabric/1.21.8-1.21.11/too-many-hearts-0.1.2+1.21.8-1.21.11.jar)<br>[1.21.2~1.21.7용](too-many-hearts/fabric/1.21.2-1.21.7/too-many-hearts-0.1.2+1.21.2-1.21.7.jar)<br>[1.20.5~1.21.1용](too-many-hearts/fabric/1.20.5-1.21.1/too-many-hearts-0.1.2+1.20.5-1.21.1.jar)<br>[1.20~1.20.4용](too-many-hearts/fabric/1.20-1.20.4/too-many-hearts-0.1.2+1.20-1.20.4.jar) |

## 설치하는 법

1. 위의 표에서 쓰는 마인크래프트 버전에 맞는 모드를 고릅니다. 19개를 모두 함께 쓰려면 26.4나 26.4.1이어야 합니다. Patina Circuits와 Slabs!를 뺀 17개는 26.1부터 26.4.1까지 어느 버전에서나 함께 쓸 수 있습니다.
2. 그 버전에 [Fabric](https://fabricmc.net/use/installer/)을 설치합니다. Fabric Loader 0.20.1 이상이 필요합니다.
3. `mods` 폴더를 엽니다. 없으면 새로 만듭니다.
   - Windows: `%APPDATA%\.minecraft\mods`
   - macOS: `~/Library/Application Support/minecraft/mods`
   - Linux: `~/.minecraft/mods`
4. 마인크래프트 버전에 맞는 [Fabric API](https://modrinth.com/mod/fabric-api)를 넣습니다. Metabolism Boost만 쓸 때는 없어도 됩니다.
5. 내려받은 모드 파일을 넣습니다. 같은 모드의 옛 파일이 있으면 지웁니다.
6. 런처에서 Fabric 프로필을 골라 게임을 켭니다.

멀티플레이에서는 서버의 `mods` 폴더에도 Fabric API와 유니버설 모드를 똑같이 넣습니다.

> 하던 월드에 넣기 전에는 월드를 백업하세요. 모드를 빼면 그 모드의 블록과 아이템이 사라집니다.

## 함께 깔면 이어지는 것

다른 모드가 꼭 필요한 모드는 없습니다. 아래는 함께 깔았을 때만 저절로 생기는 기능입니다. 작물 모드는 Orchardist, Garden Patch, Gain Grains, Spice Route, Fungi Folk, Cash Crops의 6개입니다.

```mermaid
flowchart LR
  PC[Picky Climate] -.-> CROPS[작물 모드 6개]
  FS[Farming Season] -.-> CROPS
  AQ[Aquaworks] -.-> CROPS
  FS -.-> BS[Bountiful Seas]
  CROPS -.-> TD[Thousand Dishes]
  BS -.-> TD
  TD -.-> GV[Grindset Villager]
  CROPS -.-> GV
  CR[Currency Reform] -.-> CROPS
  CR -.-> BS
  CR -.-> TD
  CR -.-> GV
  MB[Metabolism Boost] -.-> TMH[Too Many Hearts]
```

| 깔면 | 이 모드가 | 이렇게 달라집니다 |
|---|---|---|
| Picky Climate | 작물 모드 6개 | 기후가 맞는 바이옴에서만 자랍니다 |
| Farming Season | 작물 모드 6개 | 제철에만 자랍니다 |
| Farming Season | Bountiful Seas | 해초가 제철에 1.5배로, 아니면 절반으로 자랍니다 |
| Aquaworks | 작물 모드 6개 | 스프링클러로 빨리 자랍니다. 나무와 버섯은 빨라지지 않습니다 |
| 작물 모드 6개, Bountiful Seas | Thousand Dishes | 만들 수 있는 요리가 119가지에서 1183가지로 늘어납니다 |
| 작물 모드 6개 | Grindset Villager | 식량창고의 농부가 밭작물을 거둡니다. 나무, 버섯, 물 작물은 거두지 않습니다 |
| Thousand Dishes | Grindset Villager | 요리사 등록소가 생깁니다 |
| Currency Reform | 작물 모드 6개, Bountiful Seas, Thousand Dishes, Grindset Villager | 주민과 에메랄드 대신 동전으로 거래합니다 |
| Metabolism Boost | Too Many Hearts | 늘어난 배고픔 최대치가 숫자로 나옵니다 |

Patina Circuits, Lightpath, Tread Lightly, Slabs!는 다른 모드와 이어지는 기능이 없습니다.

## 문제가 생겼을 때

| 이럴 때 | 이렇게 하세요 |
|---|---|
| `Incompatible mods found!`가 나오며 게임이 안 켜져요 | 모드가 마인크래프트 버전과 맞는지, Fabric API를 넣었는지 봅니다. 작물 모드, Picky Climate, Farming Season은 [옛 번호의 파일](UPDATING.md)과 섞을 수 없습니다 |
| 새 파일을 넣었는데 옛 버전 그대로예요 | `mods` 폴더에서 같은 모드의 옛 파일을 지웁니다. 옛 번호가 더 커서 게임이 옛 파일을 고릅니다 |
| 작물이 안 자라거나 시들어요 | Picky Climate가 있으면 기후를, Farming Season이 있으면 제철을 봅니다. 맞지 않으면 [온실](shared/GROWING.md#온실)에서 기릅니다 |
| 버섯이 안 자라요 | 밝기 12 이하의 어두운 곳으로 옮깁니다 |
| 과일나무에 열매가 안 열려요 | 꽃이 핀 잎에만 열립니다. 0.1.4까지 심은 나무에는 그런 잎이 없으니 묘목을 새로 심습니다 |
| 온실 블록을 만들 수 없어요 | Picky Climate나 Farming Season이 있을 때만 만들 수 있습니다 |
| 조합대에서 빵이나 케이크가 안 만들어져요 | Thousand Dishes를 깔면 [요리 도구](thousand-dishes/README.md)로 만듭니다 |
| 주민이 에메랄드를 안 받아요 | Currency Reform을 깔면 [동전](currency-reform/README.md)으로 거래합니다 |

풀리지 않으면 [이슈](../../issues)에 마인크래프트 버전, 깐 모드, `logs/latest.log` 파일을 함께 남겨 주세요.

## 소스 코드와 빌드

### 폴더

`모드/모드 로더/마인크래프트 버전/파일` 순서로 나눕니다. 버전 폴더의 이름은 그 파일이 되는 버전입니다. `26.1-26.4`는 26.1부터 26.4.1까지, `1.21.2-1.21.5`는 1.21.2부터 1.21.5까지, `1.21.11`은 1.21.11에서만 됩니다.

```
bountiful-seas/
  README.md                      설명서
  README.en.md                   영어 설명서
  fabric/
    26.4/
      bountiful-seas-0.1.4.jar   모드 파일
      src/                       소스 코드
```

Aquaworks, Tread Lightly, Metabolism Boost, Too Many Hearts가 아닌 모드의 26.1보다 옛 버전용 폴더와, Picky Climate, 작물 모드 6개, Farming Season, Thousand Dishes의 `26.1-26.2`와 `26.3` 폴더에는 코드와 데이터만 있습니다. 그림과 모델은 빌드할 때 옆에 있는 26.x용 폴더에서 가져옵니다.

`shared`는 모드가 아니라, 농사와 요리 모드들이 함께 쓰는 목록, 그림 도구, 자동 시험입니다. [작물 기르는 법](shared/GROWING.md)도 여기에 있습니다.

### 직접 빌드하기

Java 25가 필요합니다. Windows에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다.

- Picky Climate, 작물 모드 6개, Farming Season, Aquaworks, Tread Lightly, Thousand Dishes는 맨 위 폴더에서 `./gradlew build`를 실행합니다.
- Picky Climate, 작물 모드 6개, Farming Season의 26.1~26.2용과 그보다 옛 버전용은 `shared/fabric/버전` 폴더에서 `./gradlew build`를 실행합니다. 8개가 함께 빌드됩니다.
- 나머지는 모두 `모드/fabric/버전` 폴더에서 `./gradlew build`를 실행합니다.

## 라이선스

이 저장소에는 오픈 소스 라이선스를 붙이지 않았습니다. 코드와 직접 만든 그림의 권리는 만든 사람에게 있습니다(All Rights Reserved). 일부 그림은 MIT 라이선스로 공개된 다른 모드의 것이고, 출처와 라이선스는 각 모드의 `*-third-party-art.txt`와 `third_party` 폴더에 있습니다.

Minecraft의 공식 제품이 아니며, Mojang이나 Microsoft의 승인을 받거나 그와 관련된 것이 아닙니다.
