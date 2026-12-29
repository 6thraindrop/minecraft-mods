"""요리 모드의 조리법, 태그, 모델, 그림, 번역을 요리.csv로 만든다.

사용법: python tools/cooking.py
결과는 cooking/src/main/generated에 쓰이며, 직접 고치지 않는다.
"""
import csv
import functools
import itertools

import cooking_art as art
import cooking_blocks
import cooking_sprouts
import cooking_village
from generate import MODULES, ROOT, VANILLA_FRUIT, Module, item, state, table, write_json
from textures import credits

ID = "thousand_dishes"
MOD_IDS = {name: mod_id for name, (_, mod_id, *_) in MODULES.items()}
VANILLA = {
    "밀": "wheat", "당근": "carrot", "감자": "potato", "비트": "beetroot", "호박": "pumpkin", "수박": "melon_slice", "달콤한 열매": "sweet_berries",
    "코코아": "cocoa_beans", "사과": "apple", "갈색 버섯": "brown_mushroom", "붉은 버섯": "red_mushroom", "호박씨": "pumpkin_seeds", "설탕": "sugar",
    "꿀": "honey_bottle", "우유": "milk_bucket", "빵": "bread", "켈프": "kelp", "말린 켈프": "dried_kelp", "눈덩이": "snowball", "소고기": "beef",
    "돼지고기": "porkchop", "닭고기": "chicken", "양고기": "mutton", "토끼고기": "rabbit", "대구": "cod", "연어": "salmon", "열대어": "tropical_fish", "복어": "pufferfish", "달걀": "#minecraft:eggs",
    "선반 버섯": "shelf_mushroom", "그릇": "bowl",
}
FISHING = "bountiful_seas"
# 낚시 모드의 물고기. 그 모드는 저장소가 따로라서 이름을 여기에 적는다 (fishing/물고기.csv와 같아야 한다)
FISH = dict(pair.split(":") for pair in """
    고등어:mackerel 전갱이:horse_mackerel 참돔:red_seabream 우럭:rockfish 광어:flounder 날치:flying_fish 만새기:mahi_mahi
    다금바리:longtooth_grouper 청어:herring 명태:pollock 대왕넙치:halibut 열빙어:capelin 북극곤들매기:arctic_char 이빨고기:toothfish
    갈치:hairtail 아귀:monkfish 참치:tuna 청새치:blue_marlin 산갈치:oarfish 은어:sweetfish 쏘가리:mandarin_fish
    뱀장어:eel 철갑상어:sturgeon 송어:trout 잉어:carp 붕어:crucian_carp 배스:largemouth_bass 강꼬치고기:northern_pike
    빙어:smelt 메기:catfish 미꾸라지:loach 가물치:snakehead 피라냐:piranha 틸라피아:tilapia 아로와나:arowana
    피라루쿠:arapaima 산천어:masu_salmon 열목어:lenok 눈먼동굴고기:blind_cavefish 동굴미꾸라지:cave_loach 동굴메기:cave_catfish 동굴둑중개:cave_sculpin
    올름:olm 게:crab 바닷가재:lobster 새우:shrimp 조개:clam 문어:octopus 민물가재:crayfish
    징거미새우:freshwater_prawn 오징어:squid 갑오징어:cuttlefish 낙지:long_arm_octopus 주꾸미:webfoot_octopus 꽃게:swimming_crab 대게:snow_crab
    닭새우:spiny_lobster 갯가재:mantis_shrimp 참게:mitten_crab 굴:oyster 홍합:mussel 가리비:scallop 전복:abalone 소라:turban_shell 꼬막:cockle
    재첩:freshwater_clam 우렁이:pond_snail 성게:sea_urchin 해삼:sea_cucumber 멍게:sea_squirt
    멸치:anchovy 정어리:sardine 까나리:sand_lance 전어:gizzard_shad 꽁치:saury 밴댕이:sardinella 크릴:krill 젓새우:paste_shrimp
    날치알:flying_fish_roe
""".split())
# 낚시 모드의 해초 (fishing/해초.csv와 같아야 한다). 켈프는 바닐라 것이다
SEAWEED = {
    "미역": "wakame", "우뭇가사리": "agar_weed", "김": "laver", "톳": "hijiki", "파래": "sea_lettuce", "매생이": "maesaengi",
    "말린 미역": "dried_wakame", "말린 우뭇가사리": "dried_agar_weed", "말린 김": "dried_laver", "말린 톳": "dried_hijiki", "말린 파래": "dried_sea_lettuce", "말린 매생이": "dried_maesaengi",
    "우무": "agar_jelly",
}
# 떼로 다니는 것을 구워 말린 것
DRIED_FISH = {"말린 멸치": "dried_anchovy", "말린 까나리": "dried_sand_lance", "말린 밴댕이": "dried_sardinella", "말린 크릴": "dried_krill", "말린 젓새우": "dried_paste_shrimp"}
# 요리 도구로 만들지 않고 도축, 채굴, 대나무에서 얻는 재료
GATHERED = dict(pair.split(":") for pair in """
    등심:beef_sirloin 소갈비:beef_ribs 양지:beef_brisket 사골:beef_bones 소꼬리:oxtail 곱창:tripe
    삼겹살:pork_belly 목살:pork_neck 등갈비:pork_ribs 뒷다리살:pork_leg 돼지_족:pig_trotter 돼지비계:pork_fat 선지:blood
    닭다리:chicken_leg 닭날개:chicken_wing 닭가슴살:chicken_breast 닭발:chicken_feet 양갈비:lamb_ribs 양다리:lamb_leg
    암염_조각:rock_salt_chunk 죽순:bamboo_shoot
""".split())
GATHERED = {name.replace("_", " "): item_id for name, item_id in GATHERED.items()}
# 도축칼로 잡은 동물이 바닐라 고기에 더해 주는 것: 확률(%)과 최대 개수. 흔한 부위 80, 보통 45, 귀한 부위 15로 나눈다
BUTCHERING = {
    "cow": {"등심": (80, 2), "소갈비": (45, 2), "양지": (45, 2), "사골": (45, 1), "곱창": (15, 1), "소꼬리": (15, 1), "선지": (15, 1)},
    "pig": {"삼겹살": (80, 2), "목살": (45, 2), "등갈비": (45, 2), "뒷다리살": (45, 1), "돼지 족": (45, 2), "돼지비계": (45, 1), "곱창": (15, 1), "선지": (15, 1)},
    "chicken": {"닭다리": (80, 2), "닭날개": (45, 2), "닭가슴살": (45, 1), "닭발": (45, 2)},
    "sheep": {"양갈비": (80, 2), "양다리": (45, 1)},
}
# 바다의 청크 몇 개에 한 번꼴로 암염 광맥이 생기는지
ROCK_SALT_RARITY = 24
BUTCHERING |= {"mooshroom": BUTCHERING["cow"], "hoglin": BUTCHERING["pig"]}
# 하나만 있어도 되는 비슷한 재료의 묶음
GROUPS = {
    "#버섯": ("mushrooms", "갈색 버섯,붉은 버섯,선반 버섯,표고버섯,송이버섯,느타리버섯,팽이버섯,새송이버섯,목이버섯,양송이버섯,노루궁뎅이버섯,능이버섯"),
    "#베리": ("berries", "달콤한 열매,딸기,블루베리,라즈베리,크랜베리,블랙베리"),
    "#견과": ("nuts", "밤,호두,아몬드,잣,피칸,헤이즐넛,피스타치오,캐슈넛,마카다미아,땅콩"),
    "#호박류": ("pumpkins", "호박,단호박"),
    "#생선": ("fish", "대구,연어,고등어,전갱이,참돔,우럭,광어,날치,만새기,다금바리,청어,명태,대왕넙치,열빙어,북극곤들매기,이빨고기,갈치,아귀,참치,청새치,산갈치,은어,쏘가리,뱀장어,철갑상어,송어,잉어,붕어,배스,강꼬치고기,빙어,메기,미꾸라지,가물치,피라냐,틸라피아,아로와나,피라루쿠,산천어,열목어,눈먼동굴고기,동굴미꾸라지,동굴메기,동굴둑중개,올름,멸치,정어리,까나리,전어,꽁치,밴댕이"),
    "#작은 물고기": ("small_fish", "전갱이,날치,청어,열빙어,은어,붕어,빙어,미꾸라지,피라냐,눈먼동굴고기,동굴미꾸라지,동굴둑중개,올름,멸치,정어리,까나리,전어,꽁치,밴댕이"),
    "#동굴 물고기": ("cave_fish", "눈먼동굴고기,동굴미꾸라지,동굴메기,동굴둑중개"),
    "#해산물": ("seafood", "게,바닷가재,새우,조개,문어,민물가재,징거미새우,오징어,갑오징어,낙지,주꾸미,꽃게,대게,닭새우,갯가재,참게,굴,홍합,가리비,전복,소라,꼬막,재첩,우렁이,성게,해삼,멍게,크릴,젓새우"),
    "#게": ("crabs", "게,꽃게,대게,참게"),
    "#새우": ("shrimp", "새우,징거미새우"),
    "#젓새우": ("pickling_shrimp", "새우,징거미새우,젓새우,크릴"),
    "#말린 생선": ("dried_fish", "말린 멸치,말린 까나리,말린 밴댕이"),
    "#말린 새우": ("dried_shrimp", "말린 젓새우,말린 크릴"),
    "#김": ("laver", "말린 켈프,말린 김"),
    "#미역": ("wakame", "미역,말린 미역"),
    "#톳": ("hijiki", "톳,말린 톳"),
    "#파래": ("sea_lettuce", "파래,말린 파래"),
    "#매생이": ("maesaengi", "매생이,말린 매생이"),
    "#볶음 간장": ("stir_fry_sauces", "굴소스,간장"),
    "#맥아": ("malts", "엿기름,보리"),
    "#가루 곡물": ("flour_grains", "밀,보리,호밀,귀리"),
    "#기름 작물": ("oil_crops", "호박씨,땅콩,목화"),
    "#식용유": ("cooking_oils", "식용유,카놀라유,올리브유"),
    "#볶음 기름": ("neutral_oils", "식용유,카놀라유"),
    "#튀김 기름": ("frying_oils", "식용유,카놀라유,올리브유,라드"),
    "#소고기": ("beef_cuts", "소고기,등심,양지,소갈비"),
    "#돼지고기": ("pork_cuts", "돼지고기,삼겹살,목살,뒷다리살,등갈비"),
    "#닭고기": ("chicken_cuts", "닭고기,닭다리,닭가슴살,닭날개"),
    "#양고기": ("lamb_cuts", "양고기,양갈비,양다리"),
    "#다질 고기": ("mincing_meats", "소고기,돼지고기,등심,양지,목살,뒷다리살"),
    "#뼈와 껍질": ("gelatin_parts", "돼지 족,닭발,소꼬리"),
    "#베이컨": ("bacons", "베이컨,돼지고기"),
    "#소시지": ("sausages", "소시지,돼지고기"),
    "#생햄": ("hams", "생햄,햄,돼지고기"),
    "#굳히는 재료": ("setting_agents", "말린 우뭇가사리,젤라틴"),
    "#전분 작물": ("starch_crops", "감자,고구마,카사바,옥수수"),
}
TOOLS = {
    "도마": "cutting_board", "프라이팬": "frying_pan", "절구": "mortar", "냄비": "cooking_pot",
    "찜기": "steamer", "오븐": "oven", "음료대": "drink_station", "발효통": "fermenter", "기름틀": "oil_press", "튀김기": "fryer",
}
# 틱. 도마는 칼질 수로 정하므로 시간이 없고, 발효통은 요리마다 다르다
TIMES = {"도마": 0, "프라이팬": 160, "절구": 100, "냄비": 200, "찜기": 300, "오븐": 200, "음료대": 100, "기름틀": 160, "튀김기": 160}
SAUCES_AT_ONCE = 2
# 양념이 아니지만 한 번에 여러 개가 나오는 것
MATERIALS_AT_ONCE = {"salt": 2, "cooking_oil": 2, "sesame_oil": 2, "olive_oil": 2, "canola_oil": 2, "anchovy_broth": 2}
# 칼 없이 도마에서 빈손으로 만드는 것
BY_HAND = ("dough",)
# 조합대 대신 요리 도구로 만드는 바닐라 음식: (도구, 재료, 개수, 막을 바닐라 조합법). 먹으면 그릇이 나오는 것은 그릇도 넣는다
VANILLA_DISHES = {
    "bread": ("오븐", "반죽", 1, ["bread"]),
    "cookie": ("오븐", "밀가루, 코코아", 8, ["cookie"]),
    "cake": ("오븐", "밀가루, 달걀, 우유, 설탕", 1, ["cake"]),
    "pumpkin_pie": ("오븐", "반죽, 호박, 설탕, 달걀", 1, ["pumpkin_pie"]),
    "mushroom_stew": ("냄비", "#버섯, 그릇", 1, ["mushroom_stew"]),
    "beetroot_soup": ("냄비", "비트, 그릇", 1, ["beetroot_soup"]),
    "rabbit_stew": ("냄비", "토끼고기, 감자, 당근, #버섯, 그릇", 1, [f"rabbit_stew_from_{color}_mushroom" for color in ("brown", "red", "shelf")]),
}
# 요리.csv의 재료를 구할 수 없을 때만 쓰는 중간 재료의 대체 재료. 실제로도 그렇게 만들어 같은 이름으로 부르는 것만 적고, 나머지는 꺼 둔다
SUBSTITUTES = {
    "앤초비": "멸치, 소금, #식용유",
    "고추장": "고춧가루, 밀, 꿀, 소금",
    "양념장": "간장, 참기름, 설탕",
    "데리야키 소스": "간장, 꿀",
    "쯔유": "간장, 말린 켈프, 설탕",
    "케첩": "비트, 식초, 설탕",
    "돈가스 소스": "케첩, 사과, 식초, 설탕",
    "바비큐 소스": "케첩, 식초, 꿀",
    "우스터소스": "생선 액젓, 사과, 식초, 설탕",
    "굴소스": "#버섯, 간장, 설탕, 소금, 전분",
    "고추기름": "#볶음 기름, 고춧가루, 대파",
    "그린 커리 페이스트": "레몬그라스, 고추, 고수, 마늘, 소금",
    "땅콩 소스": "땅콩, 간장, 설탕",
    "살사": "토마토, 양파, 고추, 식초, 소금",
    "몰레 소스": "코코아, 고추, 호박씨",
    "바질 페스토": "바질, 호박씨, 치즈, 마늘, #식용유",
    "허브 버터": "버터, 파슬리, 소금",
    "타마린드 처트니": "타마린드, 설탕, 소금",
}
MATERIALS = ("가공 재료", "양념·소스")
DRINKS = ("음료", "술")
EFFECTS = {
    "힘": "strength", "저항": "resistance", "신속": "speed", "재생": "regeneration", "성급함": "haste", "행운": "luck", "흡수": "absorption", "야간 투시": "night_vision",
    "돌고래의 우아함": "dolphins_grace", "화염 저항": "fire_resistance", "수중 호흡": "water_breathing", "점프 강화": "jump_boost",
}
# 마을의 집 목록에서 식당이 차지하는 몫. 마을마다 집과 길의 수가 달라, 세 곳에 한 곳쯤 식당이 있게 맞췄다
RESTAURANT_WEIGHTS = {"plains": 6, "taiga": 5, "snowy": 5, "desert": 14, "savanna": 4}
# 요리책에서 고르는 나라. 차례대로 나온다. 애매한 요리는 나라를 적지 않는다
COUNTRIES = {
    "한식": ("korean", "Korean"), "일식": ("japanese", "Japanese"), "중화 요리": ("chinese", "Chinese"), "인도": ("indian", "Indian"),
    "태국": ("thai", "Thai"), "베트남": ("vietnamese", "Vietnamese"), "인도네시아": ("indonesian", "Indonesian"), "말레이시아·싱가포르": ("malaysian", "Malay, Singaporean"), "필리핀": ("filipino", "Filipino"),
    "이탈리아": ("italian", "Italian"), "프랑스": ("french", "French"), "스페인": ("spanish", "Spanish"), "영국·아일랜드": ("british_irish", "British, Irish"), "게르만": ("germanic", "Germanic"),
    "지중해": ("mediterranean", "Mediterranean"), "북유럽": ("nordic", "Nordic"), "동유럽": ("eastern_european", "Eastern European"),
    "미국식": ("american", "American"), "멕시코": ("mexican", "Mexican"), "남미": ("south_american", "South American"), "카리브해": ("caribbean", "Caribbean"),
    "중동": ("middle_eastern", "Middle Eastern"), "아프리카": ("african", "African"),
}
GRADES = {"간단": "simple", "보통": "common", "정성": "fine", "고급": "premium"}
ALCOHOL = {"약함": "weak", "보통": "medium", "독함": "strong"}
# 등급이 높을수록 오래 든든하다. 마실 것은 꿀병처럼 금방 꺼진다
SATURATION = {"간단": 0.3, "보통": 0.6, "정성": 0.7, "고급": 0.8}
DRINK_SATURATION = 0.1
# id를 그대로 옮기면 어색한 영어 이름
ENGLISH = {
    "farikal": "Lamb and Cabbage Stew", "risgrynsgrot": "Nordic Rice Porridge", "halo_halo": "Halo-Halo", "kare_kare": "Kare-Kare", "puto": "Puto Rice Cakes", "che": "Mung Bean Che", "menbosha": "Shrimp Toast", "beef_sirloin": "Beef Sirloin", "blood": "Fresh Blood", "tripe": "Intestines", "grape_gummy": "Grape Jelly", "kelp_rib_soup": "Kelp Pork Rib Soup", "bagel_sandwich": "Bacon Cheese Sandwich",
    "soybean_sprout_rice": "Soybean Sprout Rice", "sprout_bibimbap": "Fresh Sprout Bibimbap", "salmon_hand_roll": "Salmon Hand Roll", "sprout_rice_soup": "Soybean Sprout Rice Soup", 
    "sprout_fried_noodles": "Bean Sprout Fried Noodles", "sprout_bulgogi": "Soybean Sprout Bulgogi", "braised_seafood_sprouts": "Braised Seafood with Sprouts", "brisket_sprouts": "Brisket and Bean Sprouts", "salmon_sprout_roll": "Salmon Radish Sprout Rolls",
    "chicken_mustard_salad": "Chilled Chicken in Mustard Sauce", "mung_sprout_salad": "Mung Bean Sprout Salad", "stir_fried_mung_sprouts": "Stir-Fried Bean Sprouts", "nokdujeon": "Mung Bean Pancake", "chilled_tofu": "Chilled Tofu", "egg_cress_sandwich": "Egg and Cress Sandwich",
    "buckwheat_sprout_apple_salad": "Buckwheat Sprout and Apple Salad",
    "spicy_glass_noodles": "Spicy Glass Noodles", "ants_climbing_a_tree": "Ants Climbing a Tree", "jjimdak": "Jjimdak Braised Chicken", "goong_ob_woonsen": "Shrimp and Glass Noodle Pot", "beef_broccoli": "Beef and Broccoli", "pepper_japchae": "Pepper Pork Japchae",
    "nanjawanseu": "Braised Pork Patties", "yusanseul": "Braised Sea Cucumber and Shrimp", "palbochae": "Eight Treasure Stir-Fry", "oyster_sauce_lettuce": "Lettuce in Oyster Sauce", "oyster_sauce_mushrooms": "Mushrooms in Oyster Sauce", "asparagus_shrimp": "Asparagus and Shrimp",
    "yum_woon_sen": "Yum Woon Sen", "cha_gio": "Fried Spring Rolls",
    "soy_garlic_chicken": "Soy Garlic Chicken", "dakgangjeong": "Sweet Crispy Chicken", "kkanpunggi": "Spicy Garlic Fried Chicken", "youlinji": "Crispy Chicken with Scallion Sauce", "guobaorou": "Crispy Sweet and Sour Pork",
    "hot_bar": "Fish Cake Bar", "stir_fried_sundae": "Stir-Fried Sundae", "white_sundae": "White Stir-Fried Sundae", "stuffed_pepper_fritters": "Stuffed Pepper Fritters", "tteok_skewers": "Tteok Skewers", "rose_tteokbokki": "Rosé Tteokbokki", "bunsik_platter": "Korean Street Food Platter",
    "wine_gelatin": "Wine Jelly", "konjac_gelatin": "Konjac Jelly", "pot_au_feu": "Pot-au-Feu", "bak_kut_teh": "Bak Kut Teh", "croque_monsieur": "Croque-Monsieur", "yukhoe": "Beef Tartare Yukhoe",
    "bbq_sauce": "Barbecue Sauce", "sweet_red_bean": "Sweet Red Bean Paste", "bulgogi_sauce": "Bulgogi Marinade", "five_spice": "Five-Spice Powder", "xo_sauce": "XO Sauce",
    "hainan_chicken_rice": "Hainanese Chicken Rice", "xo_fried_rice": "XO Fried Rice", "cream_of_mushroom": "Cream of Mushroom Soup", "shepherds_pie": "Shepherd's Pie",
    "asparagus_bacon": "Asparagus Pork Rolls", "melon_ham": "Melon and Ham", "king_oyster_butter": "Buttered King Oyster Mushroom", "lions_mane_steak": "Lion's Mane Steak",
    "tomato_egg": "Tomato and Eggs", "salted_shrimp_zucchini": "Zucchini with Salted Shrimp", "yuxiang_eggplant": "Yuxiang Eggplant",
    "hot_sour_soup": "Hot and Sour Soup", "sweet_sour_pork": "Sweet and Sour Pork", "sweet_sour_mandarin_fish": "Sweet and Sour Mandarin Fish",
    "blt_sandwich": "BLT Sandwich", "tropical_bowl": "Tropical Fruit Bowl", "tuna_nicoise": "Tuna Niçoise", "caviar_canape": "Caviar Canapé", "catfish_po_boy": "Catfish Po' Boy",
    "creme_brulee": "Crème Brûlée", "beet_caramel": "Sugar Beet Caramel", "sweet_potato_mattang": "Candied Sweet Potato", "coffee_cup": "Cup of Coffee", "bbq_ribs": "BBQ Ribs",
    "rose_wine": "Rosé Wine", "pina_colada": "Piña Colada", "kahlua_milk": "Coffee Liqueur Milk", "yangnyeom_chicken": "Spicy Fried Chicken", "stuffed_clams": "Midye Dolma",
    "squid_stuffed_rice": "Squid Stuffed with Rice", "stuffed_squid": "Korean Stuffed Squid", "long_arm_octopus_rice_bowl": "Long Arm Octopus Rice Bowl", "spicy_long_arm_octopus": "Spicy Long Arm Octopus",
    "grilled_long_arm_octopus": "Grilled Long Arm Octopus", "clear_octopus_soup": "Clear Long Arm Octopus Soup", "sea_urchin_sushi": "Sea Urchin Gunkan", "clam_rice_salad": "Freshwater Clam Rice Bowl",
    "buddha_jumps_wall": "Buddha Jumps Over the Wall", "crispy_rice_soup": "Crispy Rice Seafood Soup", "moules_marinieres": "Moules Marinières", "crayfish_etouffee": "Crayfish Étouffée",
    "oyster_jeon": "Korean Oyster Pancakes", "coquilles_saint_jacques": "Coquilles Saint-Jacques", "raw_oysters": "Oysters with Lemon", "maryland_crab": "Maryland Steamed Crab",
    "octopus_olive_sauce": "Octopus in Olive Sauce", "chalaca_mussels": "Mussels a la Chalaca", "oyster_po_boy": "Oyster Po' Boy",
    "engadine_tart": "Caramel Walnut Tart", "tarte_tatin": "Tarte Tatin", "galette_des_rois": "Galette des Rois", "mille_feuille": "Mille-Feuille", "chicken_pot_pie": "Chicken Pot Pie", "maamoul": "Ma'amoul",
    "langue_de_chat": "Langue de Chat", "souffle": "Soufflé", "fondant_au_chocolat": "Chocolate Fondant", "pineapple_upside_down_cake": "Pineapple Upside-Down Cake", "eclair": "Éclair", "paris_brest": "Paris-Brest",
    "crepe": "Crêpe", "pain_au_chocolat": "Pain au Chocolat", "walnut_cookie": "Chinese Walnut Cookie",
    "kerala_mussels": "Kerala Mussel Roast", "escargot": "Pond Snail Escargot", "mussel_saganaki": "Mussel Saganaki",
    "jeyuk": "Spicy Stir-Fried Pork", "dressed_herring": "Dressed Herring Salad", "stir_fried_fish_cake": "Stir-Fried Fish Cake", "stir_fried_mushrooms": "Stir-Fried Mushrooms",
}


