package io.github.moooooomin.key2launcher.weather;

/**
 * Built-in coordinates for major Korean cities.
 *
 * <p>Open-Meteo's geocoder handles English and full official names ("Busan", "부산광역시") but
 * short Korean names often fail ("서울" returns nothing, "대전" returns a village). Looking these
 * up locally first makes the common case work offline and reliably. Pure Java for unit tests.
 */
public final class KoreanCities {

    private static final Object[][] CITIES = {
        {"서울", 37.5665, 126.9780}, {"부산", 35.1796, 129.0756}, {"대구", 35.8714, 128.6014},
        {"인천", 37.4563, 126.7052}, {"광주", 35.1595, 126.8526}, {"대전", 36.3504, 127.3845},
        {"울산", 35.5384, 129.3114}, {"세종", 36.4800, 127.2890}, {"수원", 37.2636, 127.0286},
        {"성남", 37.4201, 127.1265}, {"고양", 37.6584, 126.8320}, {"용인", 37.2411, 127.1776},
        {"창원", 35.2280, 128.6811}, {"청주", 36.6424, 127.4890}, {"천안", 36.8151, 127.1139},
        {"전주", 35.8242, 127.1480}, {"포항", 36.0190, 129.3435}, {"제주", 33.4996, 126.5312},
        {"서귀포", 33.2541, 126.5601}, {"춘천", 37.8813, 127.7298}, {"원주", 37.3422, 127.9202},
        {"강릉", 37.7519, 128.8761}, {"안동", 36.5684, 128.7294}, {"목포", 34.8118, 126.3922},
        {"여수", 34.7604, 127.6622}, {"순천", 34.9507, 127.4872}, {"김해", 35.2285, 128.8894},
        {"진주", 35.1800, 128.1076}, {"경주", 35.8562, 129.2247}, {"구미", 36.1195, 128.3446},
        {"평택", 36.9921, 127.1129}, {"의정부", 37.7381, 127.0337}, {"파주", 37.7600, 126.7800},
        {"화성", 37.1995, 126.8312}, {"안산", 37.3219, 126.8309}, {"안양", 37.3943, 126.9568},
        {"부천", 37.5034, 126.7660}, {"남양주", 37.6360, 127.2165}, {"김포", 37.6152, 126.7156},
        {"시흥", 37.3800, 126.8029}, {"광명", 37.4786, 126.8646}, {"하남", 37.5393, 127.2149},
        {"속초", 38.2070, 128.5918}, {"군산", 35.9676, 126.7366}, {"익산", 35.9483, 126.9577},
        {"충주", 36.9910, 127.9259}, {"아산", 36.7898, 127.0018}, {"거제", 34.8806, 128.6211},
        {"통영", 34.8544, 128.4331}, {"양산", 35.3350, 129.0370},
    };

    private static final String[] SUFFIXES = {"특별자치시", "특별자치도", "특별시", "광역시", "시", "군"};

    private KoreanCities() {
    }

    /** Returns {name, lat, lon} for "서울", "서울시", "서울특별시", "부산광역시" ..., or null. */
    public static Object[] find(String query) {
        if (query == null) {
            return null;
        }
        String q = query.trim().replace(" ", "");
        for (String suffix : SUFFIXES) {
            if (q.length() > suffix.length() && q.endsWith(suffix)) {
                q = q.substring(0, q.length() - suffix.length());
                break;
            }
        }
        for (Object[] city : CITIES) {
            if (city[0].equals(q)) {
                return city;
            }
        }
        return null;
    }
}