def english(food_id):
    name = ENGLISH.get(food_id, food_id.replace("_gelatin", "_jelly").replace("_", " ").title())
    for word in ("And", "Con", "De", "Of"):
        name = name.replace(f" {word} ", f" {word.lower()} ")
    return name

# 이름: (영어, 한국어, 캐는 도구)
BLOCKS = {
    "cutting_board": ("Cutting Board", "도마", "axe"),
    "frying_pan": ("Frying Pan", "프라이팬", "pickaxe"),
    "mortar": ("Mortar and Pestle", "절구", "pickaxe"),
    "cooking_pot": ("Cooking Pot", "냄비", "pickaxe"),
    "steamer": ("Bamboo Steamer", "찜기", "axe"),
    "oven": ("Oven", "오븐", "pickaxe"),
    "drink_station": ("Drink Station", "음료대", "axe"),
    "fermenter": ("Fermentation Crock", "발효통", "pickaxe"),
    "oil_press": ("Oil Press", "기름틀", "axe"),
    "fryer": ("Deep Fryer", "튀김기", "pickaxe"),
}
TURNS = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}}
PLANKS, IRON, COPPER = "#minecraft:planks", "minecraft:iron_ingot", "minecraft:copper_ingot"
# 도구를 만드는 조합법: (모양, 재료, 조합법 책에 나타나게 하는 재료)
CRAFTING = {
    "kitchen_knife": ([" I", "S "], {"I": IRON, "S": "minecraft:stick"}, IRON),
    "butcher_knife": ([" II", " II", " S "], {"I": IRON, "S": "minecraft:stick"}, IRON),
    "oil_press": (["PIP", "PCP", "SSS"], {"P": PLANKS, "I": IRON, "C": COPPER, "S": "#minecraft:stone_crafting_materials"}, COPPER),
    "fryer": (["IBI", "III"], {"I": IRON, "B": "minecraft:iron_bars"}, IRON),
    "salt_pan": (["P P", "CCC"], {"P": PLANKS, "C": "minecraft:clay"}, "minecraft:clay"),
    "cutting_board": (["PPP", "SSS"], {"P": PLANKS, "S": "minecraft:stick"}, PLANKS),
    "frying_pan": (["II ", "II ", "  S"], {"I": IRON, "S": "minecraft:stick"}, IRON),
    "mortar": ([" S ", "C C", "CCC"], {"C": "#minecraft:stone_crafting_materials", "S": "minecraft:stick"}, "#minecraft:stone_crafting_materials"),
    "cooking_pot": (["C C", "CCC"], {"C": COPPER}, COPPER),
    "steamer": (["BBB", "BPB", "BBB"], {"B": "minecraft:bamboo", "P": PLANKS}, "minecraft:bamboo"),
    "oven": (["BBB", "BFB", "BIB"], {"B": "minecraft:brick", "F": "minecraft:furnace", "I": IRON}, "minecraft:brick"),
    "drink_station": (["GCG", "PPP"], {"G": "minecraft:glass_bottle", "C": COPPER, "P": PLANKS}, "minecraft:glass_bottle"),
    "fermenter": (["TTT", "TBT", "TTT"], {"T": "minecraft:brick", "B": "minecraft:barrel"}, "minecraft:barrel"),
}
TEXTS = {
    "itemGroup.{}": ("Thousand Dishes", "Thousand Dishes"),
    "item.{}.butcher_knife": ("Butcher Knife", "도축칼"),
    "tooltip.{}.butcher_knife": ("Cows, pigs, chickens and sheep killed with it also drop cuts of meat", "이 칼로 소, 돼지, 닭, 양을 잡으면 고기에 더해 여러 부위가 나온다"),
    "tooltip.{}.salt_pan": ("Fill with a water bucket within 16 blocks of the sea and let it dry in bright light. Refills by itself next to water", "바다나 해변에서 16칸 안에 놓고 물 양동이로 채워 밝은 곳에서 말리면 소금이 된다. 옆에 물이 있으면 저절로 찬다"),
    "message.{}.fresh_water": ("Only seawater leaves salt. Place it within 16 blocks of an ocean or a beach", "민물로는 소금을 얻을 수 없다. 바다나 해변에서 16칸 안에 놓아야 한다"),
    "effect.{}.tipsy": ("Tipsy", "취기"),
    "tooltip.{}.effect": ("%s for %s s", "%s %s초"),
    "tooltip.{}.weak": ("Weak alcohol. Each drink while tipsy adds %s%% to the chance of feeling sick", "약한 술. 취했을 때 마실 때마다 탈이 날 확률이 %s%% 오른다"),
    "tooltip.{}.medium": ("Medium alcohol. Each drink while tipsy adds %s%% to the chance of feeling sick", "보통 술. 취했을 때 마실 때마다 탈이 날 확률이 %s%% 오른다"),
    "tooltip.{}.strong": ("Strong alcohol. Each drink while tipsy adds %s%% to the chance of feeling sick", "독한 술. 취했을 때 마실 때마다 탈이 날 확률이 %s%% 오른다"),
    "item.{}.kitchen_knife": ("Kitchen Knife", "칼"),
    "entity.{}.villager.cook": ("Cook", "요리사"),
    "item.{}.cookbook": ("Cookbook", "요리책"),
    "item.{}.burnt_food": ("Burnt Food", "탄 음식"),
    "item.{}.strange_food": ("Strange Food", "이상한 음식"),
    "item.{}.used_oil": ("Used Cooking Oil", "폐식용유"),
    "tooltip.{}.used_oil": ("Left after frying. Burns as fuel", "튀기고 남은 기름. 연료로 태울 수 있다"),
    "tooltip.{}.fryer": ("Place over fire and pour in oil. One bottle fries %s times and then has to be taken out", "불 위에 놓고 기름을 붓는다. 한 번 부으면 %s번 튀기고, 다 쓴 기름은 꺼내야 한다"),
    "tooltip.{}.cutting_board": ("Put ingredients on it, then use a knife %s times. Flour is kneaded with an empty hand", "재료를 올리고 칼로 %s번 우클릭한다. 밀가루는 빈손으로 반죽한다"),
    "tooltip.{}.frying_pan": ("Place over fire, add ingredients, then use an empty hand to start. Take the food out before it burns", "불 위에 놓고 재료를 올린 뒤 빈손으로 우클릭하면 시작한다. 타기 전에 꺼낸다"),
    "tooltip.{}.needs_fire": ("Place over fire, such as a campfire or a lit oven", "모닥불이나 켜진 오븐 같은 불 위에 놓는다"),
    "tooltip.{}.oven": ("Burns fuel, and also heats a pan, pot, steamer or fryer placed on top", "연료를 태워 굽는다. 위에 놓은 프라이팬, 냄비, 찜기, 튀김기도 데운다"),
    "gui.{}.start": ("Start", "시작"),
    "gui.{}.stop": ("Stop", "멈춤"),
    "gui.{}.start.tooltip": ("Starts cooking and keeps going while the ingredients last. Wrong mixtures turn into strange food", "조리를 시작하고 재료가 떨어질 때까지 이어서 만든다. 요리법에 없는 재료를 섞으면 이상한 음식이 된다"),
    "gui.{}.pin": ("Pin", "고정"),
    "gui.{}.unpin": ("Unpin", "해제"),
    "gui.{}.pin.tooltip": ("Only accepts the ingredients of this dish and starts by itself. Use it with hoppers", "이 요리의 재료만 받고, 다 모이면 저절로 시작한다. 깔때기로 자동화할 때 쓴다"),
    "gui.{}.recipes": ("Recipes", "요리법"),
    "gui.{}.recipes.tooltip": ("Shows what this tool can make. Click a dish to put its ingredients in, or Shift-click to put in as many as you have", "이 도구의 요리법을 보여 준다. 요리를 누르면 재료를 채우고, Shift를 누른 채 누르면 가진 만큼 채운다"),
    "gui.{}.search": ("Search...", "이름으로 찾기..."),
    "gui.{}.countries": ("Cuisines", "나라 목록"),
    "gui.{}.country": ("Cuisine: %s", "나라: %s"),
    "gui.{}.country.choose": ("Choose a cuisine", "나라를 고른다"),
    "gui.{}.country.all": ("All", "전체"),
    "gui.{}.country.other": ("Other", "그 밖"),
    **{f"gui.{{}}.country.{key}": (english_name, name) for name, (key, english_name) in COUNTRIES.items()},
    "gui.{}.nothing": ("Nothing found", "찾는 요리가 없다"),
    "gui.{}.choose": ("Choose a dish on the left. Dishes you can make now come first, in bright letters", "왼쪽에서 요리를 고른다. 지금 만들 수 있는 요리가 밝은 글씨로 먼저 나온다"),
    "gui.{}.back": ("Back", "뒤로"),
    "gui.{}.ingredients": ("Ingredients", "재료"),
    "gui.{}.any_of": ("%s or %s similar", "%s 외 %s가지"),
    "gui.{}.makes": ("Makes %s", "한 번에 %s개"),
    "gui.{}.material": ("Cooking ingredient", "중간 재료"),
    "gui.{}.vanilla": ("Basic food", "기본 음식"),
    "gui.{}.simple": ("Simple", "간단"),
    "gui.{}.common": ("Common", "보통"),
    "gui.{}.fine": ("Fine", "정성"),
    "gui.{}.premium": ("Premium", "고급"),
    "gui.{}.hunger": ("Hunger %s", "배고픔 %s"),
    "gui.{}.minutes": ("%s min", "%s분"),
    "gui.{}.seconds": ("%s s", "%s초"),
    "gui.{}.cuts": ("%s cuts", "칼질 %s번"),
    "gui.{}.kneads": ("Knead by hand %s times", "손반죽 %s번"),
    "gui.{}.no_fire": ("Needs fire underneath", "아래에 불이 필요하다"),
    "gui.{}.no_oil": ("Needs oil", "기름이 필요하다"),
    "gui.{}.used_oil": ("Take out the used oil first", "폐식용유를 먼저 꺼내야 한다"),
    "gui.{}.oil_left": ("Oil for %s more", "기름: %s번 더 튀길 수 있다"),
    "gui.{}.fire": ("Heated", "데워지고 있다"),
    "gui.{}.unknown": ("Not a known recipe", "요리법에 없는 재료다"),
}


def add_sources(module):
    """재료를 얻는 곳: 도축, 암염, 염전, 죽순."""
    for animal, cuts in BUTCHERING.items():
        module.data(f"loot_table/butchering/{animal}", {"type": "minecraft:entity", "pools": [
            {**item(f"{ID}:{GATHERED[name]}", 1, most), "condition": {
                "type": "minecraft:random_chance_with_enchanted_bonus", "enchantment": "minecraft:looting", "unenchanted_chance": percent / 100,
                "enchanted_chance": {"type": "minecraft:linear", "base": min(1, percent / 100 + 0.1), "per_level_above_first": 0.1},
            }} for name, (percent, most) in cuts.items()
        ]})

    module.texture("block/rock_salt", cooking_blocks.rock_salt())
    module.asset("models/block/rock_salt", {"parent": "minecraft:block/block", "textures": {"particle": "minecraft:block/stone", "stone": "minecraft:block/stone", "salt": f"{ID}:block/rock_salt"}, "elements": [
        # 돌과 같은 자리에 결정을 덧씌운다. 잔디 블록의 옆면과 같은 방식이다
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {side: {"texture": layer, "cullface": side} for side in cooking_blocks.SIDES}} for layer in ("#stone", "#salt")
    ]})
    module.asset("blockstates/rock_salt", {"variants": {"": {"model": f"{ID}:block/rock_salt"}}})
    module.name("block", "rock_salt", "Rock Salt", "암염")
    module.texture("block/salt_block", cooking_blocks.salt_block())
    module.asset("models/block/salt_block", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{ID}:block/salt_block"}})
    module.asset("blockstates/salt_block", {"variants": {"": {"model": f"{ID}:block/salt_block"}}})
    module.name("block", "salt_block", "Block of Salt", "소금 블록")
    module.data("loot_table/blocks/salt_block", table("block", item(f"{ID}:salt_block")))
    module.recipe("salt_block", f"{ID}:salt", {"type": "minecraft:crafting_shaped", "pattern": ["SSS"] * 3, "key": {"S": f"{ID}:salt"}, "result": {"id": f"{ID}:salt_block"}})
    module.recipe("salt_from_block", f"{ID}:salt_block", {"type": "minecraft:crafting_shapeless", "ingredients": [f"{ID}:salt_block"], "result": {"id": f"{ID}:salt", "count": 9}})
    module.data("loot_table/blocks/rock_salt", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{ID}:rock_salt", "condition": "minecraft:tool/can_silk_touch"},
        {"type": "minecraft:item", "name": f"{ID}:rock_salt_chunk", "modifier": [
            {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}},
            {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"type": "minecraft:explosion_decay"},
        ]},
    ]}]}]})
    # 드물지만 넓은 광맥. 바다 바닥에 붙여 큰 덩어리 여러 개를 겹쳐 놓고, 가운데의 암염은 소금 블록으로 바꾼다
    ground = [{"predicate_type": "minecraft:tag_match", "tag": "minecraft:base_stone_overworld"}]
    ground += [{"predicate_type": "minecraft:block_match", "block": f"minecraft:{block}"} for block in ("sand", "gravel", "clay", "dirt")]
    spread = lambda low, high: {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high}

    def lumps(block, size, targets, count, wide, low, high):
        return {"feature": {"type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": 0.0, "targets": [{"state": f"{ID}:{block}", "target": target} for target in targets]},
                "placement": [{"type": "minecraft:count", "count": count}, {"type": "minecraft:offset", "x": spread(-wide, wide), "y": spread(low, high), "z": spread(-wide, wide)}]}

    module.data("worldgen/feature/rock_salt", {"type": "minecraft:sequence", "features": [
        lumps("rock_salt", 40, ground, 6, 10, -3, 0),
        lumps("salt_block", 40, [{"predicate_type": "minecraft:block_match", "block": f"{ID}:rock_salt"}], 7, 6, -5, -2),
    ]})
    module.data("worldgen/placed_feature/rock_salt", {"feature": f"{ID}:rock_salt", "placement": [
        {"type": "minecraft:rarity_filter", "chance": ROCK_SALT_RARITY}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR_WG"}, {"type": "minecraft:biome"},
    ]})
    module.data("tags/worldgen/biome/seaside", {"values": ["#minecraft:is_ocean", "#minecraft:is_beach", "minecraft:stony_shore"]})

    for part, image in cooking_blocks.SALT_PAN.items():
        module.texture(f"block/salt_pan_{part}", image)
    refs = {part: f"{ID}:block/salt_pan_{part}" for part in ("side", "floor")}
    module.asset("models/block/salt_pan", {"parent": "minecraft:block/block", "textures": {"particle": refs["side"], **refs}, "elements": cooking_blocks.PAN_BOXES})
    for stage in range(1, 5):
        module.asset(f"models/block/salt_pan_{stage}", {"parent": f"{ID}:block/salt_pan", "textures": {"top": f"{ID}:block/salt_pan_stage{stage}"}, "elements": [
            *cooking_blocks.PAN_BOXES, cooking_blocks.box((1, 2, 1), (15, 3.5 if stage < 4 else 3, 15), "#top"),
        ]})
    module.asset("blockstates/salt_pan", {"variants": {f"stage={stage}": {"model": f"{ID}:block/salt_pan" + (f"_{stage}" if stage else "")} for stage in range(5)}})
    module.name("block", "salt_pan", "Salt Pan", "염전")

    # 소금이 있을 때 부수면 소금도 나온다
    module.data("loot_table/blocks/salt_pan", table("block", item(f"{ID}:salt_pan"), item(f"{ID}:salt", 1, 3, state(f"{ID}:salt_pan", stage="4"))))
    for name, tool in (("rock_salt", "pickaxe"), ("salt_block", "pickaxe"), ("salt_pan", "axe")):
        module.asset(f"items/{name}", {"model": {"type": "minecraft:model", "model": f"{ID}:block/{name}"}})
        module.tag(f"minecraft:block/mineable/{tool}", f"{ID}:{name}")

    module.texture("block/bamboo_shoot", cooking_blocks.bamboo_shoot())
    shoot = {"particle": f"{ID}:block/bamboo_shoot", "side": f"{ID}:block/bamboo_shoot"}
    module.asset("models/block/bamboo_shoot", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": shoot, "elements": cooking_blocks.SHOOT_BOXES})
    module.asset("blockstates/bamboo_shoot", {"variants": {"": {"model": f"{ID}:block/bamboo_shoot"}}})
    module.name("block", "bamboo_shoot", "Bamboo Shoot", "죽순")
    module.data("loot_table/blocks/bamboo_shoot", table("block", item(f"{ID}:bamboo_shoot")))


def main():
    module = Module("cooking", ID, "Thousand Dishes", "Thousand Dishes")
    module.en = {key.format(ID): en for key, (en, _) in TEXTS.items()}
    module.ko = {key.format(ID): ko for key, (_, ko) in TEXTS.items()}
    rows = [row for row in csv.DictReader(open(ROOT / "요리.csv", encoding="utf-8-sig")) if row["상태"] == "확정"]
    foods = {row["이름"]: row for row in rows}
    crops = {row["이름"]: row for row in csv.DictReader(open(ROOT / "crops.csv", encoding="utf-8-sig")) if row["상태"] == "확정"}

    def resolve(name):
        """재료의 아이템이나 태그 이름과, 그 재료를 주는 모드들. 하나만 있어도 되고, 비었으면 언제나 있는 재료다."""
        if name in GROUPS:
            group, members = GROUPS[name]
            sources = [resolve(member)[1] for member in members.split(",")]
            return f"#{ID}:{group}", sorted(set().union(*sources)) if all(sources) else []
        if name in foods:
            return f"{ID}:{foods[name]['id']}", []
        if name in VANILLA:
            return VANILLA[name] if name == "달걀" else f"minecraft:{VANILLA[name]}", []
        if name in FISH:
            return f"{FISHING}:{FISH[name]}", [FISHING]
        if name in SEAWEED:
            return f"{FISHING}:{SEAWEED[name]}", [FISHING]
        if name in DRIED_FISH:
            return f"{FISHING}:{DRIED_FISH[name]}", [FISHING]
        if name in GATHERED:
            return f"{ID}:{GATHERED[name]}", []
        if name in cooking_sprouts.SPROUTS:
            return f"{ID}:{cooking_sprouts.SPROUTS[name][0]}", [cooking_sprouts.source(name)]
        crop = crops[name]
        if crop["id"] in VANILLA_FRUIT:
            return VANILLA_FRUIT[crop["id"]], []
        return f"{MOD_IDS[crop['모드']]}:{crop['id']}", [MOD_IDS[crop["모드"]]]

    def entry(name):
        """태그의 항목. 그 모드가 없을 수 있는 재료는 없어도 되게 한다."""
        target, mods = resolve(name)
        return {"id": target, "required": False} if mods else target

    for group, members in GROUPS.values():
        module.data(f"tags/item/{group}", {"values": [entry(name) for name in members.split(",")]})

    def smallest(found):
        """다른 묶음이 채워지면 저절로 채워지는 묶음은 뺀다."""
        found = set(found)
        return frozenset(mods for mods in found if not any(other < mods for other in found))

    def any_of(choices):
        """여럿 가운데 하나만 구할 수 있어도 될 때 필요한 모드들. 저마다 묶음을 하나씩 골라 합친다."""
        return smallest(frozenset().union(*chosen) for chosen in itertools.product(*choices))

    def all_of(names):
        """재료를 모두 구하는 데 필요한 모드들."""
        return smallest(frozenset().union(*(sources(name) for name in names.split(", "))))

    @functools.cache
    def sources(name):
        """재료를 구하는 데 필요한 모드들. 묶음마다 그 가운데 하나는 있어야 하고, 비었으면 언제나 구할 수 있다. 만들어 쓰는 재료는 그 재료까지 따진다."""
        if name in GROUPS:
            return any_of([sources(member) for member in GROUPS[name][1].split(",")])
        if name in foods:
            return any_of([all_of(names) for names in (foods[name]["재료"], SUBSTITUTES.get(name)) if names])
        return frozenset({frozenset(mods)} if (mods := resolve(name)[1]) else ())

    def listed(found):
        return sorted(sorted(mods) for mods in found)

    def loaded(found):
        """묶음마다 하나는 깔려 있어야 한다는 데이터 조건들."""
        return [{"condition": "fabric:any_mods_loaded", "values": mods} for mods in listed(found)]

    # 중간 재료와 요리
    ingredients, registered = {}, []
    for row in rows:
        food_id, category, names = row["id"], row["분류"], row["재료"].split(", ")
        ingredients.update(dict.fromkeys(names))
        time = int(row["발효 시간"].removesuffix("분")) * 1200 if row["도구"] == "발효통" else TIMES[row["도구"]]
        conditions = loaded(all_of(row["재료"]))

        def recipe(path, names, conditions):
            module.data(f"recipe/cooking/{path}", {
                **({"fabric:load_conditions": conditions} if conditions else {}),
                "type": f"{ID}:cooking",
                "tool": TOOLS[row["도구"]],
                "ingredients": [resolve(name)[0] for name in names],
                "time": time,
                **({"by_hand": True} if food_id in BY_HAND else {}),
                "result": {"id": f"{ID}:{food_id}", "count": SAUCES_AT_ONCE if category == "양념·소스" else MATERIALS_AT_ONCE.get(food_id, 1)},
            })

        recipe(food_id, names, conditions)
        if substitute := SUBSTITUTES.get(row["이름"]):
            assert category in MATERIALS and conditions, f"{row['이름']}은 언제나 만들 수 있거나 중간 재료가 아니다"
            # 조리법은 언제나 하나만 켠다
            instead = {"condition": "fabric:not", "value": {"condition": "fabric:and", "values": conditions}}
            ingredients.update(dict.fromkeys(substitute.split(", ")))
            recipe(f"{food_id}_substitute", substitute.split(", "), [*loaded(all_of(substitute)), instead])
        module.name("item", food_id, english(food_id), row["이름"])
        food = {"id": food_id, "needs": listed(sources(row["이름"])), **({"country": COUNTRIES[row["나라"]][0]} if row["나라"] != "-" else {})}
        image, source = art.food_image(food_id)
        module.item_model(food_id, image)
        if source:
            module.borrowed[f"item/{food_id}"] = source
        if category not in MATERIALS:
            drink = category in DRINKS
            food |= {"grade": GRADES[row["등급"]], "nutrition": int(row["배고픔"]), "saturation": DRINK_SATURATION if drink else SATURATION[row["등급"]], "drink": drink}
            if row["효과"] != "-":
                effect, seconds = row["효과"].rsplit(" ", 1)
                food |= {"effect": f"minecraft:{EFFECTS[effect]}", "seconds": int(seconds.removesuffix("초"))}
            if row["도수"] != "-":
                food["alcohol"] = ALCOHOL[row["도수"]]
        registered.append(food)
    # 조합대 대신 요리 도구로 만드는 바닐라 음식
    for name, (tool, names, count, replaced) in VANILLA_DISHES.items():
        assert all(food["id"] != name for food in registered), f"{name}은 이미 있는 요리다"
        names = names.split(", ")
        ingredients.update(dict.fromkeys(names))
        module.data(f"recipe/cooking/{name}", {
            "type": f"{ID}:cooking",
            "tool": TOOLS[tool],
            "ingredients": [resolve(name)[0] for name in names],
            "time": TIMES[tool],
            "result": {"id": f"minecraft:{name}", "count": count},
        })
        for recipe in replaced:
            # 이름은 다른 데이터가 찾으므로 남기고, 아무것도 만들지 않는 조합법으로 덮는다
            module.data(f"recipe/{recipe}", {"type": f"{ID}:removed"}, "minecraft")
    for kind in ("smelting", "smoking"):
        module.recipe(f"bread_from_{kind}", f"{ID}:dough", {
            "type": f"minecraft:{kind}", "category": "food", "cookingtime": 200, "experience": 0.35, "ingredient": f"{ID}:dough", "result": {"id": "minecraft:bread"},
        })
    module.data("tags/item/ingredients", {"values": [entry(name) for name in ingredients]})
    for name, item_id in GATHERED.items():
        module.name("item", item_id, english(item_id), name)
        image, source = art.food_image(item_id)
        module.item_model(item_id, image)
        if source:
            module.borrowed[f"item/{item_id}"] = source
    write_json(module.out / f"{ID}.countries.json", [key for key, _ in COUNTRIES.values()])
    write_json(module.out / f"{ID}.gathered.json", list(GATHERED.values()))
    add_sources(module)
    cooking_sprouts.add(module)
    # 게임이 시작할 때 읽어 아이템으로 등록한다
    write_json(module.out / f"{ID}.foods.json", registered)

    module.item_model("kitchen_knife", art.knife_image())
    module.item_model("butcher_knife", art.butcher_knife_image())
    module.data("tags/item/butcher_knives", {"values": [f"{ID}:butcher_knife"]})
    module.tag("minecraft:item/swords", f"{ID}:butcher_knife")
    module.item_model("cookbook", art.cookbook_image())
    module.item_model("burnt_food", art.burnt_image())
    module.item_model("strange_food", art.strange_image())
    module.item_model("used_oil", art.used_oil_image())
    module.texture("mob_effect/tipsy", art.tipsy_image())
    for name, image in {"arrow": art.arrow_image("#8b8b8b"), "arrow_full": art.arrow_image("#ffffff"), "flame": art.flame_image(False), "flame_full": art.flame_image(True)}.items():
        module.texture(f"gui/sprites/{name}", image)
    module.data("tags/item/knives", {"values": [f"{ID}:kitchen_knife"]})
    module.data("tags/block/heat_sources", {"values": [
        "#minecraft:campfires", "#minecraft:fire", "minecraft:magma_block", "minecraft:furnace", "minecraft:smoker", "minecraft:blast_furnace", f"{ID}:oven",
    ]})

    # 요리사와 식당
    for kind in ("villager", "zombie_villager"):
        module.texture(f"entity/{kind}/profession/cook", art.cook_clothes_image())
        # 고향의 모자를 가린다
        write_json(module.out / f"assets/{ID}/textures/entity/{kind}/profession/cook.png.mcmeta", {"villager": {"hat": "full"}})
    module.data("trade_set/cook", {"trades": [], "amount": 0})
    module.tag("minecraft:point_of_interest_type/acquirable_job_site", f"{ID}:cook")
    cooking_village.generate(module, RESTAURANT_WEIGHTS)

    # 도구
    for name, (en, ko, tool) in BLOCKS.items():
        textures, boxes = cooking_blocks.TEXTURES[name], cooking_blocks.BOXES[name]
        for part, image in textures.items():
            module.texture(f"block/{name}_{part}", image)
        refs = {part: f"{ID}:block/{name}_{part}" for part in textures}
        lit = name
        if boxes:
            module.asset(f"models/block/{name}", {"parent": "minecraft:block/block", "textures": {"particle": refs["side"], **refs}, "elements": boxes})
        else:
            for model, front in ((name, "front"), (f"{name}_on", "front_on")):
                module.asset(f"models/block/{model}", {"parent": "minecraft:block/orientable", "textures": {"side": refs["side"], "front": refs[front], "top": refs["top"]}})
            lit = f"{name}_on"
        module.asset(f"blockstates/{name}", {"variants": {
            f"facing={facing},lit={state}": {"model": f"{ID}:block/{model}", **turn}
            for facing, turn in TURNS.items() for state, model in (("false", name), ("true", lit))
        }})
        module.asset(f"items/{name}", {"model": {"type": "minecraft:model", "model": f"{ID}:block/{name}"}})
        module.name("block", name, en, ko)
        module.data(f"loot_table/blocks/{name}", table("block", item(f"{ID}:{name}")))
        module.tag(f"minecraft:block/mineable/{tool}", f"{ID}:{name}")
    for name, (pattern, key, unlocked_by) in CRAFTING.items():
        module.recipe(name, unlocked_by, {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key, "result": {"id": f"{ID}:{name}"}})

    module.recipe("cookbook", "minecraft:book", {"type": "minecraft:crafting_shapeless", "ingredients": ["minecraft:book", "minecraft:wheat"], "result": {"id": f"{ID}:cookbook"}})

    (module.out / f"{ID}-third-party-art.txt").write_text(credits(module.borrowed), encoding="utf-8", newline="\n")

    module.asset("lang/en_us", module.en)
    module.asset("lang/ko_kr", module.ko)
    for path, values in module.tags.items():
        namespace, name = path.split(":")
        module.data(f"tags/{name}", {"values": values}, namespace)
    dishes = [food for food in registered if "nutrition" in food]
    print(f"중간 재료 {len(registered) - len(dishes)}가지, 요리 {len(dishes)}가지(다른 모드 없이 {sum(not food['needs'] for food in dishes)}가지), 도구 {len(BLOCKS)}가지")


if __name__ == "__main__":
    main()
